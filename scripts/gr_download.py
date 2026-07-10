"""
Download every Government Resolution reachable WITHOUT the CAPTCHA from
gr.maharashtra.gov.in (the default paginated listing — currently ~535 GRs
across ~54 pages; this is the recent window the portal exposes without a
filtered search, which is captcha-gated).

Method (reverse-engineered):
  * The listing is ASP.NET WebForms with MAC-validated VIEWSTATE.
  * The load balancer pins by TCP connection, so ALL listing postbacks must
    reuse ONE keep-alive HTTPS connection or the VIEWSTATE MAC fails.
  * Pagination is a plain `btnGo` postback (page number) — no captcha.
  * PDFs live under /Site/Upload/... as static files (fetched separately).

Resumable: existing non-empty files are skipped. Re-run any time to pick up
newly published GRs.

Usage:  python gr_download.py [--out DIR] [--max-pages N]
"""
import re, ssl, sys, os, csv, time, argparse, http.client, urllib.parse, urllib.request
sys.stdout.reconfigure(encoding="utf-8")

HOST = "gr.maharashtra.gov.in"
PATH = "/1145/Government-Resolutions"
BASE = "https://" + HOST
UA   = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0 Safari/537.36"
CTX  = ssl.create_default_context(); CTX.check_hostname=False; CTX.verify_mode=ssl.CERT_NONE

def dev2int(s):
    return int(s.translate(str.maketrans("०१२३४५६७८९","0123456789")) or "0")

def hidden(html, name):
    m = re.search(r'id="%s"[^>]*\svalue="([^"]*)"' % re.escape(name), html)
    return m.group(1) if m else ""

def span(html, sid):
    m = re.search(r'id="%s"[^>]*>([^<]*)' % re.escape(sid), html)
    return m.group(1).strip() if m else ""

def sanitize(s, limit=90):
    s = re.sub(r'[\\/:*?"<>|\r\n\t]+', " ", s).strip()
    s = re.sub(r'\s+', " ", s)
    return s[:limit].strip() or "GR"

class Listing:
    """Keeps ONE sticky connection alive across all page postbacks."""
    def __init__(self):
        self.conn = None; self.cookie = ""; self.html = ""
    def _connect(self):
        if self.conn:
            try: self.conn.close()
            except Exception: pass
        self.conn = http.client.HTTPSConnection(HOST, 443, context=CTX, timeout=90)
    def open(self):
        self._connect()
        self.conn.request("GET", PATH, headers={"User-Agent": UA, "Connection": "keep-alive"})
        r = self.conn.getresponse(); self.html = r.read().decode("utf-8","replace")
        sc = r.getheader("Set-Cookie","")
        self.cookie = sc.split(";")[0] if sc else self.cookie
        return self.html
    def goto(self, page):
        data = {
            "__EVENTTARGET":"","__EVENTARGUMENT":"",
            "__VIEWSTATE":hidden(self.html,"__VIEWSTATE"),
            "__VIEWSTATEGENERATOR":hidden(self.html,"__VIEWSTATEGENERATOR"),
            "__VIEWSTATEENCRYPTED":"",
            "__EVENTVALIDATION":hidden(self.html,"__EVENTVALIDATION"),
            "ctl00$SitePH$ddlDepartmentType":"","ctl00$SitePH$txtKeywords":"",
            "ctl00$SitePH$txtTitle":"","ctl00$SitePH$ddlCategory":"",
            "ctl00$SitePH$rblDateFilter":"1","ctl00$SitePH$txtGRNo":"",
            "ctl00$SitePH$ucPaging$txtPageNo":str(page),
            "ctl00$SitePH$ucPaging$btnGo":"Go",
        }
        body = urllib.parse.urlencode(data)
        hdrs = {"User-Agent":UA,"Connection":"keep-alive","Cookie":self.cookie,
                "Content-Type":"application/x-www-form-urlencoded",
                "Referer":BASE+PATH,"Origin":BASE}
        self.conn.request("POST", PATH, body=body, headers=hdrs)
        r = self.conn.getresponse(); self.html = r.read().decode("utf-8","replace")
        if r.status != 200:
            raise RuntimeError(f"page {page} -> HTTP {r.status}")
        return self.html

