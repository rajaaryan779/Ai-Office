# Play Console — click-by-click walkthrough

Ai Office · `com.officerdiary` · v1.1.0 (versionCode 7)

Follow top to bottom. Every value you need to type is in a code block — copy it
exactly. Nothing here needs a judgement call.

Estimated time: 30–45 minutes, most of it the Data safety form.

---

## Before you start — have these open

**1. The file manager**, at this folder:

```
E:\Dad Project\PLAY_RELEASE\
```

The file you want is `app-release.aab` (49.6 MB). **Not** `.apk` — Play only
accepts `.aab` for new releases.

**2. Notepad**, with this file open:

```
E:\Dad Project\PLAY_RELEASE\FULL_DESCRIPTION.txt
```

**3. Chrome/Brave**, signed in to the Google account that owns the Play
developer profile, at:

```
https://play.google.com/console
```

---

# PART 1 — Upload the build

### Step 1.1

Open <https://play.google.com/console>. Click your app **Ai Office** in the
app list.

### Step 1.2

Left sidebar → **Test and release** → **Production**.

(Older layouts: **Release** → **Production**.)

### Step 1.3

Blue button, top right: **Create new release**.

### Step 1.4 — App signing

If a box appears saying *"Use Play App Signing"*, click **Continue**.
You are already enrolled from your first release; this just confirms it.

### Step 1.5 — Upload

In the **App bundles** panel, click **Upload**.

Browse to:

```
E:\Dad Project\PLAY_RELEASE\app-release.aab
```

Select it. Wait for the upload bar to finish (~1–2 min on a normal connection).

### Step 1.6 — Verify what Play detected

When it finishes you should see a row showing:

| Field | Expected |
|---|---|
| Version code | **7** |
| Version name | **1.1.0** |
| API levels | 24 – 36 |

> **If you get "Version code 7 has already been used"** — a previous rejected
> upload burned that number. Play never releases a version code, even for
> rejected builds. Tell Claude and it will bump to 8 and rebuild in ~3 minutes.
> Do **not** try to edit the number in the Console; it comes from the build.

### Step 1.7 — Release details

**Release name** field:

```
1.1.0 (7)
```

**Release notes** — click into the `<en-US>` box and paste:

```
Updated official source links, added account deletion, improved keyboard
navigation, and security fixes.
```

### Step 1.8

Click **Save** (bottom right).

**Do NOT click "Review release" yet.** Finish Parts 2–4 first — the listing and
declarations must be correct *before* the review starts, or you get rejected on
the old content again.

---

# PART 2 — Store listing

> This is where the last three rejections happened. Read Step 2.3 carefully.

### Step 2.1

Left sidebar → **Grow** → **Store presence** → **Main store listing**.

### Step 2.2 — App name

Look at the **App name** field.

If it currently reads something like
*"Ai Administration - A Complete Guide for Maharashtra Government Employees"*,
replace it with:

```
Ai Office
```

**Why:** a name promising a "complete guide" for *government employees* implies
official status, which is itself a Misleading Claims trigger. The app name should
be a name, not a claim.

### Step 2.3 — Short description (max 80 characters)

Click the **Short description** field.

1. **Ctrl+A**
2. **Delete**
3. Paste:

```
Independent Marathi reference app: rules, GRs, pay and pension calculators
```

Counter should read **74 / 80**.

### Step 2.4 — Full description (max 4000) ← THE CRITICAL STEP

The last rejection quoted your description back with a stray `2` in it and an old
"WHO IS IT FOR" section that should have been gone. That is the signature of a
partial paste — the old text was never fully cleared.

Do this exactly:

1. Open `E:\Dad Project\PLAY_RELEASE\FULL_DESCRIPTION.txt` in Notepad
2. In Notepad: **Ctrl+A**, then **Ctrl+C**
3. Switch to the browser, click inside the **Full description** box
4. **Ctrl+A**
5. **Delete**
6. **STOP. Look at the character counter under the box.**
   **It must read `0 / 4000`.** If it reads anything else, press Ctrl+A and
   Delete again until it reads zero.
7. **Ctrl+V**
8. Counter should now read **3580 / 4000**

