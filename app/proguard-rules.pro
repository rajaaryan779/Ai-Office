# ─────────────────────────────────────────────────────────────────────────────
#  Ai प्रशासन — ProGuard / R8 rules
#
#  R8 is enabled for release (isMinifyEnabled = true). These rules keep the
#  classes that are resolved REFLECTIVELY at runtime; without them R8 renames
#  the fields and Firestore/Gson-style mapping silently returns nulls.
# ─────────────────────────────────────────────────────────────────────────────

# --- Firestore POJOs -------------------------------------------------------
# SavedForm is deserialized with doc.toObject(SavedForm::class.java), which maps
# Firestore document fields onto property names by reflection. Renaming the
# fields breaks every saved calculator entry.
-keep class com.officerdiary.data.SavedForm { *; }
-keepclassmembers class com.officerdiary.data.SavedForm {
    <init>(...);
    <fields>;
}

# Any other model that may be added to Firestore mapping later.
-keepclassmembers class com.officerdiary.data.** {
    <init>(...);
    <fields>;
}

# --- Firebase --------------------------------------------------------------
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes RuntimeVisibleAnnotations
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# --- Kotlin ----------------------------------------------------------------
-keep class kotlin.Metadata { *; }
-keepclassmembers class **$WhenMappings { <fields>; }
-dontwarn kotlin.**

# --- Coroutines ------------------------------------------------------------
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-dontwarn kotlinx.coroutines.**

# --- Play Billing ----------------------------------------------------------
-keep class com.android.billingclient.** { *; }
-dontwarn com.android.billingclient.**

# --- Credential Manager / Google Sign-In ------------------------------------
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# --- org.json (used to parse assets: topics.json, pay_reckoner.json) --------
-keep class org.json.** { *; }

# --- WebView JS interfaces (rulebook HTML tools) ---------------------------
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# --- Strip logging from release --------------------------------------------
# Removes android.util.Log calls so nothing is written to logcat in production.
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}
