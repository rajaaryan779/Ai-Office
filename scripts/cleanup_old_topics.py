#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
cleanup_old_topics.py — deletes Firestore topics that no longer exist in OFFICER DIARY.
Run after upload_grs.py whenever you remove or rename topic folders.
"""

import os, re, hashlib, sys
sys.stdout.reconfigure(encoding="utf-8")

import firebase_admin
from firebase_admin import credentials, firestore

from secrets_local import FIREBASE_KEY

SCRIPT_DIR  = os.path.dirname(os.path.abspath(__file__))
PROJECT_DIR = os.path.dirname(SCRIPT_DIR)
SOURCE_DIR  = os.path.join(PROJECT_DIR, "OFFICER DIARY")


def topic_id(folder_name: str) -> str:
    return "t_" + hashlib.md5(folder_name.encode("utf-8")).hexdigest()[:10]


def delete_collection(col_ref, batch_size=100):
    """Recursively delete all documents in a collection."""
    docs = list(col_ref.limit(batch_size).stream())
    while docs:
        for doc in docs:
            doc.reference.delete()
        docs = list(col_ref.limit(batch_size).stream())


def main():
    print("🔥  Connecting to Firebase …")
    cred = credentials.Certificate(FIREBASE_KEY)
    firebase_admin.initialize_app(cred)
    db = firestore.client()

    # Build set of valid topic IDs from current OFFICER DIARY folders
    current_folders = [
        f for f in os.listdir(SOURCE_DIR)
        if os.path.isdir(os.path.join(SOURCE_DIR, f))
    ]
    valid_ids = {topic_id(f) for f in current_folders}
    print(f"📋  {len(current_folders)} valid topics from OFFICER DIARY\n")

    # Fetch all topics from Firestore
    all_topics = list(db.collection("topics").stream())
    stale = [t for t in all_topics if t.id not in valid_ids]

    if not stale:
        print("✅  No stale topics found — Firestore is clean.")
        return

    print(f"🗑   Found {len(stale)} stale topic(s) to delete:\n")
    for doc in stale:
        data = doc.to_dict()
        label = data.get("labelMr") or data.get("folder") or doc.id
        print(f"   ✗  {label}  [{doc.id}]")
        # Delete GR subcollection first
        delete_collection(doc.reference.collection("grs"))
        # Delete topic document
        doc.reference.delete()

    print(f"\n✅  Deleted {len(stale)} stale topic(s) from Firestore.")
    print("    Rebuild the app in Android Studio to apply changes.")


if __name__ == "__main__":
    main()