If it reads 4033 or anything above 4000, the old text is still partly there —
go back to step 4.

### Step 2.5

Click **Save** (bottom right). Wait for the green "Changes saved" toast.

---

# PART 3 — App content declarations

Left sidebar → **Policy** → **App content**.

You will see a list of sections. Work through these.

### Step 3.1 — Privacy policy

Click **Privacy policy** → **Start** (or **Manage**).

Paste into the URL field:

```
https://rajaaryan779.github.io/privacy/
```

Click **Save**.

*(Optional sanity check: open that URL in a new tab first. It should show
"Privacy Policy · Ai Office". It has been verified reachable.)*

### Step 3.2 — Ads

Click **Ads** → **Start**.

> Does your app contain ads? → **No, my app does not contain ads**

**Save**.

### Step 3.3 — App access ← MANDATORY, DO NOT SKIP

Click **App access** → **Start**.

**Your app is fully gated behind login.** `AppNavigation.kt:134` does:

```kotlin
if (user == null) {
    LoginScreen(onAuthenticated = { loginVersion++ })
    return
}
```

A reviewer who opens the app without credentials sees **only the login screen**
and can assess nothing. That alone gets an app rejected, and it is a plausible
contributor to the earlier rejections.

Select: **All or some functionality is restricted**

Click **Add new instruction**:

