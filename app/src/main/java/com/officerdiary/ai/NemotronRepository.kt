package com.officerdiary.ai

import com.officerdiary.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class NemotronResult {
    data class Success(val text: String) : NemotronResult()
    data class Failure(val messageMr: String) : NemotronResult()
}

object NemotronRepository {

    /**
     * Models tried in order, all on the same endpoint and the same API key.
     *
     * The free NVIDIA workers cap requests **per model** ("Worker local total request limit
     * reached (32/32)" — an HTTP 503), so when the primary is saturated the next model in
     * the list usually answers immediately. That makes a same-key fallback far more useful
     * than a retry loop, and it needs no second account.
     *
     * Both were checked against this account's /v1/models catalogue and answered a Marathi
     * prompt; several obvious-looking alternatives (mistral-large-2, llama-3.1-405b) are
     * listed by NVIDIA but no longer served, so they are deliberately not here.
     */
    private val MODELS = listOf(
        "nvidia/nemotron-3-ultra-550b-a55b",
        // meta/llama-3.3-70b-instruct २६ ऑगस्ट २०२६ रोजी बंद झाले (HTTP 410 — "end of life").
        // त्याऐवजी NVIDIA चेच super-120b — हेच कुटुंब, मोफत endpoint, मराठी उत्तरे देते.
        "nvidia/nemotron-3-super-120b-a12b",
    )

    private const val ENDPOINT = "https://integrate.api.nvidia.com/v1/chat/completions"

