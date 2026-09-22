package com.officerdiary.ui.security

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * गळती-शोध जलचिन्ह (leak-tracing watermark).
 *
 * स्क्रीनशॉट व स्क्रीन रेकॉर्डिंग `FLAG_SECURE` ने आधीच बंद केलेले आहे (पहा MainActivity).
 * मात्र **दुसऱ्या मोबाइलने पडदा छायाचित्रित करणे** कोणतीही आज्ञावली रोखू शकत नाही — कॅमेरा
 * ॲपच्या नियंत्रणाबाहेर असतो. त्यावरचा व्यवहार्य उपाय म्हणजे प्रतिबंध नव्हे, तर **ओळख**:
 * पडद्यावर पाहणाऱ्याचे नाव, खाते-ओळख व वेळ अंधुकपणे उमटवणे. अशा छायाचित्रातून ते कोणी व
 * केव्हा घेतले हे कळते, त्यामुळे गळतीला जबाबदारी चिकटते.
 *
 * रंगछटा जाणीवपूर्वक अतिशय फिकट आहे — वाचनात अडथळा येऊ नये, पण छायाचित्रात मात्र मजकूर
 * स्पष्ट दिसावा.
 */

/** जलचिन्ह किती फिकट — वाचनीयता व छायाचित्रातील स्पष्टता यांचा समतोल. */
private const val WATERMARK_ALPHA = 0.07f

/** तिरपेपणा (अंश). सरळ ओळींपेक्षा तिरपा मजकूर पिकात लपवणे कठीण. */
private const val WATERMARK_ANGLE_DEG = -30f

private const val TILE_GAP_X = 96f
private const val TILE_GAP_Y = 132f

/**
 * पाहणाऱ्याची ओळख + वेळ, दर मिनिटाला ताजी होणारी.
 *
 * वेळ मिनिटापर्यंतच ठेवली आहे — गळती कधी झाली हे शोधण्यास ती पुरेशी आहे आणि दर सेकंदाला
 * पुन्हा रेखाटण्याचा भार पडत नाही.
 */
@Composable
fun rememberWatermarkLabel(name: String, accountId: String): String {
    /*
     * पूर्वी इथे दर ६० सेकंदाला चालणारा टाइमर होता, जो tick वाढवून संपूर्ण ॲपची
     * पुनर्रचना (recomposition) घडवत असे. पण buildLabel आता स्थिर मजकूरच परत
     * करते — म्हणजे दर मिनिटाला तेच अक्षर पुन्हा काढले जात होते. फक्त बॅटरी
     * खर्च होत होती. वेळेवर आधारित जलचिन्ह पुन्हा हवे असल्यास टाइमर परत
     * आणावा लागेल; तोवर तो काढून टाकला आहे.
     */
    return remember(name, accountId) {
        buildLabel(name, accountId, System.currentTimeMillis())
    }
}

/** ॲपचे नाव — जलचिन्हात हेच उमटते. */
const val WATERMARK_TEXT = "Ai Office"

/**
 * जलचिन्हाचा मजकूर.
 *
 * पूर्वी येथे पाहणाऱ्याचे नाव, खाते-ओळख व वेळ उमटत होती, म्हणजे गळलेल्या छायाचित्रावरून ते
 * कोणी घेतले हे कळत असे. आता फक्त ॲपचे नाव उमटते — म्हणजे हे ओळखचिन्ह (branding) आहे,
 * गळती-शोध नाही. छायाचित्र कोणत्या ॲपचे आहे हे कळते, पण कोणी काढले हे कळत नाही.
 *
 * [name] व [accountId] जाणीवपूर्वक वापरलेले नाहीत; ओळख पुन्हा हवी असल्यास ती येथेच
 * जोडता येईल.
 */
internal fun buildLabel(name: String, accountId: String, millis: Long): String = WATERMARK_TEXT

/**
 * पडद्यावर तिरपे, पुनरावृत्त जलचिन्ह रेखाटते.
 *
 * हे `drawWithContent` मध्ये आशयानंतर रेखाटले जाते, त्यामुळे ते सर्वांत वर दिसते पण
 * स्पर्श-घटना अडवत नाही — खालचा कोणताही घटक नेहमीप्रमाणे चालतो.
 */
@Composable
fun rememberWatermarkPainter(label: String, tint: Color): WatermarkPainter {
    val measurer = rememberTextMeasurer()
    return remember(label, tint, measurer) { WatermarkPainter(label, tint, measurer) }
}

class WatermarkPainter(
    private val label: String,
    private val tint: Color,
    private val measurer: TextMeasurer,
) {
    private val style = TextStyle(fontSize = 11.sp, color = tint.copy(alpha = WATERMARK_ALPHA))

    private var measured: TextLayoutResult? = null

    fun draw(scope: DrawScope) {
        val layout = measured ?: measurer.measure(label, style).also { measured = it }
        val stepX = layout.size.width + TILE_GAP_X
        val stepY = layout.size.height + TILE_GAP_Y
        if (stepX <= 0f || stepY <= 0f) return

        scope.rotate(degrees = WATERMARK_ANGLE_DEG) {
            // फिरवल्यामुळे कोपरे उघडे पडतात; म्हणून पडद्याबाहेरही एक फेरी जास्त रेखाटतो.
            var y = -size.height
            while (y < size.height * 2) {
                var x = -size.width
                while (x < size.width * 2) {
                    drawText(layout, topLeft = Offset(x, y))
                    x += stepX
                }
                y += stepY
            }
        }
    }
}