def parse_rows(html):
    rows = []
    for m in re.finditer(r'dgvDocuments_a1_(\d+)"[^>]*href[^>]*', html):  # anchor per row (fallback)
        pass
    # robust: iterate by row index using the label ids
    idx = 0
    while True:
        href = re.search(r'href="([^"]+?\.pdf)"\s+id="SitePH_dgvDocuments_a1_%d"' % idx, html) \
            or re.search(r'id="SitePH_dgvDocuments_a1_%d"[^>]*href="([^"]+?\.pdf)"' % idx, html)
        # anchor markup is: <a href="..." id="SitePH_dgvDocuments_a1_N" ...>
        a = re.search(r'<a\s+href="([^"]+?\.pdf)"\s+id="SitePH_dgvDocuments_a1_%d"' % idx, html)
        if not a:
            break
        rows.append({
            "sn":    span(html, "SitePH_dgvDocuments_lblSN_%d" % idx),
            "dept":  span(html, "SitePH_dgvDocuments_Label6_%d" % idx),
            "title": span(html, "SitePH_dgvDocuments_Label1_%d" % idx),
            "code":  span(html, "SitePH_dgvDocuments_Label2_%d" % idx),
            "date":  span(html, "SitePH_dgvDocuments_Label7_%d" % idx),
            "sizekb":span(html, "SitePH_dgvDocuments_lblFileSize_%d" % idx),
            "url":   urllib.parse.urljoin(BASE + "/Site/x", a.group(1).replace("../","")),
        })
        idx += 1
    return rows

def abs_pdf(href):
    # hrefs look like ../Site/Upload/Government%20Resolutions/Marathi/xxx.pdf
    return BASE + "/" + href.lstrip("./")

def download_pdf(url, dest):
    req = urllib.request.Request(url, headers={"User-Agent": UA, "Referer": BASE+PATH})
    with urllib.request.urlopen(req, timeout=120, context=CTX) as r:
        data = r.read()
    if len(data) < 1000:
        raise RuntimeError("too small (%d bytes)" % len(data))
    with open(dest, "wb") as f:
        f.write(data)
    return len(data)

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=r"E:\Dad Project\GR_Downloads")
    ap.add_argument("--max-pages", type=int, default=0, help="0 = all")
    args = ap.parse_args()
    os.makedirs(args.out, exist_ok=True)

    lst = Listing(); lst.open()
    total_rec  = dev2int(span(lst.html, "SitePH_ucPaging_lblTotalRecords"))
    total_page = dev2int(span(lst.html, "SitePH_ucPaging_lblTotalPages"))
    print(f"portal reports {total_rec} GRs across {total_page} pages")
    last_page = total_page if args.max_pages == 0 else min(total_page, args.max_pages)

    meta_path = os.path.join(args.out, "metadata.csv")
    seen = set()
    if os.path.exists(meta_path):
        with open(meta_path, encoding="utf-8") as f:
            for row in csv.DictReader(f):
                seen.add(row["code"])
    mf = open(meta_path, "a", newline="", encoding="utf-8-sig")
    writer = csv.writer(mf)
    if mf.tell() == 0:
        writer.writerow(["sn","code","date","dept","title","sizekb","url","file"])

    ok = skip = fail = 0
    for page in range(1, last_page + 1):
        try:
            html = lst.html if page == 1 else lst.goto(page)
        except Exception as e:
            print(f"  page {page}: listing error ({e}); reopening + skipping ahead")
            lst.open()
            # fast-forward back to this page
            try:
                for p in range(2, page + 1): lst.goto(p)
                html = lst.html
            except Exception as e2:
                print(f"  page {page}: unrecoverable ({e2}); stopping"); break
        rows = parse_rows(html)
        cur = span(html, "SitePH_ucPaging_lblCurrentPageNo")
        print(f"page {page}/{last_page} (portal cur={cur}): {len(rows)} GRs")
        for r in rows:
            code = r["code"] or sanitize(r["title"],40)
            deptdir = os.path.join(args.out, sanitize(r["dept"], 60) or "misc")
            os.makedirs(deptdir, exist_ok=True)
            fname = f'{r["date"].replace("-","")}_{sanitize(r["title"],70)}_{code}.pdf'
            dest  = os.path.join(deptdir, fname)
            url   = abs_pdf(re.sub(r'^.*?/Site/', 'Site/', r["url"]))
            # r["url"] was already absolutized in parse_rows; rebuild cleanly:
            m = re.search(r'(Site/Upload/.*\.pdf)', r["url"])
            url = BASE + "/" + m.group(1) if m else r["url"]
            if code in seen or (os.path.exists(dest) and os.path.getsize(dest) > 1000):
                skip += 1; seen.add(code); continue
            try:
                n = download_pdf(url, dest)
                writer.writerow([r["sn"],code,r["date"],r["dept"],r["title"],r["sizekb"],url,dest])
                mf.flush(); seen.add(code); ok += 1
                print(f"   OK  {fname}  ({n//1024} KB)")
                time.sleep(0.3)
            except Exception as e:
                fail += 1
                print(f"   FAIL {url}  ({e})")
    mf.close()
    print(f"\nDONE. downloaded={ok} skipped={skip} failed={fail}")
    print(f"files under: {args.out}")
    print(f"index: {meta_path}")

if __name__ == "__main__":
    main()
