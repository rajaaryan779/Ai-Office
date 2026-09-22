# In-app changes for the Misleading Claims fix (do after the listing update)

Google's reviewers open the app, not just the listing. The listing fix in
`PLAY_STORE_DESCRIPTION.md` is step 1 and may be enough to pass this round,
but do these to be safe and to avoid a repeat rejection. Each needs a new
build + release.

Build: `& "E:\Dad Project\gradlew.bat" -p "E:\Dad Project" installDebug`

---

## 1. About / Sources screen (highest value)

New screen `ui/about/AboutScreen.kt`, route `"about"`, reachable from Profile
and from the drawer/overflow. Content:

- The disclaimer paragraph (same wording as the listing):
  "Ai Office is an independent reference app. It is not affiliated with,
  endorsed by, or an official product of the Government of Maharashtra or any
  government body. ..."
- A "Official sources" list, each row a tappable link that opens in a browser
  (reuse the pattern in `ui/websites/WebsitesScreen.kt` + `webview/...` route,
  or `Intent(ACTION_VIEW)`):
  - Government Resolutions - https://gr.maharashtra.gov.in
  - Government of Maharashtra - https://maharashtra.gov.in
  - Finance Department - https://finance.maharashtra.gov.in
  - Directorate of Accounts and Treasuries - https://mahakosh.gov.in
  - Sevaarth - https://sevaarth.mahakosh.gov.in
- "This app is for reference only. Verify against official government orders."

Add strings to `res/values/strings.xml` (and the Marathi set).

## 2. Show the official source on every GR

In `ui/gr/GrDirectoryScreen.kt` and the GR detail view: below each GR add a
small tappable line:

  स्रोत: gr.maharashtra.gov.in  ↗

Link target: the GR's own page if the ID/URL is stored
(`data/ArchiveGrRepository.kt` / `GrTextRepository.kt` - check what identifier
is kept), otherwise the portal root `https://gr.maharashtra.gov.in`.

## 3. AI Assistant answers

The answer card already attaches the source GR. Make that attachment a
tappable link to the GR (in-app GR view is fine) and add one line under the
answer: "उत्तर संबंधित शासन निर्णयाच्या मजकुरावर आधारित आहे. अधिकृत आदेश
gr.maharashtra.gov.in वर तपासा."

## 4. First-run / splash disclaimer (optional but strong)

A one-time dialog on first launch (persist a flag in `AppPreferences.kt`):
"Ai Office is an independent app, not a government product. Information is for
reference; verify against official orders." [Samajle / OK]

## 5. Rename the "Websites" screen source

`data/Websites.kt` currently lists only `gramvikaseseva.com` (a private site).
Either:
- add the official `*.maharashtra.gov.in` / `mahakosh.gov.in` links to that
  list so the screen leads with official sources, or
- keep gramvikaseseva.com but clearly label the section
  "उपयुक्त संदर्भ संकेतस्थळे (खाजगी)" and put the official sources first.
  (Never use "अनधिकृत" — in Marathi it reads as "we had no permission",
  i.e. an admission of wrongdoing, rather than "independent".)

## 6. Sweep for "official"-sounding copy

Search the app strings for words that imply government status and qualify them:

  grep -ri "official\|शासकीय\|अधिकृत\|सरकारी\|Government of Maharashtra" \
    app/src/main/res app/src/main/java --include=*.xml --include=*.kt

Anywhere the app describes *itself* (not the source material) as official,
change it.
