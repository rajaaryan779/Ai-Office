# डिजिटल पुस्तके — पूर्ण कुलूप

The 7 rule books are no longer inside the APK. They live in Firebase Storage at
`books/<file>.html`, and `storage.rules` lets only a signed-in, email-verified account
with the custom claim `books: true` read them. Only `scripts/books_lock.py` (Admin SDK,
your service-account key) can set that claim, so nobody can unlock it from the app.

## One-time setup (laptop, from the repo root)

Run these **before** you ship the new APK, otherwise the books screen shows "पुस्तक उघडता आले नाही".

```powershell
# 1. Upload the 7 books to Storage (reads app/src/main/assets, or git history if already removed)
python scripts\books_lock.py upload

# 2. Give your own account access (type the email here; it is not stored in the repo)
python scripts\books_lock.py grant you@example.com
python scripts\books_lock.py status you@example.com

# 3. Deploy ONLY the Storage rules
E:\npm-global\firebase.cmd deploy --only storage --project officer-diary-2ee32
```

`grant` refuses an unverified email. Sign in to the app with Google so the Gmail counts as verified.

To take access away: `python scripts\books_lock.py revoke you@example.com`.

## What is still exposed

- Older APKs that are already installed still contain the books. Only the new build is locked.
- The book HTML files are in this **public** GitHub repo (repo root and git history).
  Making the repository private is the only way to close that.
