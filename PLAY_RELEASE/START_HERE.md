# START HERE — Play Store submission

**Ai Office** (`com.officerdiary`) — renamed from "Ai प्रशासन".

Everything for the resubmission is in this one folder. Nothing else is needed.

---

## The two files you actually use

| Open this | For |
|---|---|
| **`PLAY_UPLOAD_WALKTHROUGH.md`** | The click-by-click guide. **Start here.** Every button, every value to type, in Console order. |
| **`FULL_DESCRIPTION.txt`** | The store description. Open in Notepad, Ctrl+A, Ctrl+C, paste into Play. 3,580 chars. |

## The file you upload

```
E:\Dad Project\PLAY_RELEASE\app-release.aab
```

49.6 MB · versionCode **7** · versionName **1.1.0** · signed · 0 API-key literals.

> This is a **copy** taken 14 Sep 14:13. If Claude rebuilds the app for any
> reason, the fresh build lands in `app\build\outputs\bundle\release\` and this
> copy goes stale. Ask for a refreshed copy after any rebuild.

---

## Values you will be asked for

| Field | Value |
|---|---|
| Short description | `Independent Marathi reference app: rules, GRs, pay and pension calculators` |
| Privacy policy URL | `https://rajaaryan779.github.io/privacy/` |
| Data deletion URL | `https://rajaaryan779.github.io/privacy/delete/` |
| Package name | `com.officerdiary` |
| Version | 1.1.0 (7) |
| Government app? | **No** |
| Financial features? | **No** |
| Financial info collected? | **Yes** |
| Messages shared with third parties? | **Yes** |

---

## Three things that will get you rejected again

1. **App access credentials.** The app is fully gated behind login
   (`AppNavigation.kt:134`). Without a working test account in
   *App content → App access*, the reviewer sees only the login screen and can
   assess nothing. **Verify the credentials work before submitting.**

2. **Partial paste of the description.** Clear the field and **confirm the
   counter reads `0 / 4000`** before pasting. The last rejection quoted a stray
   `2` and an old section that should have been deleted — that is what a partial
   paste leaves behind.

3. **Data safety omissions.** Financial info → **Yes** (saved pay/pension/GPF
   figures). Messages → **Shared = Yes** (AI chat text goes to Groq, Gemini,
   NVIDIA, OpenRouter).

---

## Other files here

| File | What it is |
|---|---|
| `PLAY_SUBMIT_CHECKLIST.md` | Condensed tickable version of the walkthrough |
| `PLAY_STORE_DESCRIPTION.md` | Working notes on why the description reads as it does |
| `PLAY_APPEAL_TEXT.md` | Draft appeal text, if an appeal is ever needed |
| `MISLEADING_CLAIMS_INAPP_TODO.md` | The in-app fixes list (all applied) |
| `privacy-policy-source/` | Source of the two published policy pages |

---

## After approval — two open items

**Rotate the API keys pasted into chat.** `[REDACTED — rotate this key]` works and is
obfuscated inside the APK, but it was typed into a stored conversation. Generate
a replacement at build.nvidia.com, revoke the old one, edit `local.properties`
yourself, then tell Claude "key rotated" and it rebuilds without seeing the
value. Also revoke the opencode key `sk-c33bLn40…` — it never worked.

**Purchases are blocked.** The deployed Firestore rules stop the client writing
subscription fields, which is correct (otherwise any user can grant themselves
Premium). But it also means real purchases fail until a Cloud Function verifies
Play receipts server-side. Harmless while the app is suspended; must be fixed
before relying on subscription revenue. That same function would move all five
AI keys off the device — the permanent fix for key exposure.