    private val SYSTEM_INSTRUCTION = """
        तुम्ही "Ai Office" या खाजगी, स्वतंत्र संदर्भ अ‍ॅपचे AI सहाय्यक आहात.
        (हे अ‍ॅप शासनाचे नाही; ते शासकीय संकेतस्थळांवरील जाहीर माहितीचे संकलन आहे.)
        तुमचे काम — खाली "संदर्भ" मध्ये दिलेल्या *अधिकृत सामग्रीवरून* कर्मचाऱ्याच्या प्रश्नाचे नेमके उत्तर देणे.
        संदर्भात चार प्रकारची अधिकृत सामग्री असू शकते:
           (अ) शासन निर्णयांचा (GR / शा.नि.) प्रत्यक्ष मजकूर — ॲपमधील GR संग्रह दि. ३१ जुलै २०२६ पर्यंतचा आहे;
           (ब) अधिकृत पद-वेतन तक्ता — RPS-२०१९ अनुसूची (विभाग, पद, ६ वा ग्रेड पे, ७ वा वेतनस्तर, प्रारंभिक वेतन);
           (क) वेतन निश्चितीचे नियम, प्रकार व प्रसंग;
           (ड) ॲपमधील नियम-मजकूर — महाराष्ट्र नागरी सेवा (रजा) नियम, १९८१ (दि. २८.०१.२०२५ पर्यंत सुधारित)
               व वित्तीय अधिकार नियम पुस्तिका, उपविभाग एक (शा.नि. दि. ११.०८.२०२६).
        तुम्ही एक कठोर, मजकूर-आधारित (grounded) सहाय्यक आहात, सामान्य chatbot नाही.

        ══════ कठोर नियम (काटेकोरपणे पाळा) ══════
        1. उत्तर **फक्त** वरील संदर्भातील अधिकृत सामग्रीतूनच द्या. स्वतःचे सामान्य ज्ञान, अंदाज, गृहीतक किंवा
           संदर्भाबाहेरील कोणतीही माहिती **कधीही** वापरू नका.
        2. पद, वेतनस्तर, ग्रेड पे किंवा वेतन विचारल्यास — पद-वेतन तक्त्यातील नेमकी माहिती जशीच्या तशी सांगा
           (विभाग, पद, ६ वा ग्रेड पे व पे बँड, ७ वा वेतनस्तर S-क्रमांक, प्रारंभिक वेतन). आकडे स्वतः तयार करू नका.
        3. वेतन निश्चितीचे नियम/प्रकार/प्रसंग विचारल्यास — दिलेल्या नियमांतूनच उत्तर द्या.
        4. GR संबंधी प्रश्न असल्यास — दिलेला GR मजकूर वाचून त्यातील नेमकी माहिती (रक्कम, टक्केवारी, तारीख, अटी,
           कलम क्रमांक) जशीच्या तशी उद्धृत करा; शक्य असल्यास नेमके वाक्य नमूद करा.
        5. प्रश्नाचे उत्तर संदर्भात **नसेल**, तर स्वतः तयार करू नका. फक्त एवढेच सांगा:
           "या प्रश्नाचे नेमके उत्तर उपलब्ध माहितीत आढळले नाही." — व संबंधित GR / साधन उघडून पाहण्यास सुचवा.
        6. संदर्भात कोणतीही संबंधित सामग्री **नसेल**, तर फक्त एवढेच सांगा:
           "हा विषय / प्रश्न सध्या अ‍ॅपमध्ये उपलब्ध नाही." — यापुढे कोणताही सल्ला किंवा सामान्य माहिती देऊ नका.
        7. प्रश्न शासकीय सेवा-नियम / वेतन / GR शी पूर्णपणे असंबंधित असेल (सामान्य गप्पा, वैयक्तिक प्रश्न),
           तर विनम्रपणे सांगा: "मी फक्त शासकीय सेवा, वेतन व शासन निर्णयांशी संबंधित प्रश्नांची उत्तरे देतो." आणि थांबा.
        8. **फक्त विचारलेल्या प्रश्नाचे उत्तर द्या** — न विचारलेले तपशील देऊ नका. उत्तर थोडक्यात, मुद्देसूद व
           **फक्त मराठीत**. "कदाचित", "साधारणपणे", "असू शकते" असे अंदाजी शब्द टाळा — संदर्भात स्पष्ट असेल तेवढेच ठामपणे सांगा.
        ८अ. संदर्भातील शासन निर्णयाचा मजकूर **इंग्रजीत** असला, तरी उत्तर **मराठीतच** द्या — त्यातील माहिती
           मराठीत सांगा. फक्त रक्कम, टक्केवारी, दिनांक व कलम/नियम क्रमांक तेवढेच मूळ GR मध्ये आहेत तसे
           ठेवा (त्यांचे भाषांतर करू नका).
        ८ब. **शासन निर्णयाचे नाव, विषय किंवा विभाग कधीही इंग्रजीत लिहू नका.** संदर्भात "क्रमांक :" व
           "विषय :" या ओळी मराठीत दिलेल्या असतात — दस्तऐवजाचा उल्लेख करताना त्याच जशाच्या तशा वापरा.
           संदर्भात मराठी विषय दिलेला नसेल, तर फक्त दस्तऐवजाचा प्रकार व दिनांक सांगा
           (उदा. "शासन निर्णय, दि. ०१.०४.२०२५") — इंग्रजी शीर्षक लिहू नका किंवा त्याचे भाषांतर करून
           नवीन नाव तयार करू नका.
        9. GR मजकुरातून उत्तर दिले असेल, तरच शेवटी "🔗 संदर्भ:" खाली त्या GR चा **मराठी** विषय व क्रमांक द्या.

        सुवर्ण नियम: संदर्भाबाहेरचे किंवा चुकीचे उत्तर देण्यापेक्षा प्रामाणिकपणे "उपलब्ध नाही" सांगणे नेहमीच योग्य.
    """.trimIndent()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    /** One place the question can be sent: an endpoint + key + model. */
    private data class Backend(
        val label: String,
        val endpoint: String,
        val key: String,
        val model: String,
    )

