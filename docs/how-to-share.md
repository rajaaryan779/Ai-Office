# How to send Officer Diary to people

You now have a signed release APK at:

```
E:\Dad Project\app\build\outputs\apk\release\app-release.apk   (136 MB)
```

Choose one of the paths below based on how many people you're sending to.

---

## ⚠️ One thing you MUST do first

**Back up the keystore.** It's at:
```
E:\Dad Project\keystore\officer-diary-release.jks
E:\Dad Project\local.properties           (has the password)
```

**If you lose this keystore, you can NEVER update the app on Play Store again** — you'd have to publish as a new app, losing all reviews and ratings. Copy both files to a USB drive, Google Drive (private), or password manager.

The keystore password is stored in `local.properties` (which is git-ignored — never commit it).

---

## Path 1: Share to 1–10 people right now (~5 min)

Best for: dad, family, close colleagues, quick "try this and tell me what's broken" testing.

1. Go to https://drive.google.com → **+ New → File upload** → pick `app-release.apk`
2. Wait for upload (136 MB)
3. Right-click the uploaded file → **Share → General access → Anyone with the link** → Copy link
4. Send the link via WhatsApp/email with this message:

> **Officer Diary — Maharashtra govt employee app (व्हर्जन 1.0)**
>
> 📱 अधिकारी डायरी अॅप:
> 1. खालील लिंकवरून फाइल डाउनलोड करा (~136 MB)
> 2. फोन सेटिंग्जमध्ये Chrome / Drive ला "Install unknown apps" परवानगी द्या
> 3. APK वर टॅप करून इन्स्टॉल करा
> 4. ईमेलने नोंदणी करा
>
> लिंक: [paste your Drive link]
>
> कोणत्याही अडचणीसाठी मला कळवा.

### What the recipient does

1. Tap the link → Drive opens → tap download
2. Open the downloaded APK from notifications
3. Android shows "For your security, your phone isn't allowed to install unknown apps from this source" → tap **Settings** → toggle **"Allow from this source"** → back
4. Tap **Install** → wait ~30 sec → **Open**
5. Sign up with email + password, pick department, start using

**Play Protect** may show "App not verified" warning the first time — that's expected because the app isn't on Play Store. Tap **Install anyway**.

---

## Path 2: Share to a structured test group (~30 min one-time)

Best for: 10–50 testers, version management, "release notes" included.

### Firebase App Distribution (free, no Play Store needed)

1. Go to https://console.firebase.google.com/u/0/project/officer-diary-2ee32
2. Left sidebar → **Run → App Distribution** → **Get started**
3. Click **Upload your first release**
4. Drag in `app-release.apk`
5. Click **Add testers** → paste emails (comma-separated)
6. Type release notes (in Marathi if you want):
   > पहिली टेस्ट आवृत्ती. कृपया प्रत्येक टॅब वापरून पाहा आणि अडचणी कळवा.
7. Click **Distribute**

**Testers get:**
- Email invite with a link
- They install the **Firebase App Tester** app once (from Play Store)
- All future versions show up automatically in that app
- You can push updates whenever — they just tap update

This is what real companies do for closed beta testing. Much better than emailing APK every time.

---

## Path 3: Publish to Google Play Store (~3–5 hours + ₹2,000)

Best for: making this discoverable to all Maharashtra govt employees.

### One-time setup

1. Pay the **Google Play Console** registration: ₹2,000 (one-time, lifetime)
   - https://play.google.com/console/signup
2. Verify identity (Aadhaar / PAN)
3. Wait ~2 days for approval

### Per-app setup (this app)

1. **Create app** in Play Console with:
   - App name: **Officer Diary - अधिकारी डायरी**
   - Default language: Marathi (mr-IN)
   - Free, declared as not directed to children
2. **Privacy policy URL** — you MUST host one. Easiest option:
   - Create a Google Sites page or Notion page
   - Cover: what data you collect (email, dept, help-request text), how it's stored (Firebase), Firebase security, contact info
3. **Build → App bundle**: change `assembleRelease` to `bundleRelease`, upload the resulting `.aab` file
4. Fill the **Content rating** questionnaire
5. Upload at least 2 phone screenshots (you can grab them from the emulator)
6. Set **target audience** (18+, govt employees)
7. Submit for review → typically 1–7 days

After approval, you'll have a Play Store link like:
```
https://play.google.com/store/apps/details?id=com.officerdiary
```

You can share that anywhere — no more "enable unknown sources" friction.

---

## What's in the release APK vs the debug one

| | Debug (`app-debug.apk`) | Release (`app-release.apk`) |
|---|---|---|
| Size | 144 MB | 136 MB |
| Signed with | Auto-generated debug key | **Your** keystore (officer-diary-release.jks) |
| Update-compatible with future versions? | No — debug key changes every dev machine | Yes — same key forever |
| Performance | Slightly slower (debug runtime checks) | Faster |
| For sharing | Personal testing only | **Use this for everyone else** |

---

## To rebuild the release APK later (after code changes)

```powershell
cd "E:\Dad Project"
.\gradlew assembleRelease
```

Output: `E:\Dad Project\app\build\outputs\apk\release\app-release.apk`

Bump the version each time in `app/build.gradle.kts`:

```kotlin
versionCode = 2     // increment this every release
versionName = "1.1" // human-readable
```

Play Store rejects duplicate versionCodes — even if rebuilding the same code.

---

## Common problems & fixes

| Problem | Cause | Fix |
|---|---|---|
| "Parse error" on install | Phone Android version < 7.0 | minSdk is 24 (Android 7.0). Phone too old. |
| "App not installed" without other text | Old version already installed with different signature | Uninstall the old one first |
| "Can't install on this device" | Internal storage low | Need 200 MB+ free |
| Recipient can't see Drive file | Drive sharing set to "Restricted" | Switch to "Anyone with the link" |

---

Last updated: 2026-06-07
