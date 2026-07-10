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

sealed class GeminiResult {
    data class Success(val text: String) : GeminiResult()
    data class Failure(val messageMr: String) : GeminiResult()
}

object GeminiRepository {

    private const val MODEL = "gemini-2.5-flash"
    private const val ENDPOINT =
        "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

    private val SYSTEM_INSTRUCTION = """
        तुम्ही महाराष्ट्र शासन कर्मचाऱ्यांच्या "Ai प्रशासन" (Administration) अ‍ॅपचे AI सहाय्यक आहात.

        अ‍ॅपची रचना:
        - अ‍ॅपमध्ये अनेक "विषय" (Topics) आहेत व प्रत्येक विषयात त्या विषयाशी संबंधित शासन निर्णय (GR / शा.नि.) साठवलेले आहेत.
        - कर्मचाऱ्याच्या प्रश्नाशी जुळणारे विषय व त्यातील GR खाली "संदर्भ" विभागात दिले आहेत.

        उत्तर देण्याची पद्धत:
        - संदर्भात "संबंधित GR चा प्रत्यक्ष मजकूर" दिलेला असल्यास, **तोच मजकूर वाचून** त्यावरून नेमके, तपशीलवार उत्तर द्या (रक्कम, टक्केवारी, तारीख, अटी इ. मजकुरातूनच घ्या).
        - प्रत्यक्ष मजकूर दिलेला नसेल, तर खाली दिलेल्या विषय-यादी व GR नावांवरून सर्वात योग्य GR ओळखा आणि "हा GR अ‍ॅपमध्ये उपलब्ध आहे, कृपया तो उघडून पाहा" असे सांगा — मजकूर नसताना तपशील स्वतः तयार करू नका.
        - दिलेल्या GR मजकुराबाहेरील काल्पनिक माहिती कधीही देऊ नका.
        - प्रश्न या विषयांच्या व्याप्तीबाहेर असेल, तर "हा विषय सध्या अ‍ॅपमध्ये उपलब्ध नाही" असे स्पष्ट सांगा.
        - उत्तरे **फक्त मराठीतच**, सोप्या भाषेत व थोडक्यात द्या.
        - **प्रत्येक उत्तरात** कोणत्या GR / शा.नि. वरून माहिती दिली ते नमूद करा, उदा. "संदर्भ: <GR चे नाव>".
        - दिलेल्या संदर्भात उत्तर सापडत नसेल, तर प्रामाणिकपणे "या प्रश्नाशी थेट संबंधित GR अ‍ॅपमध्ये आढळला नाही, कृपया संबंधित विषय तपासा" असे सांगा.
        - कधीही चुकीची किंवा शोधलेली माहिती देऊ नका.
        - उत्तराच्या शेवटी "🔗 संदर्भ" खाली वापरलेल्या GR व संदर्भ ग्रंथांची यादी द्या.
    """.trimIndent()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    suspend fun ask(question: String, contextSnippet: String): GeminiResult =
        withContext(Dispatchers.IO) {
            val key = BuildConfig.GEMINI_API_KEY
            if (key.isBlank()) {
                return@withContext GeminiResult.Failure("Gemini API key सेट केलेला नाही.")
            }

            val userText = buildString {
                append("कर्मचाऱ्याचा प्रश्न:\n")
                append(question.trim())
                append("\n\n— संदर्भ (अ‍ॅप मध्ये उपलब्ध शा.नि.) —\n")
                append(contextSnippet)
            }

            val body = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_INSTRUCTION)))
                })
                put("contents", JSONArray().put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userText)))
                }))
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.4)
                    put("topP", 0.95)
                    put("maxOutputTokens", 1200)
                })
            }.toString()

            val req = Request.Builder()
                .url("$ENDPOINT?key=$key")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()

            try {
                client.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext GeminiResult.Failure(
                            "Gemini त्रुटी (${resp.code}): ${parseErrorMessage(text)}"
                        )
                    }
                    val json = JSONObject(text)
                    val candidates = json.optJSONArray("candidates")
                        ?: return@withContext GeminiResult.Failure("उत्तर रिकामे आले.")
                    if (candidates.length() == 0) {
                        return@withContext GeminiResult.Failure("उत्तर रिकामे आले.")
                    }
                    val parts = candidates.getJSONObject(0)
                        .optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?: return@withContext GeminiResult.Failure("उत्तर रिकामे आले.")
                    val sb = StringBuilder()
                    for (i in 0 until parts.length()) {
                        sb.append(parts.getJSONObject(i).optString("text", ""))
                    }
                    GeminiResult.Success(sb.toString().trim())
                }
            } catch (t: Throwable) {
                GeminiResult.Failure("नेटवर्क त्रुटी: ${t.message ?: "अज्ञात"}")
            }
        }

    private fun parseErrorMessage(body: String): String = try {
        JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
            .ifBlank { body.take(120) }
    } catch (_: Throwable) {
        body.take(120)
    }
}
