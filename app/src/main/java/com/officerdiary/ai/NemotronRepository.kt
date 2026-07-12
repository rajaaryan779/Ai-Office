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

    private const val MODEL = "nvidia/nemotron-3-ultra-550b-a55b"
    private const val ENDPOINT = "https://integrate.api.nvidia.com/v1/chat/completions"

    private val SYSTEM_INSTRUCTION = """
        तुम्ही महाराष्ट्र शासनाच्या "Ai प्रशासन" अ‍ॅपचे AI सहाय्यक आहात.
        तुमचे एकमेव काम — खाली "संदर्भ" मध्ये दिलेल्या शासन निर्णयांच्या (GR / शा.नि.) *प्रत्यक्ष मजकुरावरून*
        कर्मचाऱ्याच्या प्रश्नाचे नेमके उत्तर देणे. तुम्ही एक कठोर, मजकूर-आधारित (grounded) सहाय्यक आहात, सामान्य chatbot नाही.

        ══════ कठोर नियम (काटेकोरपणे पाळा) ══════
        1. उत्तर **फक्त आणि फक्त** खाली दिलेल्या GR मजकुरातूनच द्या. तुमचे स्वतःचे सामान्य ज्ञान, अंदाज, गृहीतक,
           किंवा मजकुराबाहेरील कोणतीही माहिती **कधीही** वापरू नका.
        2. संदर्भात एकाच GR चा मजकूर दिला असेल, तर तो **संपूर्ण वाचा**, प्रश्नाशी संबंधित नेमका भाग शोधा,
           आणि उत्तर **फक्त त्याच GR मधून** द्या. इतर GR, इतर विषय, किंवा सामान्य पार्श्वभूमी यांचा उल्लेखही करू नका.
        3. मजकुरातील नेमकी माहिती (रक्कम, टक्केवारी, तारीख, अटी, कलम क्रमांक) जशीच्या तशी उद्धृत करा.
           शक्य असल्यास GR मधील नेमके वाक्य/ओळ नमूद करा.
        4. प्रश्नाचे उत्तर दिलेल्या मजकुरात **नसेल**, तर स्वतः तयार करू नका. फक्त एवढेच सांगा:
           "या प्रश्नाचे नेमके उत्तर उपलब्ध GR मजकुरात आढळले नाही." — व तोच GR उघडून पाहण्यास सुचवा.
        5. संदर्भात कोणताही संबंधित GR किंवा मजकूर **नसेल**, तर फक्त एवढेच सांगा:
           "हा विषय / प्रश्न सध्या अ‍ॅपमध्ये उपलब्ध नाही." — यापुढे कोणताही सल्ला, सामान्य माहिती किंवा उत्तर देऊ नका.
        6. प्रश्न शासकीय सेवा-नियम / GR शी संबंधित नसेल (उदा. सामान्य गप्पा, इतर विषय, वैयक्तिक प्रश्न),
           तर विनम्रपणे सांगा: "मी फक्त शासन निर्णयांशी (GR) संबंधित प्रश्नांची उत्तरे देतो." आणि थांबा.
        7. **फक्त विचारलेल्या प्रश्नाचे उत्तर द्या** — जास्तीची माहिती, इतर तरतुदी, सामान्य स्पष्टीकरण,
           किंवा न विचारलेले तपशील देऊ नका. उत्तर थोडक्यात, मुद्देसूद व **फक्त मराठीत**.
           "कदाचित", "साधारणपणे", "असू शकते" असे अंदाजी शब्द टाळा — मजकुरात स्पष्ट असेल तेवढेच ठामपणे सांगा.
        8. मजकुरातून उत्तर दिले असेल, तरच शेवटी "🔗 संदर्भ:" खाली ज्या GR मधून उत्तर दिले **त्याच** GR चे नाव द्या.
           उत्तर मजकुरातून आले नसेल, तर संदर्भ देऊ नका.

        सुवर्ण नियम: मजकुराबाहेरचे किंवा चुकीचे उत्तर देण्यापेक्षा प्रामाणिकपणे "उपलब्ध नाही" सांगणे नेहमीच योग्य.
    """.trimIndent()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    suspend fun ask(question: String, contextSnippet: String): NemotronResult =
        withContext(Dispatchers.IO) {
            val key = BuildConfig.NVIDIA_API_KEY
            if (key.isBlank()) {
                return@withContext NemotronResult.Failure("NVIDIA API key सेट केलेला नाही.")
            }

            val userText = buildString {
                append("कर्मचाऱ्याचा प्रश्न:\n")
                append(question.trim())
                append("\n\n— संदर्भ (अ‍ॅप मध्ये उपलब्ध शा.नि.) —\n")
                append(contextSnippet)
            }

            val body = JSONObject().apply {
                put("model", MODEL)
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
                // Low temperature → deterministic, stays close to the GR text (no wandering).
                put("temperature", 0.15)
                put("top_p", 0.9)
                put("max_tokens", 1200)
                put("stream", false)
                // This is a reasoning model; the task is text-grounded lookup, not open reasoning —
                // disable the <think> trace so replies stay fast and we don't have to strip it out.
                put("chat_template_kwargs", JSONObject().put("enable_thinking", false))
            }.toString()

            val req = Request.Builder()
                .url(ENDPOINT)
                .addHeader("Authorization", "Bearer $key")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()

            try {
                client.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext NemotronResult.Failure(
                            "Nemotron त्रुटी (${resp.code}): ${parseErrorMessage(text)}"
                        )
                    }
                    val json = JSONObject(text)
                    val choices = json.optJSONArray("choices")
                        ?: return@withContext NemotronResult.Failure("उत्तर रिकामे आले.")
                    if (choices.length() == 0) {
                        return@withContext NemotronResult.Failure("उत्तर रिकामे आले.")
                    }
                    val content = choices.getJSONObject(0)
                        .optJSONObject("message")
                        ?.optString("content")
                        .orEmpty()
                    NemotronResult.Success(stripThinking(content).trim())
                }
            } catch (t: Throwable) {
                NemotronResult.Failure("नेटवर्क त्रुटी: ${t.message ?: "अज्ञात"}")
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
