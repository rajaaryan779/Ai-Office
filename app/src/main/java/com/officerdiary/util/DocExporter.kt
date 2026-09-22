package com.officerdiary.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/**
 * Word-editable export (`.doc`).
 *
 * निवृत्तिवेतन प्रकरणातील अग्रेषण पत्र प्रत्येक कार्यालय स्वतःच्या शब्दांत लिहिते — कोणाला
 * "विनम्र सादर", कोणाला "सविनय सादर", कुठे वेगळे संदर्भ. PDF मध्ये ते बदलता येत नाही, म्हणून
 * पत्र संपादनयोग्य स्वरूपात हवे.
 *
 * यासाठी संपूर्ण `.docx` (OOXML) बांधण्याची गरज नाही: Word हे **HTML** असलेली `.doc` संचिका
 * पूर्णपणे संपादनयोग्य दस्तऐवज म्हणून उघडते — तीच जुनी "Save as Web Page, Filtered" रचना.
 * त्यामुळे स्क्रीनवर दिसणारे पत्रच जसेच्या तसे Word मध्ये जाते; फक्त बाहेरचे आवरण बदलते.
 *
 * [XlsxExporter] प्रमाणेच संचिका `cacheDir/exports` मध्ये लिहून FileProvider मार्फत सामायिक
 * (share) केली जाते — त्यामुळे कोणतीही साठवण परवानगी लागत नाही.
 */
object DocExporter {

    /** Word ओळखते तो MIME प्रकार. `.docx` चा MIME दिल्यास Word संचिका नाकारते. */
    const val MIME = "application/msword"

    private fun sanitize(name: String): String =
        name.replace(Regex("""[^A-Za-z0-9._\u0900-\u097F -]"""), "_").trim().ifBlank { "document" }

    /**
     * पानाची मांडणी व छपाईची शैली असलेले Word-अनुकूल आवरण.
     *
     * `WordSection1` हा Word चा पान-विभाग — A4 आकार व समास येथून ठरतात. देवनागरी मजकुरासाठी
     * Nirmala UI (Windows मधील प्रमाणित देवनागरी टंक) प्रथम, नंतर Noto व शेवटी Arial.
     */
    fun wrap(title: String, bodyHtml: String): String = buildString {
        append("<html xmlns:o=\"urn:schemas-microsoft-com:office:office\" ")
        append("xmlns:w=\"urn:schemas-microsoft-com:office:word\" ")
        append("xmlns=\"http://www.w3.org/TR/REC-html40\"><head>")
        append("<meta charset=\"utf-8\">")
        append("<meta http-equiv=\"Content-Type\" content=\"text/html; charset=utf-8\">")
        append("<title>").append(title).append("</title>")
        append("<!--[if gte mso 9]><xml><w:WordDocument>")
        append("<w:View>Print</w:View><w:Zoom>100</w:Zoom>")
        append("</w:WordDocument></xml><![endif]-->")
        append("<style>")
        append("@page WordSection1 { size: 21.0cm 29.7cm; margin: 2.0cm 2.0cm 2.0cm 2.5cm; }")
        append("div.WordSection1 { page: WordSection1; }")
        append("body { font-family: 'Nirmala UI','Noto Sans Devanagari',Arial,sans-serif;")
        append(" font-size: 11.0pt; color: #000; line-height: 1.5; }")
        append("h2.title { text-align:center; font-size:14.0pt; text-decoration:underline; margin:0 0 4pt; }")
        append(".sub { text-align:center; font-size:9.5pt; font-style:italic; margin:0 0 8pt; }")
        append("table { border-collapse:collapse; width:100%; margin:8pt 0; }")
        append("td, th { border:1px solid #333; padding:4pt 6pt; font-size:10.0pt; }")
        append("th { background:#eeeeee; font-weight:bold; }")
        append(".letterhead { text-align:center; border-bottom:2px solid #1b7a3d; padding-bottom:6pt; margin-bottom:10pt; }")
        append(".letterhead .cname { font-size:14.0pt; font-weight:bold; color:#1b7a3d; }")
        append(".letterhead .cinfo { font-size:9.5pt; color:#444; }")
        append(".refline { font-weight:bold; font-size:10.5pt; margin-bottom:8pt; }")
        append(".sig-row { margin-top:28pt; }")
        append(".sig-row div { font-size:10.0pt; }")
        append(".fw { font-weight:bold; } .center { text-align:center; } .right { text-align:right; }")
        append(".mt { margin-top:8pt; } .small { font-size:9.0pt; color:#555; }")
        append(".note { font-size:9.0pt; color:#555; font-style:italic; }")
        append("ol.enc { margin:6pt 0; padding-left:18pt; } ol.enc li { margin:2pt 0; }")
        append(".sheet { margin:0 0 18pt; }")
        append("</style></head><body><div class=\"WordSection1\">")
        append(bodyHtml)
        append("</div></body></html>")
    }

    /** `cacheDir/exports/<name>.doc` लिहून संचिका परत करते. */
    fun write(context: Context, baseFileName: String, title: String, bodyHtml: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, sanitize(baseFileName) + ".doc")
        // BOM — काही Word आवृत्त्या meta charset पेक्षा BOM ला प्राधान्य देतात; तो नसल्यास
        // देवनागरी मजकूर विकृत दिसतो.
        file.outputStream().use { out ->
            out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            out.write(wrap(title, bodyHtml).toByteArray(Charsets.UTF_8))
        }
        return file
    }

    /** संचिका लिहून OS चे share पत्रक उघडते, जेणेकरून ती Word मध्ये उघडता/पाठवता येईल. */
    fun writeAndShare(
        context: Context,
        baseFileName: String,
        title: String,
        bodyHtml: String,
    ): Boolean {
        return try {
            val file = write(context, baseFileName, title, bodyHtml)
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = MIME
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Word"))
            true
        } catch (t: Throwable) {
            false
        }
    }
}