| Field | Value |
|---|---|
| Name | `Reviewer login` |
| Username | *(an email you have registered in the app)* |
| Password | *(that account's password)* |
| Any other instructions | `Sign in with email and password on the first screen. All tools are then accessible.` |

> **You must have a working test account.** If you do not, create one before
> submitting: install the AAB on a phone or emulator, tap **Sign up**, register
> with an email you control, and put those exact credentials here.
>
> Then **verify them yourself** — sign out, sign back in with those credentials,
> and confirm the dashboard loads. If they do not work for you, they will not
> work for the reviewer, and the app is rejected without anyone seeing a single
> feature.

**Save**.

### Step 3.4 — Content ratings

Click **Content ratings** → **Start questionnaire**.

- Email address: your own
- Category: **Reference, News, or Educational**

Then answer the questionnaire. For this app, everything is **No**:
violence, sexuality, profanity, drugs, gambling, horror.

When asked about user interaction: answer **No** to *"Does the app allow users
to interact or exchange content?"* — the help desk feature was removed, so
there is no user-to-user content anywhere in the app now. Answer **No** to
location sharing too.

Submit. You will get a rating (likely PEGI 3 / Everyone).

### Step 3.5 — Target audience and content

Click **Target audience and content** → **Start**.

Target age groups: tick **18 and over** only.

> Is your app designed for children? → **No**

**Save**.

### Step 3.6 — Government apps ← IMPORTANT

Click **Government apps** → **Start**.

> Is your app a government app, or developed on behalf of a government entity?

Answer: **No**

**Why this matters:** answering Yes requires proof of government authorisation,
which you do not have and do not need. The app is independent — every rulebook
now carries a disclaimer saying so, and the store description opens with one.
This answer must be consistent with that.

**Save**.

### Step 3.7 — Financial features

Click **Financial features** → **Start**.

> Does your app provide any financial features? → **No, my app does not provide
> any financial features**

**Why:** the app performs salary and pension *arithmetic*. It does not lend,
bank, transfer money, or trade. Google Play Billing handles the subscription,
which does not count as a financial feature of your app.

**Save**.

### Step 3.8 — Health / other sections

Any remaining sections (Health apps, Data deletion, News apps) — answer **No**
or "Not applicable" as they apply. None of them describe this app.

---

# PART 4 — Data safety

Left sidebar → **Policy** → **App content** → **Data safety** → **Start**.

This is the longest form. Take it in the four screens Play presents.

### Screen 1 — Overview

Just an explainer. Click **Next**.

### Screen 2 — Data collection and security

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **Yes** |
| Is all of the user data collected by your app encrypted in transit? | **Yes** |
| Do you provide a way for users to request that their data is deleted? | **Yes** |

When the deletion URL box appears, paste:

```
https://rajaaryan779.github.io/privacy/delete/
```

*(Encryption answer is truthful: `AndroidManifest.xml` sets
`android:usesCleartextTraffic="false"`, so the app cannot send plain HTTP.)*

Click **Next**.

### Screen 3 — Data types

You now tick which categories apply. Tick **exactly** these four groups:

- [x] **Personal info** → then tick: **Name**, **Email address**
- [x] **Financial info** → then tick: **Other financial info**
- [x] **Messages** → then tick: **Other in-app messages**
- [x] **App activity** → then tick: **Other actions**

Leave everything else unticked — Location, Contacts, Photos and videos, Files
and docs, Calendar, Health, Web browsing, Device IDs. The app requests only the
`INTERNET` permission, so none of them apply.

Click **Next**.

### Screen 4 — Details for each type

Play now asks the same four questions per data type. Use this table:

| Data type | Collected? | Shared? | Processed ephemerally? | Required or optional? | Purposes |
|---|---|---|---|---|---|
| **Name** | Collected | Not shared | No | **Required** | App functionality, Account management |
| **Email address** | Collected | Not shared | No | **Required** | App functionality, Account management |
| **Other financial info** | Collected | Not shared | No | **Optional** | App functionality |
| **Other in-app messages** | Collected | **Shared** | No | **Optional** | App functionality |
| **Other actions** | Collected | Not shared | No | **Optional** | App functionality |

Name and email are **Required** because the app cannot be used without an
account — the login gate in Step 3.3 makes that literally true.

The other three are **Optional** because a signed-in user chooses whether to
save a calculation or use the AI assistant. None of those are forced.

**The two answers that matter most:**

**Financial info = Yes.** Users save pay, pension, GPF, gratuity and allowance
figures to their account. That is financial information. Apps that handle salary
data and fail to declare it get rejected — this is a frequent cause.

**Messages → Shared = Yes.** When a user types into the AI assistant, that text
is sent to third-party providers (Groq, Google Gemini, NVIDIA, OpenRouter) to
generate a reply. In Play's vocabulary, "shared" means transferred to a third
party. It is true here, and your privacy policy already discloses it by name.

Marking the last three "Optional" is correct: a signed-in user chooses whether
to save a calculation, post a help request, or use the AI assistant.

Click **Next** → review the summary → **Save**.

---

# PART 5 — Submit

### Step 5.1

Go back to **Test and release** → **Production**.

You should see your saved draft release **1.1.0 (7)**.

### Step 5.2

Click **Edit** on that release, then **Review release** (bottom right).

### Step 5.3

Read the **Errors, warnings and messages** panel.

- **Errors (red)** must be cleared before you can submit. If one appears, it will
  name the missing section — go back and complete it.
- **Warnings (yellow)** are usually fine to proceed past.

### Step 5.4

Click **Start rollout to Production** → confirm in the dialog.

### Step 5.5

Status changes to **In review**. Typical wait: 1–7 days. You get an email either
way.

---

# If it gets rejected again

Do not resubmit blindly. Send Claude:

1. The **full text** of the rejection email
2. The **exact quote** Google gives as evidence — they always quote the specific
   text or link that failed
3. A screenshot of the **Policy status** page

The quoted evidence is what pins down the cause. The `gr.maharashtra.gov.in`
problem was only identifiable because the email quoted the specific link, and it
turned out to answer HEAD with 404 while answering GET with 200 — invisible
unless you test with the right HTTP method.

---

# Quick reference

| Thing | Value |
|---|---|
| AAB | `E:\Dad Project\PLAY_RELEASE\app-release.aab` |
| Description | `E:\Dad Project\PLAY_RELEASE\FULL_DESCRIPTION.txt` (3580 chars) |
| Short description | `Independent Marathi reference app: rules, GRs, pay and pension calculators` |
| Privacy policy | `https://rajaaryan779.github.io/privacy/` |
| Deletion URL | `https://rajaaryan779.github.io/privacy/delete/` |
| Package | `com.officerdiary` |
| Version | 1.1.0 (7) |
| Government app? | **No** |
| Financial features? | **No** |
| Financial info collected? | **Yes** |
| Messages shared? | **Yes** |