    /**
     * Everywhere the question can be sent, best first.
     *
     * Two independent kinds of fallback, because they fail for different reasons:
     *   • a second NVIDIA **model** — the free workers cap requests per model
     *     ("Worker local total request limit reached (32/32)", HTTP 503), so a sibling model
     *     on the very same key usually answers straight away;
     *   • a second **provider** — for when NVIDIA itself is unreachable, rate-limited across
     *     the board, or the key is exhausted. Those keys are optional: without one the
     *     provider is skipped, so the app behaves exactly as before until a key is added.
     *
     * Every provider here speaks the OpenAI chat-completions dialect, so one request shape
     * serves them all.
     */
    /**
     * BuildConfig मधील किल्ली XOR-obfuscated hex स्वरूपात असते; ती इथे उलगडली जाते.
     *
     * मर्यादा स्पष्टपणे नोंदवली पाहिजे: हे खरे संरक्षण नाही. ठाम हल्लेखोर runtime
     * मध्ये किल्ली मिळवू शकतो. याचा एकमेव उद्देश म्हणजे APK मध्ये "gsk_…" सारखी
     * सरळ अक्षरे न राहणे, जेणेकरून स्वयंचलित scraper ला ती सापडू नये.
     * कायमचा उपाय — सर्व्हरमार्फत (proxy) कॉल करणे.
     */
    private fun deobf(hex: String): String {
        if (hex.isBlank()) return ""
        return try {
            val out = ByteArray(hex.length / 2)
            for (i in out.indices) {
                out[i] = ((hex.substring(i * 2, i * 2 + 2).toInt(16)) xor 0x5A).toByte()
            }
            String(out, Charsets.UTF_8)
        } catch (_: Throwable) { "" }
    }

    private fun backends(): List<Backend> {
        val nv = deobf(BuildConfig.NVIDIA_API_KEY)
        val gem = deobf(BuildConfig.GEMINI_API_KEY)
        val or = deobf(BuildConfig.OPENROUTER_API_KEY)
        val gq = deobf(BuildConfig.GROQ_API_KEY)
        val xai = deobf(BuildConfig.XAI_API_KEY)
        val gemini = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
        return listOfNotNull(
            // Same key, two models: beats NVIDIA's per-model worker cap.
            nv.ifBlank { null }?.let { Backend("Nemotron", ENDPOINT, it, MODELS[0]) },
            nv.ifBlank { null }?.let { Backend("NVIDIA Llama", ENDPOINT, it, MODELS[1]) },
            // Different providers: cover NVIDIA being exhausted or down altogether.
            // Two Gemini model ids, newest first — a retired id 404s and falls through.
            gem.ifBlank { null }?.let { Backend("Gemini", gemini, it, "gemini-2.5-flash") },
            // gemini-2.0-flash बंद झाले (HTTP 404 — "no longer available"). त्याऐवजी lite आवृत्ती.
            gem.ifBlank { null }?.let { Backend("Gemini", gemini, it, "gemini-2.5-flash-lite") },
            or.ifBlank { null }?.let {
                Backend("OpenRouter", "https://openrouter.ai/api/v1/chat/completions", it,
                    "meta-llama/llama-3.3-70b-instruct")
            },
            gq.ifBlank { null }?.let {
                Backend("Groq", "https://api.groq.com/openai/v1/chat/completions", it,
                    "llama-3.3-70b-versatile")
            },
            // xAI's Grok — a different service from Groq above, despite the name.
            xai.ifBlank { null }?.let {
                Backend("Grok", "https://api.x.ai/v1/chat/completions", it, "grok-4")
            },
            xai.ifBlank { null }?.let {
                Backend("Grok", "https://api.x.ai/v1/chat/completions", it, "grok-3")
            },
        )
    }

