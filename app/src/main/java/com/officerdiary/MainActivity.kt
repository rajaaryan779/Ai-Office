package com.officerdiary

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalContext
import com.officerdiary.auth.AuthRepository
import com.officerdiary.auth.UserPreferences
import com.officerdiary.auth.UserProfile
import com.officerdiary.navigation.AppNavigation
import com.officerdiary.ui.security.rememberWatermarkLabel
import com.officerdiary.ui.security.rememberWatermarkPainter
import com.officerdiary.ui.theme.OfficerDiaryTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        /*
         * स्क्रीनशॉट व स्क्रीन रेकॉर्डिंग प्रतिबंध.
         *
         * FLAG_SECURE संपूर्ण ॲपच्या विंडोला लागू होतो — त्यामुळे स्क्रीनशॉट, स्क्रीन रेकॉर्डिंग,
         * स्क्रीन मिररिंग/कास्टिंग बंद होते आणि "अलीकडील ॲप्स" (Recents) मध्येही आशय दिसत नाही.
         *
         * मर्यादा: ॲपमधून उघडलेली PDF दुसऱ्या ॲपमध्ये (व्ह्यूअर) उघडते; तेथे हा प्रतिबंध लागू
         * होत नाही. तसेच root केलेल्या उपकरणावर किंवा adb द्वारे हा प्रतिबंध टाळता येऊ शकतो —
         * हा गैरवापर रोखण्याचा उपाय आहे, पूर्ण सुरक्षा हमी नव्हे.
         */
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE,
        )

        enableEdgeToEdge()
        setContent {
            OfficerDiaryTheme {
                /*
                 * FLAG_SECURE कॅमेरा रोखू शकत नाही — दुसऱ्या मोबाइलने पडदा छायाचित्रित करणे
                 * कोणत्याही ॲपला थांबवता येत नाही. म्हणून संपूर्ण ॲपवर अंधुक जलचिन्ह: पाहणाऱ्याचे
                 * नाव, खाते-ओळख व वेळ. यामुळे गळती रोखली जात नाही, पण ती कोणी केली हे कळते.
                 */
                val context = LocalContext.current
                val profile by UserPreferences.profileFlow(context)
                    .collectAsState(initial = UserProfile())
                val label = rememberWatermarkLabel(
                    name = profile.name,
                    accountId = AuthRepository.currentUser?.uid.orEmpty(),
                )
                val painter = rememberWatermarkPainter(
                    label = label,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        // आशयानंतर रेखाटले जाते म्हणून सर्वांत वर दिसते, पण स्पर्श अडवत नाही.
                        .drawWithContent {
                            drawContent()
                            painter.draw(this)
                        }
                ) {
                    AppNavigation()
                }
            }
        }
    }
}
