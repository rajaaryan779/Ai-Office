package com.officerdiary.data

import android.content.Context
import com.officerdiary.tools.GovDocType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * शासन निर्णयाचे **मराठी** शीर्षक, त्याच्याच मजकुरातून.
 *
 * बंडल केलेली GR अनुक्रमणिका (`assets/gr` मधील विभागनिहाय संचिका) शासनाच्या संकेतस्थळावरील *इंग्रजी* विभागातून
 * घेतलेली आहे, त्यामुळे तिच्यातील १,६९,००० पैकी जवळपास सर्व शीर्षके इंग्रजीत आहेत — मात्र
 * प्रत्येक शासन निर्णयाचा **मजकूर मराठीतच** असतो आणि त्यात "विषय :" ही ओळ असते. तेच खरे मराठी
 * शीर्षक. सर्व शीर्षके ॲपमध्ये आधीच मराठी करून ठेवायची, तर १,६९,००० दस्तऐवज उतरवावे लागतील;
 * म्हणून ती पडद्यावर दिसणाऱ्या ओळींपुरतीच, गरजेनुसार आणली जातात.
 *
 * एकदा आणलेले शीर्षक उपकरणावर साठवले जाते, त्यामुळे तोच विभाग पुन्हा उघडल्यास ते ऑफलाइनही
 * लगेच मराठीत दिसते.
 */
object GrTitleRepository {

    /** एकाच वेळी किती शीर्षके आणायची — archive.org वर अनावश्यक भार नको. */
    private const val MAX_PARALLEL = 6

    // v2: पहिल्या आवृत्तीत फक्त "विषय :" ओळ शोधली जात होती, जी संग्रहातील मजकुरात
    // नसते — त्यामुळे रिकामी नोंद साठली जात असे. जुनी साठवण वगळण्यासाठी नवे नाव.
    private const val CACHE_DIR = "gr_titles_v2"

    /** या सत्रातील शीर्षके. मूल्य रिकामे = मराठी विषय सापडला नाही (पुन्हा प्रयत्न नको). */
    // मुख्य धागा व IO धागे दोन्ही यात लिहितात. साध्या HashMap मध्ये
    // एकाच वेळी लिहिल्यास रचना बिघडून get() अनंत फेऱ्यात अडकू शकते
    // (ANR). म्हणून ConcurrentHashMap.
    private val memory = java.util.concurrent.ConcurrentHashMap<String, String>()

    private val gate = Semaphore(MAX_PARALLEL)

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // यादीतील ओळींसाठी आहे — एक संथ दस्तऐवज संपूर्ण यादी अडवू नये.
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private fun cacheFile(context: Context, code: String) =
        File(File(context.cacheDir, CACHE_DIR).apply { mkdirs() }, "$code.txt")

    /** आधीच माहीत असलेले मराठी शीर्षक, काहीही न आणता. यादी रचताना हेच वापरावे. */
    fun cached(context: Context, code: String): String? {
        memory[code]?.let { return it.ifBlank { null } }
        val f = cacheFile(context, code)
        if (!f.isFile) return null
        val v = runCatching { f.readText() }.getOrNull().orEmpty()
        memory[code] = v
        return v.ifBlank { null }
    }

    /**
     * एका GR चे मराठी शीर्षक — साठवलेले असल्यास तेच, अन्यथा त्याचा मजकूर उतरवून त्यातील
     * "विषय :" ओळ. न मिळाल्यास null; अशा वेळी कॉल करणाऱ्याने मूळ (इंग्रजी) शीर्षकच दाखवावे,
     * कारण चुकीचे मराठी नाव तयार करणे हे इंग्रजी नाव दाखवण्यापेक्षा वाईट.
     */
    suspend fun marathiTitle(context: Context, code: String): String? {
        cached(context, code)?.let { return it }
        // रिकामे साठवलेले असेल तर या दस्तऐवजात विषय ओळ नाही — पुन्हा उतरवू नये.
        if (memory.containsKey(code)) return null

        return withContext(Dispatchers.IO) {
            gate.withPermit {
                cached(context, code)?.let { return@withPermit it }
                if (memory.containsKey(code)) return@withPermit null

                val url = "https://archive.org/download/" +
                    "in.gov.maharashtra.gr.$code/${code}_djvu.txt"
                val body = try {
                    client.newCall(Request.Builder().url(url).build()).execute().use { r ->
                        if (r.isSuccessful) r.body?.string() else null
                    }
                } catch (_: Exception) {
                    null
                }
                // जाळे नसल्यास काहीही साठवू नये — पुढच्या वेळी पुन्हा प्रयत्न व्हावा.
                if (body == null) return@withPermit null

                val subject = GovDocType.titleOf(body)?.take(200).orEmpty()
                memory[code] = subject
                runCatching { cacheFile(context, code).writeText(subject) }
                subject.ifBlank { null }
            }
        }
    }

    /** साठवलेली शीर्षके किती आहेत — निदानासाठी. */
    fun cachedCount(context: Context): Int =
        File(context.cacheDir, CACHE_DIR).listFiles()?.size ?: 0
}
