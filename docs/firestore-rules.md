# Firestore Production Security Rules — Officer Diary

Test mode rules expire ~30 days after Firestore creation and allow ANY logged-in user to read/write ANY document. Before sharing the app with real users, apply these production rules.

## Apply

1. Open https://console.firebase.google.com/u/0/project/officer-diary-2ee32/firestore/rules
2. Replace everything in the editor with the block below
3. Click **Publish**

## Rules

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // ─────────────────────────────────────────────
    // help_requests
    //   - Anyone signed in can READ open + accepted requests.
    //   - Only an authenticated user can CREATE, and only with their own uid.
    //   - The requester can edit their own request fully.
    //   - A helper can accept an OPEN request by setting helper_uid/helper_name/response.
    //   - Once accepted, only the requester or the assigned helper can update.
    //   - Only the requester can DELETE.
    // ─────────────────────────────────────────────
    match /help_requests/{requestId} {

      allow read: if request.auth != null;

      allow create: if request.auth != null
                    && request.resource.data.requester_uid == request.auth.uid
                    && request.resource.data.status == "OPEN"
                    && request.resource.data.helper_uid == ""
                    && (request.resource.data.topic is string)
                    && request.resource.data.topic.size() > 0
                    && request.resource.data.topic.size() <= 200
                    && (request.resource.data.description is string)
                    && request.resource.data.description.size() <= 4000;

      allow update: if request.auth != null && (
        // Owner can update anything on their own request.
        resource.data.requester_uid == request.auth.uid

        // Or: a helper accepting an OPEN request (status -> IN_PROGRESS).
        || (resource.data.status == "OPEN"
            && request.resource.data.helper_uid == request.auth.uid
            && request.resource.data.status == "IN_PROGRESS"
            // Owner-controlled fields must not change in this path.
            && request.resource.data.requester_uid == resource.data.requester_uid
            && request.resource.data.requester_name == resource.data.requester_name
            && request.resource.data.requester_dept_id == resource.data.requester_dept_id
            && request.resource.data.topic == resource.data.topic
            && request.resource.data.description == resource.data.description
            && request.resource.data.contact_method == resource.data.contact_method
            && request.resource.data.contact_value == resource.data.contact_value
            && request.resource.data.created_at == resource.data.created_at)

        // Or: an already-assigned helper updating their response/status.
        || (resource.data.helper_uid == request.auth.uid
            && request.resource.data.requester_uid == resource.data.requester_uid
            && request.resource.data.topic == resource.data.topic
            && request.resource.data.description == resource.data.description)
      );

      allow delete: if request.auth != null
                    && resource.data.requester_uid == request.auth.uid;
    }

    // ─────────────────────────────────────────────
    // users/{uid}/forms/{formId}
    //   - Each user can read/write their own saved forms only.
    //   - formType, title, data, createdAt, updatedAt are client-set.
    // ─────────────────────────────────────────────
    match /users/{uid}/forms/{formId} {
      allow read, write, delete: if request.auth.uid == uid;
    }

    // ─────────────────────────────────────────────
    // Future collections — deny by default.
    // Add explicit match blocks as new collections are introduced.
    // ─────────────────────────────────────────────
    match /{document=**} {
      allow read, write: if false;
    }
  }
}
```

## What this protects against

| Attack | Behaviour with these rules |
|---|---|
| Anonymous user reads/writes | ❌ Denied (`request.auth == null`) |
| User spoofs `requester_uid` to be someone else | ❌ Denied (must match `request.auth.uid` on create) |
| User edits another user's request | ❌ Denied unless they accept it as a helper |
| Helper accepts an already-accepted request | ❌ Denied (`status == "OPEN"` precondition) |
| Helper changes the original question text | ❌ Denied (field immutability check) |
| Spam huge descriptions | ❌ Denied (`size() <= 4000`) |
| Delete other users' requests | ❌ Denied |
| Write to any other collection | ❌ Denied by the wildcard fallback |

## Composite index reminder

The app's queries are deliberately written without `orderBy` so no composite indexes are needed. If you later add `orderBy("created_at", DESC)` to a `whereEqualTo()` query, Firestore will auto-suggest a composite index creation link in the error message — click it and confirm.

## What's NOT covered yet (future work)

- **Rate limiting.** Firestore rules can't natively cap "max 5 requests/hour per user". Add a `requests_per_hour` counter doc with App Check, or use Cloud Functions for stricter abuse control.
- **App Check.** To prevent random clients (curl, Postman) from hitting your Firestore with the api_key from `google-services.json`, enable Firebase App Check with Play Integrity.
- **Profile field validation.** When a "profiles" collection is added, mirror this pattern with strict field whitelisting.

Last updated: 2026-06-07
