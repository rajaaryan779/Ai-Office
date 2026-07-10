#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
upload_grs.py  —  Ai प्रशासन  |  GR upload to Cloudflare R2 + Firestore

Reads GR PDFs directly from the OFFICER DIARY source folder.
- Uploads each PDF to Cloudflare R2
- Writes topic + GR metadata to Firestore
- Regenerates app/src/main/assets/topics.json automatically

Run once whenever you add new GRs.
"""

import os, re, json, hashlib, sys
from datetime import datetime

sys.stdout.reconfigure(encoding="utf-8")

import boto3
from botocore.config import Config
import firebase_admin
from firebase_admin import credentials, firestore

# ── CONFIG ───────────────────────────────────────────────────────────────────
# Secrets live in scripts/secrets_local.py (git-ignored). See secrets_local.example.py
from secrets_local import (R2_ACCOUNT_ID, R2_ACCESS_KEY_ID, R2_SECRET_ACCESS_KEY,
                           R2_BUCKET_NAME, FIREBASE_KEY)
R2_PUBLIC_BASE_URL   = "https://pub-7a3142185e7c43ef9cc2451677e90568.r2.dev"
# ─────────────────────────────────────────────────────────────────────────────

SCRIPT_DIR   = os.path.dirname(os.path.abspath(__file__))
PROJECT_DIR  = os.path.dirname(SCRIPT_DIR)
SOURCE_DIR   = os.path.join(PROJECT_DIR, "Administration")   # GR source folder
TOPICS_JSON  = os.path.join(PROJECT_DIR, "app", "src", "main", "assets", "topics.json")


def topic_id(folder_name: str) -> str:
    """Stable ASCII topic ID derived from the Marathi folder name."""
    return "t_" + hashlib.md5(folder_name.encode("utf-8")).hexdigest()[:10]


def safe_doc_id(name: str) -> str:
    """Firestore-safe document ID (max 100 chars, ASCII)."""
    s = re.sub(r"[^\w.-]", "_", name, flags=re.UNICODE)
    return s[:100].strip("_") or "gr"


def r2_key(tid: str, filename: str) -> str:
    """R2 object key — ASCII topic id keeps URL clean."""
    safe_file = re.sub(r"[^\w.\- ]", "_", filename, flags=re.UNICODE)
    return f"grs/{tid}/{safe_file}"


def object_exists(s3, key: str) -> bool:
    try:
        s3.head_object(Bucket=R2_BUCKET_NAME, Key=key)
        return True
    except Exception:
        return False


def main():
    if not os.path.isdir(SOURCE_DIR):
        print(f"❌  Source folder not found: {SOURCE_DIR}")
        return

    print("☁   Connecting to Cloudflare R2 …")
    s3 = boto3.client(
        "s3",
        endpoint_url=f"https://{R2_ACCOUNT_ID}.r2.cloudflarestorage.com",
        aws_access_key_id=R2_ACCESS_KEY_ID,
        aws_secret_access_key=R2_SECRET_ACCESS_KEY,
        config=Config(signature_version="s3v4"),
        region_name="auto",
    )

    print("🔥  Connecting to Firebase …")
    cred = credentials.Certificate(FIREBASE_KEY)
    firebase_admin.initialize_app(cred)
    db = firestore.client()

    folders = sorted(
        [f for f in os.listdir(SOURCE_DIR)
         if os.path.isdir(os.path.join(SOURCE_DIR, f))]
    )
    print(f"📋  {len(folders)} topic folders found in Administration\n")

    total = uploaded = skipped = errors = 0
    topics_for_json = []

    for folder_name in folders:
        folder_path = os.path.join(SOURCE_DIR, folder_name)
        tid = topic_id(folder_name)

        # Collect all PDFs recursively (handles subfolders like वेतन आयोग sub-chapters)
        pdf_pairs = []  # list of (local_path, display_name)
        for root, dirs, files in os.walk(folder_path):
            dirs.sort()
            rel = os.path.relpath(root, folder_path)
            for f in sorted(files):
                if f.lower().endswith(".pdf"):
                    local = os.path.join(root, f)
                    # For files in subfolders, prefix the subfolder name so names stay unique
                    display = f if rel == "." else f"{rel}/{f}"
                    pdf_pairs.append((local, display))

        print(f"📁  {folder_name}  ({len(pdf_pairs)} GRs)  [id: {tid}]")

        # Write / update Firestore topic document
        db.collection("topics").document(tid).set({
            "labelMr": folder_name,
            "labelEn": folder_name,
            "folder":  folder_name,
            "grCount": len(pdf_pairs),
        }, merge=True)

        gr_list_for_json = []

        for local_path, display_name in pdf_pairs:
            filename = os.path.basename(local_path)
            total += 1
            size_kb    = max(1, os.path.getsize(local_path) // 1024)
            # Use display_name as key so subfolder PDFs get a unique R2 path
            key        = r2_key(tid, display_name)
            pub_url    = f"{R2_PUBLIC_BASE_URL.rstrip('/')}/{key}"
            gr_name    = re.sub(r"\.(pdf|PDF)$", "", display_name).strip()

            # Upload to R2 (skip if already there)
            if object_exists(s3, key):
                print(f"   ✓  {display_name}")
            else:
                try:
                    print(f"   ↑  {display_name}  ({size_kb} KB) …", end="", flush=True)
                    s3.upload_file(
                        local_path, R2_BUCKET_NAME, key,
                        ExtraArgs={"ContentType": "application/pdf"},
                    )
                    print("  done")
                    uploaded += 1
                except Exception as e:
                    print(f"\n   ✗  {e}")
                    errors += 1
                    continue

            # Write / update Firestore GR document
            doc_id   = safe_doc_id(display_name)
            keywords = f"{folder_name} {gr_name}".lower()
            db.collection("topics").document(tid).collection("grs").document(doc_id).set({
                "name":        gr_name,
                "filename":    filename,
                "storagePath": key,
                "downloadUrl": pub_url,
                "sizeKb":      size_kb,
                "keywords":    keywords,
            }, merge=True)

            gr_list_for_json.append({
                "file":    f"{folder_name}/{filename}",
                "name":    gr_name,
                "size_kb": size_kb,
            })

        topics_for_json.append({
            "id":        tid,
            "folder":    folder_name,
            "label_mr":  folder_name,
            "label_en":  folder_name,
            "pdf_count": len(pdf_pairs),
            "pdfs":      gr_list_for_json,
        })
        print()

    # Regenerate topics.json for the app
    print("📝  Writing topics.json …")
    payload = {
        "generated_at": datetime.now().strftime("%Y-%m-%d %H:%M"),
        "topic_count":  len(topics_for_json),
        "pdf_count":    sum(t["pdf_count"] for t in topics_for_json),
        "topics":       topics_for_json,
    }
    with open(TOPICS_JSON, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False, indent=2)

    print(f"\n{'='*55}")
    print(f"✅  Done!")
    print(f"    Topics : {len(topics_for_json)}")
    print(f"    PDFs   : {payload['pdf_count']}  (uploaded: {uploaded}, skipped already-there, errors: {errors})")
    print(f"    topics.json updated at: {TOPICS_JSON}")
    print(f"\nNext step: rebuild the app in Android Studio — APK will now be ~5 MB.")


if __name__ == "__main__":
    main()
