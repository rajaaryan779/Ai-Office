"""
डिजिटल पुस्तके — पूर्ण कुलूप (Firebase Storage + custom claim).

पुस्तके APK मध्ये नसतात. ती Firebase Storage मध्ये books/<file>.html येथे असतात,
आणि storage.rules फक्त `books == true` हा custom claim असलेल्या, ईमेल पडताळलेल्या
खात्यालाच वाचू देतात. हा claim फक्त हे स्क्रिप्ट (Admin SDK) देऊ शकते.

वापर (laptop वर, repo च्या मुळातून):

  # 1. पुस्तके Storage मध्ये चढवा
  python scripts/books_lock.py upload

  # 2. एका खात्याला प्रवेश द्या (ईमेल repo मध्ये नाही, फक्त इथे टाइप करा)
  python scripts/books_lock.py grant you@example.com

  # प्रवेश काढून घ्या / कोणाकडे आहे ते पहा
  python scripts/books_lock.py revoke you@example.com
  python scripts/books_lock.py status you@example.com

FIREBASE_KEY scripts/secrets_local.py मधून येतो (git-ignored).
Bucket app/google-services.json मधून घेतला जातो, किंवा --bucket देऊन.
पुस्तके आधी app/src/main/assets मधून, नसल्यास git च्या ai-office-v1.1.0 शाखेतून घेतली जातात.
"""
import argparse
import json
import os
import subprocess
import sys

import firebase_admin
from firebase_admin import auth, credentials, storage

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)
from secrets_local import FIREBASE_KEY  # noqa: E402

BOOKS = [
    "nagari_seva_niyam_1981.html",
    "mcs_sarvasadharan_sharti_1981.html",
    "aakasmik_kharch_niyam_1965.html",
    "gpf_niyam_margdarshak.html",
    "kosagar_niyam.html",
    "enquiry_manual.html",
    "mahanagari_seva_vetan_niyam_1981.html",
]
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")
GIT_REF = "ai-office-v1.1.0"
# पुस्तके APK मधून काढण्यापूर्वीचा commit — शाखा पुढे सरकली तरी इथे पुस्तके सापडतात.
GIT_COMMIT = "c75cca7ee9cad975842adf6bc434a5bdca520f3b"
CLAIM = "books"


def bucket_name(arg):
    if arg:
        return arg
    gs = os.path.join(ROOT, "app", "google-services.json")
    with open(gs, encoding="utf-8") as f:
        return json.load(f)["project_info"]["storage_bucket"]


def init(bucket):
    firebase_admin.initialize_app(credentials.Certificate(FIREBASE_KEY),
                                  {"storageBucket": bucket})


def read_book(name, src):
    p = os.path.join(src, name)
    if os.path.exists(p):
        with open(p, "rb") as f:
            return f.read(), p
    for ref in (GIT_COMMIT, GIT_REF, "origin/" + GIT_REF):
        try:
            data = subprocess.check_output(
                ["git", "-C", ROOT, "show", f"{ref}:app/src/main/assets/{name}"],
                stderr=subprocess.DEVNULL)
            return data, f"git {ref}"
        except subprocess.CalledProcessError:
            continue
    raise SystemExit(f"सापडले नाही: {name} ({src} मध्ये नाही, git {GIT_REF} मध्येही नाही)")


def cmd_upload(a):
    b = storage.bucket()
    for name in BOOKS:
        data, where = read_book(name, a.src)
        blob = b.blob(f"books/{name}")
        blob.cache_control = "private, no-store"
        blob.upload_from_string(data, content_type="text/html; charset=utf-8")
        print(f"  चढवले: books/{name}  ({len(data)//1024} KB, {where})")
    print("पूर्ण. आता storage.rules तैनात करा: firebase deploy --only storage")


def user_for(email):
    u = auth.get_user_by_email(email.strip())
    return u


def cmd_grant(a):
    u = user_for(a.email)
    if not u.email_verified:
        raise SystemExit("हा ईमेल पडताळलेला नाही. आधी Google ने लॉगिन करा किंवा ईमेल पडताळा.")
    claims = dict(u.custom_claims or {})
    claims[CLAIM] = True
    auth.set_custom_user_claims(u.uid, claims)
    print(f"प्रवेश दिला: {u.email} (uid {u.uid}). अ‍ॅपमध्ये पुस्तके उघडल्यावर लागू होतो.")


def cmd_revoke(a):
    u = user_for(a.email)
    claims = dict(u.custom_claims or {})
    claims.pop(CLAIM, None)
    auth.set_custom_user_claims(u.uid, claims or None)
    auth.revoke_refresh_tokens(u.uid)
    print(f"प्रवेश काढला: {u.email}")


def cmd_status(a):
    u = user_for(a.email)
    has = bool((u.custom_claims or {}).get(CLAIM))
    print(f"{u.email}: verified={u.email_verified} books={has}")


def main():
    p = argparse.ArgumentParser(description="डिजिटल पुस्तके — Storage upload व प्रवेश")
    p.add_argument("--bucket", help="Storage bucket (default: google-services.json मधून)")
    sub = p.add_subparsers(dest="cmd", required=True)
    up = sub.add_parser("upload")
    up.add_argument("--src", default=ASSETS)
    for c in ("grant", "revoke", "status"):
        sub.add_parser(c).add_argument("email")
    a = p.parse_args()
    init(bucket_name(a.bucket))
    {"upload": cmd_upload, "grant": cmd_grant,
     "revoke": cmd_revoke, "status": cmd_status}[a.cmd](a)


if __name__ == "__main__":
    main()
