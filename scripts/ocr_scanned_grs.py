#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
ocr_scanned_grs.py  —  Ai प्रशासन  |  OCR the scanned GRs with Gemini

For every GR still marked hasText=false (scanned image / garbled font), sends the
PDF to Gemini (multimodal) for high-quality Marathi OCR, uploads the resulting
{key}.txt to R2, and sets hasText=true.

Resumable: re-running skips GRs that already have text. Throttled with 429 backoff.
"""
import os, re, sys, time, json, base64, hashlib, urllib.request, warnings
warnings.filterwarnings("ignore")
sys.stdout.reconfigure(encoding="utf-8")
import boto3
from botocore.config import Config
import firebase_admin
from firebase_admin import credentials, firestore

from secrets_local import (R2_ACCOUNT_ID, R2_ACCESS_KEY_ID, R2_SECRET_ACCESS_KEY,
                           R2_BUCKET_NAME, FIREBASE_KEY)

SCRIPT_DIR=os.path.dirname(os.path.abspath(__file__))
PROJECT_DIR=os.path.dirname(SCRIPT_DIR)
SOURCE_DIR=os.path.join(PROJECT_DIR,"Administration")

KEY=None
for line in open(os.path.join(PROJECT_DIR,"local.properties"),encoding="utf-8"):
    if line.strip().startswith("GEMINI_API_KEY"): KEY=line.split("=",1)[1].strip()
ENDPOINT="https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"

MAX_INLINE = 15_000_000     # ~15 MB cap for inline PDF
MAX_CHARS  = 14000          # stored text cap
THROTTLE   = 6              # seconds between calls (stay under RPM)
OCR_PROMPT = ("This is a scanned Marathi/English government resolution (GR). "
              "Extract ALL readable text VERBATIM in Devanagari/English exactly as printed, "
              "preserving order. Output ONLY the extracted text, no commentary, no markdown.")

DEV=re.compile(r"[ऀ-ॿ]"); LAT=re.compile(r"[A-Za-z]")

def topic_id(f): return "t_"+hashlib.md5(f.encode("utf-8")).hexdigest()[:10]
def safe_doc_id(n):
    s=re.sub(r"[^\w.-]","_",n,flags=re.UNICODE); return s[:100].strip("_") or "gr"
def r2_key(tid,fn):
    return f"grs/{tid}/"+re.sub(r"[^\w.\- ]","_",fn,flags=re.UNICODE)
def usable(t):
    d=len(DEV.findall(t)); l=len(LAT.findall(t)); r=(d+l)/max(1,len(t))
    return (d>=150 or l>=400) and r>0.4

def gemini_ocr(pdf_bytes):
    body={"contents":[{"parts":[
        {"inlineData":{"mimeType":"application/pdf","data":base64.b64encode(pdf_bytes).decode()}},
        {"text":OCR_PROMPT}]}],
        "generationConfig":{"temperature":0.0,"maxOutputTokens":8000}}
    data=json.dumps(body).encode()
    for attempt in range(4):
        req=urllib.request.Request(f"{ENDPOINT}?key={KEY}",data=data,headers={"Content-Type":"application/json"})
        try:
            j=json.loads(urllib.request.urlopen(req,timeout=180).read())
            return j["candidates"][0]["content"]["parts"][0]["text"].strip()
        except urllib.error.HTTPError as e:
            if e.code==429:
                wait=60*(attempt+1)
                print(f"      429 rate-limited; backing off {wait}s ...", flush=True)
                time.sleep(wait); continue
            print(f"      HTTP {e.code}: {e.read().decode()[:120]}", flush=True)
            return None
        except Exception as e:
            print(f"      ERR {str(e)[:80]}", flush=True); return None
    return "__RATELIMIT__"

def main():
    s3=boto3.client("s3",endpoint_url=f"https://{R2_ACCOUNT_ID}.r2.cloudflarestorage.com",
        aws_access_key_id=R2_ACCESS_KEY_ID,aws_secret_access_key=R2_SECRET_ACCESS_KEY,
        config=Config(signature_version="s3v4"),region_name="auto")
    cred=credentials.Certificate(FIREBASE_KEY); firebase_admin.initialize_app(cred)
    db=firestore.client()

    folders=sorted(f for f in os.listdir(SOURCE_DIR) if os.path.isdir(os.path.join(SOURCE_DIR,f)))
    todo=[]
    for folder in folders:
        fp=os.path.join(SOURCE_DIR,folder); tid=topic_id(folder)
        for root,dirs,files in os.walk(fp):
            dirs.sort(); rel=os.path.relpath(root,fp)
            for f in sorted(files):
                if not f.lower().endswith(".pdf"): continue
                display=f if rel=="." else f"{rel}/{f}"
                doc=db.collection("topics").document(tid).collection("grs").document(safe_doc_id(display))
                snap=doc.get()
                if snap.exists and snap.to_dict().get("hasText"): continue   # resumable skip
                todo.append((os.path.join(root,f),folder,tid,display,doc))
    print(f"📋  {len(todo)} GRs need OCR\n",flush=True)

    done=skipped=failed=0
    for i,(local,folder,tid,display,doc) in enumerate(todo,1):
        sz=os.path.getsize(local)
        print(f"[{i}/{len(todo)}] {folder[:20]} | {display[:30]} ({sz//1024}KB)",flush=True)
        if sz>MAX_INLINE:
            print("      ⏭  too large for inline OCR — skipped",flush=True); skipped+=1; continue
        txt=gemini_ocr(open(local,"rb").read())
        if txt=="__RATELIMIT__":
            print("\n⛔  Persistent rate limit — stopping. Re-run later to resume.",flush=True); break
        if txt and usable(txt):
            key=r2_key(tid,display)
            s3.put_object(Bucket=R2_BUCKET_NAME,Key=key+".txt",
                          Body=txt[:MAX_CHARS].encode("utf-8"),ContentType="text/plain; charset=utf-8")
            doc.set({"hasText":True},merge=True)
            done+=1; print(f"      ✓  OCR {len(txt)} chars → uploaded",flush=True)
        else:
            failed+=1; print(f"      ✗  OCR unusable ({len(txt) if txt else 0} chars)",flush=True)
        time.sleep(THROTTLE)

    print(f"\n{'='*55}\nOCR done this run: {done}  | unusable: {failed} | too-large: {skipped}",flush=True)

if __name__=="__main__":
    main()
