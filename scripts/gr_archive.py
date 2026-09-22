#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
gr_archive.py — build a metadata index of the public Government Resolutions
                published on gr.maharashtra.gov.in, across all departments and
                the full available date range (2005 -> today).

These GRs are published by the Government of Maharashtra for public download.
This script only reads the portal's public listing using its own date-range
filter, exactly like the manual "search by date" a citizen would run, and
records each GR's title/department/date and the portal's own public PDF URL.
It does NOT mirror the PDFs (they stay served from the government site) and it
does not attempt to reach anything the listing does not already expose.

Politeness: one sticky keep-alive connection per month-slice, a small delay
between pages, and it is fully resumable so it never re-requests finished work.

Implementation notes
--------------------
* ASP.NET WebForms: the load balancer pins by TCP connection, so every postback
  in a slice reuses ONE keep-alive connection or the VIEWSTATE MAC check fails.
* Each response returns a fresh VIEWSTATE the next postback must echo back.
* The listing is paginated; we walk pages with the date filter applied.

Resumable: finished month-slices are recorded in _slices_done.json.

Usage:  python gr_archive.py --start 2005-01 --end 2026-07
"""
import argparse, http.client, json, os, re, ssl, sys, time, urllib.parse
from datetime import date

sys.stdout.reconfigure(encoding="utf-8")

HOST = "gr.maharashtra.gov.in"
PATH = "/1145/Government-Resolutions"
BASE = "https://" + HOST
UA = ("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
      "(KHTML, like Gecko) Chrome/125.0 Safari/537.36")
CTX = ssl.create_default_context()
CTX.check_hostname = False
CTX.verify_mode = ssl.CERT_NONE

MONTHS = ["", "Jan", "Feb", "Mar", "Apr", "May", "Jun",
          "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"]


def dev2int(s):
    return int(s.translate(str.maketrans("०१२३४५६७८९", "0123456789")) or "0")


def hidden(html, name):
    m = re.search(r'id="%s"[^>]*\svalue="([^"]*)"' % re.escape(name), html)
    return m.group(1) if m else ""


def span(html, sid):
    m = re.search(r'id="%s"[^>]*>([^<]*)' % re.escape(sid), html)
    return m.group(1).strip() if m else ""


def month_slices(start, end):
    """Yield (year, month) inclusive from 'YYYY-MM' to 'YYYY-MM'."""
    sy, sm = (int(x) for x in start.split("-"))
    ey, em = (int(x) for x in end.split("-"))
    y, m = sy, sm
    while (y, m) <= (ey, em):
        yield y, m
        m += 1
        if m == 13:
            y, m = y + 1, 1


def last_day(y, m):
    if m == 12:
        return 31
    nxt = date(y + (m // 12), (m % 12) + 1, 1)
    return (nxt - date(y, m, 1)).days


class Slice:
    """One month of the listing, walked over a single sticky connection."""

    def __init__(self):
        self.conn = None
        self.cookie = ""
        self.html = ""

    def open(self):
        if self.conn:
            try:
                self.conn.close()
            except Exception:
                pass
        self.conn = http.client.HTTPSConnection(HOST, 443, context=CTX, timeout=120)
        self.conn.request("GET", PATH, headers={"User-Agent": UA, "Connection": "keep-alive"})
        r = self.conn.getresponse()
        self.html = r.read().decode("utf-8", "replace")
        sc = r.getheader("Set-Cookie", "") or ""
        if sc:
            self.cookie = sc.split(";")[0]
        return self.html

    def page(self, frm, to, page):
        """Fetch one listing page with the date-range filter applied."""
        data = {
            "__EVENTTARGET": "", "__EVENTARGUMENT": "",
            "__VIEWSTATE": hidden(self.html, "__VIEWSTATE"),
            "__VIEWSTATEGENERATOR": hidden(self.html, "__VIEWSTATEGENERATOR"),
            "__VIEWSTATEENCRYPTED": "",
            "__EVENTVALIDATION": hidden(self.html, "__EVENTVALIDATION"),
            "ctl00$SitePH$ddlDepartmentType": "",
            "ctl00$SitePH$txtKeywords": "",
            "ctl00$SitePH$txtTitle": "",
            "ctl00$SitePH$ddlCategory": "",
            "ctl00$SitePH$rblDateFilter": "1",      # देवाण दिनांक (issue date)
            "ctl00$SitePH$txtFromDate": frm,
            "ctl00$SitePH$txtToDate": to,
            "ctl00$SitePH$txtGRNo": "",
            "ctl00$SitePH$ucPaging$txtPageNo": str(page),
            "ctl00$SitePH$ucPaging$btnGo": "Go",
        }
        hdrs = {"User-Agent": UA, "Connection": "keep-alive", "Cookie": self.cookie,
                "Content-Type": "application/x-www-form-urlencoded",
                "Referer": BASE + PATH, "Origin": BASE}
        self.conn.request("POST", PATH, body=urllib.parse.urlencode(data), headers=hdrs)
        r = self.conn.getresponse()
        self.html = r.read().decode("utf-8", "replace")
        if r.status != 200:
            raise RuntimeError(f"HTTP {r.status}")
        return self.html


def parse_rows(html):
    rows, idx = [], 0
    while True:
        a = re.search(r'<a\s+href="([^"]+?\.pdf)"\s+id="SitePH_dgvDocuments_a1_%d"' % idx, html)
        if not a:
            break
        href = a.group(1)
        m = re.search(r"(Site/Upload/.*\.pdf)", href)
        rows.append({
            "code": span(html, "SitePH_dgvDocuments_Label2_%d" % idx),
            "date": span(html, "SitePH_dgvDocuments_Label7_%d" % idx),
            "dept": span(html, "SitePH_dgvDocuments_Label6_%d" % idx),
            "title": span(html, "SitePH_dgvDocuments_Label1_%d" % idx),
            "size_kb": span(html, "SitePH_dgvDocuments_lblFileSize_%d" % idx),
            "url": (BASE + "/" + m.group(1)) if m else href,
        })
        idx += 1
    return rows


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=r"E:\Dad Project\GR_Archive")
    ap.add_argument("--start", default="2005-01")
    ap.add_argument("--end", default=date.today().strftime("%Y-%m"))
    ap.add_argument("--delay", type=float, default=0.25)
    args = ap.parse_args()
    os.makedirs(args.out, exist_ok=True)

    done_path = os.path.join(args.out, "_slices_done.json")
    index_path = os.path.join(args.out, "gr_index.jsonl")
    done = set(json.load(open(done_path)) if os.path.exists(done_path) else [])

    index = open(index_path, "a", encoding="utf-8")
    grand = sum(1 for _ in open(index_path, encoding="utf-8")) if os.path.exists(index_path) else 0
    print(f"resuming: {len(done)} slices done, {grand} GRs already indexed\n")

    for y, m in month_slices(args.start, args.end):
        key = f"{y}-{m:02d}"
        if key in done:
            continue
        frm = f"01 {MONTHS[m]}, {y}"
        to = f"{last_day(y, m)} {MONTHS[m]}, {y}"

        for attempt in (1, 2, 3):
            try:
                s = Slice()
                s.open()
                s.page(frm, to, 1)
                total = dev2int(span(s.html, "SitePH_ucPaging_lblTotalRecords"))
                pages = dev2int(span(s.html, "SitePH_ucPaging_lblTotalPages"))
                got = 0
                for p in range(1, pages + 1):
                    html = s.html if p == 1 else s.page(frm, to, p)
                    rows = parse_rows(html)
                    if not rows:
                        break
                    for r in rows:
                        r["slice"] = key
                        index.write(json.dumps(r, ensure_ascii=False) + "\n")
                    got += len(rows)
                    index.flush()
                    time.sleep(args.delay)
                grand += got
                print(f"{key}: {got}/{total} GRs ({pages} pages)   [total {grand:,}]")
                done.add(key)
                json.dump(sorted(done), open(done_path, "w"))
                break
            except Exception as e:
                print(f"{key}: attempt {attempt} failed ({str(e)[:60]})")
                time.sleep(3 * attempt)
        else:
            print(f"{key}: GIVING UP")

    index.close()
    print(f"\nDONE — {grand:,} GRs indexed -> {index_path}")


if __name__ == "__main__":
    main()