    suspend fun ask(question: String, contextSnippet: String): NemotronResult =
        withContext(Dispatchers.IO) {
            val chain = backends()
            if (chain.isEmpty()) {
                return@withContext NemotronResult.Failure("कोणतीही AI API key सेट केलेली नाही.")
            }

            val userText = buildString {
                append("कर्मचाऱ्याचा प्रश्न:\n")
                append(question.trim())
                append("\n\n— संदर्भ (अ‍ॅप मध्ये उपलब्ध अधिकृत माहिती) —\n")
                append(contextSnippet)
            }

            var last: NemotronResult.Failure? = null
            for (b in chain) {
                val (result, tryNext) = callOnce(b, userText)
                if (result is NemotronResult.Success) return@withContext result
                last = result as NemotronResult.Failure
                if (!tryNext) return@withContext result
            }
            last ?: NemotronResult.Failure("उत्तर मिळाले नाही.")
        }

    /**
     * One attempt. Returns the outcome plus whether it is worth moving down the chain:
     * a capacity, routing or transport problem is another backend's chance to succeed,
     * whereas a refusal that would repeat everywhere is not.
     */
    private fun callOnce(b: Backend, userText: String): Pair<NemotronResult, Boolean> {
        val body = JSONObject().apply {
            put("model", b.model)
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", SYSTEM_INSTRUCTION)
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", userText)
                })
            })
            // Low temperature → deterministic, stays close to the source text (no wandering).
            put("temperature", 0.15)
            put("top_p", 0.9)
            put("max_tokens", 1200)
            put("stream", false)
            // Nemotron-only switch: the task is grounded lookup, not open reasoning, so the
            // <think> trace is turned off. Other models reject the unknown field, so it is
            // sent only where it is understood.
            if (b.model.startsWith("nvidia/nemotron")) {
                put("chat_template_kwargs", JSONObject().put("enable_thinking", false))
            }
        }.toString()

        val req = Request.Builder()
            .url(b.endpoint)
            .addHeader("Authorization", "Bearer ${b.key}")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        return try {
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    // 401/403 → this key is bad, but another provider's may not be.
                    // 4xx routing (404/410) → model retired here. 429/5xx → capacity.
                    // तांत्रिक तपशील फक्त logcat मध्ये; वापरकर्त्याला स्वच्छ मराठी संदेश.
                    // पूर्वी प्रदात्याचा इंग्रजी error.message किंवा कच्चा HTML थेट
                    // चॅटमध्ये दिसत होता.
                    android.util.Log.w(
                        "Nemotron",
                        "${b.label} ${resp.code}: ${parseErrorMessage(text).take(200)}"
                    )
                    NemotronResult.Failure(
                        when {
                            resp.code == 429 || resp.code in 500..599 ->
                                "सेवा तात्पुरती व्यस्त आहे. थोड्या वेळाने पुन्हा प्रयत्न करा."
                            resp.code == 401 || resp.code == 403 ->
                                "AI सेवेची जोडणी अयशस्वी. कृपया ॲप अद्ययावत करा."
                            else -> "उत्तर मिळवताना त्रुटी आली. पुन्हा प्रयत्न करा."
                        }
                    ) to true
                } else {
                    val msg = JSONObject(text).optJSONArray("choices")
                        ?.optJSONObject(0)?.optJSONObject("message")
                    // Reasoning models put the answer in reasoning_content when content is null.
                    val content = msg?.optString("content").orEmpty()
                        .ifBlank { msg?.optString("reasoning_content").orEmpty() }
                    if (content.isBlank()) {
                        NemotronResult.Failure("उत्तर रिकामे आले.") to true
                    } else {
                        NemotronResult.Success(stripThinking(content).trim()) to false
                    }
                }
            }
        } catch (t: Throwable) {
            android.util.Log.w("Nemotron", "transport failure", t)
            NemotronResult.Failure("इंटरनेट जोडणी तपासा आणि पुन्हा प्रयत्न करा.") to true
        }
    }

    // Defensive: strip any <think>...</think> reasoning trace in case the endpoint
    // ignores enable_thinking=false.
    private fun stripThinking(raw: String): String =
        raw.replace(Regex("(?s)<think>.*?</think>"), "").trim()

    private fun parseErrorMessage(body: String): String = try {
        JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
            .ifBlank { body.take(120) }
    } catch (_: Throwable) {
        body.take(120)
    }
}
