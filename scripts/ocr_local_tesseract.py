#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
ocr_local_tesseract.py  —  Ai प्रशासन  |  FREE local OCR of scanned GRs

For every GR still hasText=false, renders its pages with pypdfium2 and OCRs them
with Tesseract (mar+eng), uploads the {key}.txt to R2, and sets hasText=true.

No API, no rate limits, no cost. Resumable: re-running skips done GRs.
Requires: Tesseract installed + scripts/tessdata/{mar,eng}.traineddata.
"""
import os, re, sys, hashlib, warnings
warnings.filterwarnings("ignore")
sys.stdout.reconfigure(encoding="utf-8")
import boto3
from botocore.config import Config
import firebase_admin
from firebase_admin import credentials, firestore
import pypdfium2 as pdfium
import pytesseract

from secrets_local import (R2_ACCOUNT_ID, R2_ACCESS_KEY_ID, R2_SECRET_ACCESS_KEY,
                           R2_BUCKET_NAME, FIREBASE_KEY)

SCRIPT_DIR=os.path.dirname(os.path.abspath(__file__))
PROJECT_DIR=os.path.dirname(SCRIPT_DIR)
SOURCE_DIR=os.path.join(PROJECT_DIR,"Administration")

os.environ["TESSDATA_PREFIX"]=os.path.join(SCRIPT_DIR,"tessdata")
pytesseract.pytesseract.tesseract_cmd=r"C:\Program Files\Tesseract-OCR\tesseract.exe"

MAX_PAGES=30          # cap pages (answers are early; bounds huge rule-books)
RENDER_SCALE=3        # ~216 dpi — good for small Marathi print
MAX_CHARS=14000
DEV=re.compile(r"[ऀ-ॿ]"); LAT=re.compile(r"[A-Za-z]")

def topic_id(f): return "t_"+hashlib.md5(f.encode("utf-8")).hexdigest()[:10]
def safe_doc_id(n):
    s=re.sub(r"[^\w.-]","_",n,flags=re.UNICODE); return s[:100].strip("_") or "gr"
def r2_key(tid,fn):
    return f"grs/{tid}/"+re.sub(r"[^\w.\- ]","_",fn,flags=re.UNICODE)
def clean(t):
    t=re.sub(r"[ \t]+"," ",t); t=re.sub(r"\n{3,}","\n\n",t); return t.strip()
def usable(t):
    d=len(DEV.findall(t)); l=len(LAT.findall(t)); r=(d+l)/max(1,len(t))
    return (d>=120 or l>=350) and r>0.35

def ocr(path):
    try:
        pdf=pdfium.PdfDocument(path)
    except Exception as e:
        print(f"      open err {str(e)[:50]}",flush=True); return ""
    parts=[]
    n=min(MAX_PAGES,len(pdf))
    for i in range(n):
        try:
            pil=pdf[i].render(scale=RENDER_SCALE).to_pil()
            parts.append(pytesseract.image_to_string(pil, lang="mar+eng"))
        except Exception as e:
            print(f"      page {i} err {str(e)[:40]}",flush=True)
    return clean("\n".join(parts))[:MAX_CHARS]

def main():
    s3=boto3.client("s3",endpoint_url=f"https://{R2_ACCOUNT_ID}.r2.cloudflarestorage.com",
        aws_access_key_id=R2_ACCESS_KEY_ID,aws_secret_access_key=R2_SECRET_ACCESS_KEY,
        config=Config(signature_version="s3v4"),region_name="auto")
    cred=credentials.Certificate(FIREBASE_KEY); firebase_admin.initialize_app(cred)
    db=firestore.client()

    # load done set (hasText=true) in one pass
    done=set()
    for t in db.collection("topics").stream():
        for g in db.collection("topics").document(t.id).collection("grs").stream():
            if g.to_dict().get("hasText"): done.add((t.id, g.id))
    print(f"already have text: {len(done)} GRs",flush=True)

    folders=sorted(f for f in os.listdir(SOURCE_DIR) if os.path.isdir(os.path.join(SOURCE_DIR,f)))
    todo=[]
    for folder in folders:
        fp=os.path.join(SOURCE_DIR,folder); tid=topic_id(folder)
        for root,dirs,files in os.walk(fp):
            dirs.sort(); rel=os.path.relpath(root,fp)
            for f in sorted(files):
                if not f.lower().endswith(".pdf"): continue
                display=f if rel=="." else f"{rel}/{f}"
                if (tid, safe_doc_id(display)) in done: continue
                todo.append((os.path.join(root,f),folder,tid,display))
    print(f"📋  {len(todo)} GRs to OCR locally\n",flush=True)

    ok=bad=0
    for i,(local,folder,tid,display) in enumerate(todo,1):
        print(f"[{i}/{len(todo)}] {folder[:20]} | {display[:30]}",flush=True)
        txt=ocr(local)
        if txt and usable(txt):
            key=r2_key(tid,display)
            s3.put_object(Bucket=R2_BUCKET_NAME,Key=key+".txt",
                          Body=txt.encode("utf-8"),ContentType="text/plain; charset=utf-8")
            db.collection("topics").document(tid).collection("grs").document(safe_doc_id(display))\
              .set({"hasText":True},merge=True)
            ok+=1; print(f"      ✓  {len(txt)} chars → uploaded",flush=True)
        else:
            bad+=1; print(f"      ✗  unusable ({len(txt) if txt else 0} chars)",flush=True)

    print(f"\n{'='*55}\nLocal OCR done: {ok} uploaded | {bad} unusable",flush=True)

if __name__=="__main__":
    main()
