# Ai-Prashashan (अधिकारी डायरी / Officer Diary)

A Marathi-language Android app for Maharashtra government employees. It bundles
official Government Resolutions (GRs), salary/pension calculators, and an
AI assistant that answers service-rule questions grounded in the GR text.

> ⚠️ Independent app — **not** affiliated with the Government of Maharashtra.
> All original rights to the GRs belong to the Government; only public-domain
> GRs meant for citizens and employees are included, for informational use only.

## Features

- **Topics & GRs** — ~90 employee topics (pay commissions, pension/NPS, leave,
  promotions, departmental inquiry, etc.) backed by official GR PDFs.
- **Calculators** — Pay Fixation, Income Tax, DA, Gratuity, Pension, GPF, GIS,
  with XLSX export.
- **AI assistant** — TF-IDF retrieval over GR names/keywords/text (Marathi-aware
  tokenizer with Devanagari-digit and ordinal normalization) feeding NVIDIA Nemotron 3 Ultra.
- **Help board** — peer help-requests via Firestore.
- **Bookmarks, search, reference books, department websites.**

## Tech stack

- Kotlin + Jetpack Compose (Material 3), Navigation Compose
- Firebase Auth + Firestore
- Cloudflare R2 for GR PDF/text hosting
- NVIDIA Nemotron 3 Ultra (via OkHttp, OpenAI-compatible API) for the assistant
- `minSdk 24`, `targetSdk 35`, `applicationId com.officerdiary`

## Project layout

```
app/            Android app (Compose UI, tools, AI, data layers)
scripts/        Python/PowerShell content pipeline (GR download, OCR, upload)
docs/           Firestore rules, sharing/distribution notes
```

## Building

1. Create `local.properties` (git-ignored) with:
   ```properties
   NVIDIA_API_KEY=your-key
   # only needed for the scripts/ocr_scanned_grs.py content pipeline tool:
   GEMINI_API_KEY=your-key
   # release signing (optional):
   RELEASE_STORE_FILE=keystore/your-release.jks
   RELEASE_STORE_PASSWORD=...
   RELEASE_KEY_ALIAS=...
   RELEASE_KEY_PASSWORD=...
   ```
2. Add your own `app/google-services.json` from Firebase.
3. Build: `./gradlew assembleDebug`

## Content pipeline (`scripts/`)

Copy `scripts/secrets_local.example.py` to `scripts/secrets_local.py` (git-ignored)
and fill in your Cloudflare R2 credentials + Firebase admin key path. Then use
`upload_grs.py`, `extract_gr_text.py`, `ocr_local_tesseract.py`, etc.

`gr_download.py` / `gr_history.py` fetch GRs from the public Maharashtra GR portal.

## Security notes

Secrets are **never** committed: `local.properties`, `keystore/`, `google-services.json`,
the Firebase admin key, and `scripts/secrets_local.py` are all git-ignored.
See `docs/firestore-rules.md` for the production Firestore rules.
