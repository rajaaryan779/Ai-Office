import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val nvidiaKey: String = localProps.getProperty("NVIDIA_API_KEY", "")
// Stand-ins for NVIDIA. All of these speak the same OpenAI chat-completions dialect (Gemini
// via its OpenAI-compatible endpoint), so a key is all that is needed to bring one online;
// leaving one blank simply skips it.
val geminiKey: String = localProps.getProperty("GEMINI_API_KEY", "")
val openRouterKey: String = localProps.getProperty("OPENROUTER_API_KEY", "")
val groqKey: String = localProps.getProperty("GROQ_API_KEY", "")   // Groq  — api.groq.com
val xaiKey: String = localProps.getProperty("XAI_API_KEY", "")     // Grok  — api.x.ai (xAI)
// डिजिटल पुस्तके फक्त या एका खात्यासाठी उघडतात. ईमेल repo मध्ये न ठेवता local.properties मध्ये ठेवा.
// रिकामे असल्यास पुस्तके सर्वांसाठी बंद राहतात.
val booksOwnerEmail: String = localProps.getProperty("BOOKS_OWNER_EMAIL", "").trim()
val releaseStoreFile: String? = localProps.getProperty("RELEASE_STORE_FILE")
val releaseStorePassword: String? = localProps.getProperty("RELEASE_STORE_PASSWORD")
val releaseKeyAlias: String? = localProps.getProperty("RELEASE_KEY_ALIAS")
val releaseKeyPassword: String? = localProps.getProperty("RELEASE_KEY_PASSWORD")

android {
    namespace = "com.officerdiary"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.officerdiary"
        minSdk = 24
        targetSdk = 36
        /*
         * ⚠ अपलोड करण्यापूर्वी: Play Console -> Release -> App bundle explorer
         * मध्ये आजवर वापरलेला सर्वोच्च versionCode पहा आणि त्यापेक्षा मोठा क्रमांक
         * इथे ठेवा. Play प्रत्येक versionCode कायमचा राखून ठेवते — नाकारलेल्या
         * आवृत्त्यांचाही. तोच क्रमांक पुन्हा वापरल्यास अपलोड नाकारले जाते.
         */
        versionCode = 7
        versionName = "1.1.0"

        vectorDrawables { useSupportLibrary = true }
        // Marathi-only UI: default resources are Marathi; no locale qualifiers.

        /*
         * API किल्ल्या XOR-obfuscated स्वरूपात साठवल्या जातात.
         *
         * हे संपूर्ण संरक्षण नाही — ठाम हल्लेखोर runtime मध्ये किल्ली मिळवू शकतो.
         * याचा हेतू फक्त एवढाच की APK मध्ये "gsk_…" / "nvapi-…" अशी सरळ अक्षरे
         * राहू नयेत, कारण स्वयंचलित scraper नेमके तेच शोधतात.
         *
         * खरा उपाय: या कॉल्स सर्व्हरमार्फत (Firebase Cloud Function) पाठवणे, जेणेकरून
         * किल्ली अ‍ॅपमध्ये कधीच येणार नाही. तो बदल होईपर्यंत हे तात्पुरते संरक्षण.
         */
        fun obf(raw: String): String {
            if (raw.isBlank()) return "\"\""
            val k = 0x5A
            val hex = raw.toByteArray(Charsets.UTF_8)
                .joinToString("") { b -> "%02x".format((b.toInt() xor k) and 0xFF) }
            return "\"$hex\""
        }
        buildConfigField("String", "NVIDIA_API_KEY", obf(nvidiaKey))
        buildConfigField("String", "GEMINI_API_KEY", obf(geminiKey))
        buildConfigField("String", "OPENROUTER_API_KEY", obf(openRouterKey))
        buildConfigField("String", "GROQ_API_KEY", obf(groqKey))
        buildConfigField("String", "XAI_API_KEY", obf(xaiKey))
        buildConfigField("String", "BOOKS_OWNER_EMAIL", obf(booksOwnerEmail.lowercase()))
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    signingConfigs {
        if (!releaseStoreFile.isNullOrBlank()) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // R8 on: shrinks + obfuscates. Keep rules live in proguard-rules.pro.
            // This also makes the compiled BuildConfig API keys far harder to recover,
            // though the real fix is to proxy the LLM calls server-side.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (!releaseStoreFile.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests {
            // The regression suite exercises pure Kotlin (calculators, rule tables, asset
            // manifests). Returning defaults instead of throwing keeps an incidental
            // android.* touch from failing an otherwise valid test.
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation("com.google.firebase:firebase-storage")  // ← Firebase Storage
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.okhttp)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.appcompat)

    // Google Play Billing (Play Console requires 8.0.0+; using latest stable)
    implementation("com.android.billingclient:billing:9.1.0")

    // Google Sign-In via Credential Manager (the replacement for the deprecated
    // GoogleSignInClient / startActivityForResult flow).
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    // Payments go through Google Play Billing (above). The Stripe SDK and the Retrofit
    // stack it needed were dropped along with the unused SubscriptionRepository that
    // targeted a placeholder backend URL.

    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
}
