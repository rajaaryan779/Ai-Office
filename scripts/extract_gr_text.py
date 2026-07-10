#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
extract_gr_text.py  —  Ai प्रशासन  |  Extract GR PDF text for AI answers

Walks the Administration folder (same layout as upload_grs.py), extracts the
text layer from each GR PDF, and:
  • DRY RUN (default): just reports coverage + writes .txt previews locally
  • --upload        : uploads {key}.txt to R2 and sets hasText on the GR doc

Older scanned GRs with broken/garbled font encoding are detected and skipped
(marked hasText=false) so the AI falls back to "open the GR" for those.
"""
import os, re, sys, hashlib, argparse, warnings
warnings.filterwarnings("ignore")
sys.stdout.reconfigure(encoding="utf-8")
import pdfplumber

UPLOAD = "--upload" in sys.argv

from secrets_local import (R2_ACCOUNT_ID, R2_ACCESS_KEY_ID, R2_SECRET_ACCESS_KEY,
                           R2_BUCKET_NAME, FIREBASE_KEY)

SCRIPT_DIR  = os.path.dirname(os.path.abspath(__file__))
PROJECT_DIR = os.path.dirname(SCRIPT_DIR)
SOURCE_DIR  = os.path.join(PROJECT_DIR, "Administration")

MAX_PAGES = 25          # GR answers live in the first pages; cap for speed
MAX_CHARS = 12000       # cap stored text per GR (token budget)


def topic_id(folder_name):
    return "t_" + hashlib.md5(folder_name.encode("utf-8")).hexdigest()[:10]

def safe_doc_id(name):
    s = re.sub(r"[^\w.-]", "_", name, flags=re.UNICODE)
    return s[:100].strip("_") or "gr"

def r2_key(tid, filename):
    safe = re.sub(r"[^\w.\- ]", "_", filename, flags=re.UNICODE)
    return f"grs/{tid}/{safe}"

DEV = re.compile(r"[ऀ-ॿ]")        # Devanagari
LAT = re.compile(r"[A-Za-z]")

def clean(t):
    t = re.sub(r"[ \t]+", " ", t)
    t = re.sub(r"\n{3,}", "\n\n", t)
    return t.strip()

def usable(text):
    """Heuristic: enough real Marathi or English letters (not garbage symbols)."""
    dev = len(DEV.findall(text))
    lat = len(LAT.findall(text))
    total = max(1, len(text))
    letter_ratio = (dev + lat) / total
    # Need substantive letters AND a decent ratio (garbage is mostly punctuation)
    return (dev >= 200 or lat >= 500) and letter_ratio > 0.45

def extract(path):
    out = []
    try:
        with pdfplumber.open(path) as pdf:
            for pg in pdf.pages[:MAX_PAGES]:
                out.append(pg.extract_text() or "")
    except Exception as e:
        return ""
    return clean("\n".join(out))[:MAX_CHARS]


def main():
    s3 = db = None
    if UPLOAD:
        import boto3
        from botocore.config import Config
        import firebase_admin
        from firebase_admin import credentials, firestore
        s3 = boto3.client("s3",
            endpoint_url=f"https://{R2_ACCOUNT_ID}.r2.cloudflarestorage.com",
            aws_access_key_id=R2_ACCESS_KEY_ID, aws_secret_access_key=R2_SECRET_ACCESS_KEY,
            config=Config(signature_version="s3v4"), region_name="auto")
        cred = credentials.Certificate(FIREBASE_KEY)
        firebase_admin.initialize_app(cred)
        db = firestore.client()

    folders = sorted(f for f in os.listdir(SOURCE_DIR)
                     if os.path.isdir(os.path.join(SOURCE_DIR, f)))
    total = good = bad = 0
    for folder in folders:
        fpath = os.path.join(SOURCE_DIR, folder)
        tid = topic_id(folder)
        for root, dirs, files in os.walk(fpath):
            dirs.sort()
            rel = os.path.relpath(root, fpath)
            for f in sorted(files):
                if not f.lower().endswith(".pdf"):
                    continue
                local = os.path.join(root, f)
                display = f if rel == "." else f"{rel}/{f}"
                total += 1
                text = extract(local)
                ok = usable(text)
                if ok: good += 1
                else: bad += 1
                tag = "✓" if ok else "✗ (scanned/garbled)"
                print(f"{tag}  {folder[:22]:22} | {display[:34]:34} {len(text):>6} chars")
                if UPLOAD:
                    key = r2_key(tid, display)
                    doc = db.collection("topics").document(tid).collection("grs").document(safe_doc_id(display))
                    if ok:
                        s3.put_object(Bucket=R2_BUCKET_NAME, Key=key + ".txt",
                                      Body=text.encode("utf-8"), ContentType="text/plain; charset=utf-8")
                        doc.set({"hasText": True}, merge=True)
                    else:
                        doc.set({"hasText": False}, merge=True)

    print(f"\n{'='*55}")
    print(f"Total GRs: {total}")
    print(f"  usable text : {good}  ({100*good//max(1,total)}%)")
    print(f"  scanned/bad : {bad}")
    print("MODE:", "UPLOADED to R2 + Firestore" if UPLOAD else "DRY RUN (nothing uploaded)")


if __name__ == "__main__":
    main()
