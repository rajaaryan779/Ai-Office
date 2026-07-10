#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
wipe_cloud.py  —  Ai प्रशासन  |  DELETE everything in cloud storage

Removes:
  • ALL Firestore `topics` documents and their `grs` subcollections
  • ALL objects in the Cloudflare R2 bucket

Run before a clean re-upload. DESTRUCTIVE — cannot be undone.
"""
import sys
sys.stdout.reconfigure(encoding="utf-8")

import boto3
from botocore.config import Config
import firebase_admin
from firebase_admin import credentials, firestore

from secrets_local import (R2_ACCOUNT_ID, R2_ACCESS_KEY_ID, R2_SECRET_ACCESS_KEY,
                           R2_BUCKET_NAME, FIREBASE_KEY)


def wipe_firestore():
    print("🔥  Connecting to Firebase …")
    cred = credentials.Certificate(FIREBASE_KEY)
    firebase_admin.initialize_app(cred)
    db = firestore.client()

    topics = list(db.collection("topics").stream())
    print(f"   {len(topics)} topic docs to delete")
    total_grs = 0
    for t in topics:
        grs = list(db.collection("topics").document(t.id).collection("grs").stream())
        batch = db.batch()
        n = 0
        for g in grs:
            batch.delete(g.reference)
            n += 1
            if n % 400 == 0:
                batch.commit()
                batch = db.batch()
        if n % 400 != 0:
            batch.commit()
        total_grs += n
        db.collection("topics").document(t.id).delete()
        print(f"   ✗  topic {t.id}  (+{n} grs)")
    print(f"   Firestore wiped: {len(topics)} topics, {total_grs} grs\n")


def wipe_r2():
    print("☁   Connecting to Cloudflare R2 …")
    s3 = boto3.client(
        "s3",
        endpoint_url=f"https://{R2_ACCOUNT_ID}.r2.cloudflarestorage.com",
        aws_access_key_id=R2_ACCESS_KEY_ID,
        aws_secret_access_key=R2_SECRET_ACCESS_KEY,
        config=Config(signature_version="s3v4"),
        region_name="auto",
    )
    paginator = s3.get_paginator("list_objects_v2")
    batch, deleted = [], 0
    for page in paginator.paginate(Bucket=R2_BUCKET_NAME):
        for obj in page.get("Contents", []):
            batch.append({"Key": obj["Key"]})
            if len(batch) == 1000:
                s3.delete_objects(Bucket=R2_BUCKET_NAME, Delete={"Objects": batch})
                deleted += len(batch)
                batch = []
    if batch:
        s3.delete_objects(Bucket=R2_BUCKET_NAME, Delete={"Objects": batch})
        deleted += len(batch)
    print(f"   R2 wiped: {deleted} objects deleted\n")


if __name__ == "__main__":
    wipe_firestore()
    wipe_r2()
    print("✅  Cloud storage is now empty. Ready for fresh upload.")
