"""
gr_history.py — download the FULL historical GR archive from gr.maharashtra.gov.in.

Unlike gr_download.py (recent ~7-day window, no CAPTCHA), the historical archive
is only reachable through the date-range search, which the server hard-requires a
CAPTCHA to run. This script automates everything EXCEPT reading the CAPTCHA:

  For each date slice (default: one calendar month):
    1. loads a fresh CAPTCHA image, saves it, and opens it in your image viewer
    2. you type the 4-5 characters you see
    3. it runs the search, then AUTO-PAGINATES the whole slice (no more CAPTCHAs
       for that slice) and downloads every GR PDF

So a full 20-year sweep of ALL departments is ~one CAPTCHA per month (~260 total),
not per-GR. It shares the same output tree + metadata.csv as gr_download.py and
skips anything already downloaded, so it MERGES with your existing 534 recent GRs.

HANDS-FREE MODE (default): a Tesseract OCR solver auto-reads each CAPTCHA and
retries with a fresh one on failure (the search self-validates by date, so wrong
reads cost nothing but a refetch). Per-try accuracy is modest (~20%), but with
--max-auto 25 retries each month is cracked ~99% of the time with no human input.
Add --unattended 1 to never prompt: any month OCR can't crack in --max-auto tries
is logged to _ocr_failed_slices.txt for a quick later manual pass. Use --ocr 0 to
disable OCR and type every CAPTCHA yourself.

Usage:
    # fully hands-free overnight sweep of everything:
    python gr_history.py --start 2005-01 --end 2026-07 --unattended 1
    # OCR-assisted but prompt me when it can't read one:
    python gr_history.py --start 2005-01 --end 2026-07
    # pure manual:
    python gr_history.py --start 2020-01 --end 2020-12 --ocr 0

Resumable: completed slices are recorded in <out>/_slices_done.json — rerun any
time and it continues where it stopped.

Self-validating: after each search it checks the returned rows' dates actually
fall inside the requested slice. If they don't (wrong CAPTCHA -> silent fallback
to the default view), it discards the result and re-prompts for a new CAPTCHA.

Usage:
    python gr_history.py --start 2005-01 --end 2026-07
    python gr_history.py --start 2020-01 --end 2020-12 --step 1
    python gr_history.py --start 2010-01 --end 2015-12 --auto-open 0   # print path instead of opening

Notes:
  * DATE_FMT below is the format posted to the site. If a slice keeps returning
    out-of-range rows even with a correct CAPTCHA, flip it to "%d-%m-%Y".
  * If a month is enormous, use a smaller --step won't help (step is in months);
    instead the slice just paginates more. Ctrl-C is safe (progress is saved).
"""
import re, ssl, sys, os, csv, time, json, argparse, http.client, urllib.parse, urllib.request
sys.stdout.reconfigure(encoding="utf-8")

HOST="gr.maharashtra.gov.in"; PATH="/1145/Government-Resolutions"; BASE="https://"+HOST
CAPTCHA_PATH="/Site/Information/captcha.aspx"
UA="Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0 Safari/537.36"
CTX=ssl.create_default_context(); CTX.check_hostname=False; CTX.verify_mode=ssl.CERT_NONE
DATE_FMT="%d/%m/%Y"     # format submitted to txtFromDate/txtToDate

# ---------- small helpers ----------
def dev2int(s):
    return int((s or "").translate(str.maketrans("०१२३४५६७८९","0123456789")) or "0")
def hidden(h,n):
    m=re.search(r'id="%s"[^>]*\svalue="([^"]*)"'%re.escape(n),h); return m.group(1) if m else ""
def span(h,s):
    m=re.search(r'id="%s"[^>]*>([^<]*)'%re.escape(s),h); return m.group(1).strip() if m else ""
def sanitize(s,limit=90):
    s=re.sub(r'[\\/:*?"<>|\r\n\t]+'," ",s or "").strip(); s=re.sub(r"\s+"," ",s)
    return s[:limit].strip() or "GR"

# ---------- optional CAPTCHA OCR (Tesseract) ----------
_OCR_READY=None
def ocr_available():
    global _OCR_READY
    if _OCR_READY is not None: return _OCR_READY
    try:
        import pytesseract  # noqa
        from PIL import Image  # noqa
        os.environ.setdefault("TESSDATA_PREFIX", os.path.join(os.path.dirname(os.path.abspath(__file__)),"tessdata"))
        pytesseract.pytesseract.tesseract_cmd=r"C:\Program Files\Tesseract-OCR\tesseract.exe"
        _OCR_READY=True
    except Exception:
        _OCR_READY=False
    return _OCR_READY

def _otsu(im):
    h=im.histogram(); total=sum(h); s=sum(i*h[i] for i in range(256))
    wB=sumB=mx=0; thr=127
    for i in range(256):
        wB+=h[i]
        if wB==0: continue
        wF=total-wB
        if wF==0: break
        sumB+=i*h[i]; between=wB*wF*((sumB/wB)-((s-sumB)/wF))**2
        if between>mx: mx=between; thr=i
    return thr

def ocr_solve(path):
    """Best-effort read of a GR-portal CAPTCHA. Returns '' if implausible."""
    if not ocr_available(): return ""
    import pytesseract
    from PIL import Image, ImageOps
    WL="ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    try:
        im=Image.open(path).convert("L")
        im=im.crop((3,3,im.width-3,im.height-3))
        im=im.resize((im.width*5,im.height*5),Image.LANCZOS)
        im=ImageOps.autocontrast(im)
        t=_otsu(im); im=im.point(lambda p:0 if p<t else 255)
        votes={}
        for psm in (7,8,13):
            g=re.sub(r'[^A-Za-z0-9]','',pytesseract.image_to_string(
                im,lang="eng",config=f'--psm {psm} -c tessedit_char_whitelist={WL}'))
            votes[g]=votes.get(g,0)+1
        best=sorted(votes.items(), key=lambda kv:(4<=len(kv[0])<=7, kv[1], len(kv[0])), reverse=True)
        cand=best[0][0] if best else ""
        return cand if 4<=len(cand)<=7 else ""
    except Exception:
        return ""

def parse_rows(html):
    rows=[]; idx=0
    while True:
        a=re.search(r'<a\s+href="([^"]+?\.pdf)"\s+id="SitePH_dgvDocuments_a1_%d"'%idx,html)
        if not a: break
        m=re.search(r'(Site/Upload/.*?\.pdf)',a.group(1))
        rows.append({
            "sn":span(html,"SitePH_dgvDocuments_lblSN_%d"%idx),
            "dept":span(html,"SitePH_dgvDocuments_Label6_%d"%idx),
            "title":span(html,"SitePH_dgvDocuments_Label1_%d"%idx),
            "code":span(html,"SitePH_dgvDocuments_Label2_%d"%idx),
            "date":span(html,"SitePH_dgvDocuments_Label7_%d"%idx),
            "sizekb":span(html,"SitePH_dgvDocuments_lblFileSize_%d"%idx),
            "url":BASE+"/"+m.group(1) if m else "",
        })
        idx+=1
    return rows

def months(start,end):
    y,m=start; ey,em=end
    while (y,m)<=(ey,em):
        yield y,m
        m+=1
        if m>12: m=1; y+=1

# ---------- portal session (sticky connection + cookie jar) ----------
class Portal:
    def __init__(self):
        self.conn=None; self.jar={}; self.html=""
        self.frm=""; self.to=""      # active search date range (carried into pagination)
    def _c(self):
        if self.conn:
            try:self.conn.close()
            except Exception:pass
        self.conn=http.client.HTTPSConnection(HOST,443,context=CTX,timeout=120)
    def _absorb(self,r):
        for k,v in r.getheaders():
            if k.lower()=="set-cookie":
                for p in re.split(r',(?=[^;]+=)',v):
                    kv=p.split(";")[0].strip()
                    if "=" in kv:
                        a,b=kv.split("=",1); self.jar[a]=b
    def _ck(self): return "; ".join(f"{a}={b}" for a,b in self.jar.items())
    def open(self):
        self._c()
        self.conn.request("GET",PATH,headers={"User-Agent":UA,"Connection":"keep-alive"})
        r=self.conn.getresponse(); self.html=r.read().decode("utf-8","replace"); self._absorb(r)
        return self.html
    def captcha_jpg(self,dest):
        self.conn.request("GET",CAPTCHA_PATH,headers={"User-Agent":UA,"Connection":"keep-alive",
                          "Cookie":self._ck(),"Referer":BASE+PATH})
        r=self.conn.getresponse(); img=r.read(); self._absorb(r)
        with open(dest,"wb") as f: f.write(img)
        return len(img)
    def _post(self,data):
        body=urllib.parse.urlencode(data)
        self.conn.request("POST",PATH,body=body,headers={"User-Agent":UA,"Connection":"keep-alive",
            "Cookie":self._ck(),"Content-Type":"application/x-www-form-urlencoded",
            "Referer":BASE+PATH,"Origin":BASE})
        r=self.conn.getresponse(); self.html=r.read().decode("utf-8","replace"); self._absorb(r)
        if r.status!=200: raise RuntimeError(f"HTTP {r.status}")
        return self.html
    def search(self,frm,to,code):
        self.frm=frm; self.to=to     # remember for pagination postbacks
        return self._post({
            "__EVENTTARGET":"","__EVENTARGUMENT":"",
            "__VIEWSTATE":hidden(self.html,"__VIEWSTATE"),
            "__VIEWSTATEGENERATOR":hidden(self.html,"__VIEWSTATEGENERATOR"),
            "__VIEWSTATEENCRYPTED":"","__EVENTVALIDATION":hidden(self.html,"__EVENTVALIDATION"),
            "ctl00$SitePH$ddlDepartmentType":"","ctl00$SitePH$txtKeywords":"",
            "ctl00$SitePH$txtTitle":"","ctl00$SitePH$ddlCategory":"",
            "ctl00$SitePH$rblDateFilter":"1","ctl00$SitePH$txtFromDate":frm,
            "ctl00$SitePH$txtToDate":to,"ctl00$SitePH$txtGRNo":"",
            "ctl00$SitePH$txtimgcode":code,"ctl00$SitePH$btnSearch":"शोधा"})
    def goto(self,page):
        # MUST resend the date range, else the server drops the filter and
        # reverts to the default recent listing on page 2+.
        return self._post({
            "__EVENTTARGET":"","__EVENTARGUMENT":"",
            "__VIEWSTATE":hidden(self.html,"__VIEWSTATE"),
            "__VIEWSTATEGENERATOR":hidden(self.html,"__VIEWSTATEGENERATOR"),
            "__VIEWSTATEENCRYPTED":"","__EVENTVALIDATION":hidden(self.html,"__EVENTVALIDATION"),
            "ctl00$SitePH$ddlDepartmentType":"","ctl00$SitePH$txtKeywords":"",
            "ctl00$SitePH$txtTitle":"","ctl00$SitePH$ddlCategory":"",
            "ctl00$SitePH$rblDateFilter":"1",
            "ctl00$SitePH$txtFromDate":self.frm,"ctl00$SitePH$txtToDate":self.to,
            "ctl00$SitePH$txtGRNo":"",
            "ctl00$SitePH$ucPaging$txtPageNo":str(page),"ctl00$SitePH$ucPaging$btnGo":"Go"})

def download_pdf(url,dest):
    req=urllib.request.Request(url,headers={"User-Agent":UA,"Referer":BASE+PATH})
    with urllib.request.urlopen(req,timeout=120,context=CTX) as r: data=r.read()
    if len(data)<1000: raise RuntimeError("too small")
    with open(dest,"wb") as f: f.write(data)
    return len(data)

def in_slice(rows, y, m):
    """True if the majority of returned rows fall in year-month (y,m)."""
    good=0; tot=0
    for r in rows:
        mm=re.match(r'(\d{2})-(\d{2})-(\d{4})', r["date"] or "")
        if not mm: continue
        tot+=1
        if int(mm.group(3))==y and int(mm.group(2))==m: good+=1
    return tot>0 and good >= max(1, tot//2)

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("--out",default=r"E:\Dad Project\GR_Downloads")
    ap.add_argument("--start",required=True,help="YYYY-MM")
    ap.add_argument("--end",required=True,help="YYYY-MM")
    ap.add_argument("--step",type=int,default=1,help="months per slice (default 1)")
    ap.add_argument("--auto-open",type=int,default=1,help="1=open captcha image, 0=just print path")
    ap.add_argument("--max-captcha-tries",type=int,default=6,help="manual attempts per slice")
    ap.add_argument("--ocr",type=int,default=1,help="1=try Tesseract auto-solve first, 0=manual only")
    ap.add_argument("--max-auto",type=int,default=25,help="OCR auto-solve attempts per slice before fallback")
    ap.add_argument("--unattended",type=int,default=0,help="1=never prompt; log OCR failures and move on")
    args=ap.parse_args()
    if args.ocr and not ocr_available():
        print("NOTE: OCR requested but pytesseract/Tesseract not available — using manual mode.")
        args.ocr=0
    if args.unattended and not args.ocr:
        print("ERROR: --unattended needs --ocr 1"); return
    os.makedirs(args.out,exist_ok=True)
    cap_img=os.path.join(args.out,"_captcha.jpg")
    done_path=os.path.join(args.out,"_slices_done.json")
    done=set(json.load(open(done_path)) ) if os.path.exists(done_path) else set()

    sy,sm=map(int,args.start.split("-")); ey,em=map(int,args.end.split("-"))
    slice_list=list(months((sy,sm),(ey,em)))

    meta_path=os.path.join(args.out,"metadata.csv")
    seen=set()
    if os.path.exists(meta_path):
        with open(meta_path,encoding="utf-8-sig") as f:
            for row in csv.DictReader(f):
                if row.get("code"): seen.add(row["code"])
    mf=open(meta_path,"a",newline="",encoding="utf-8-sig"); writer=csv.writer(mf)
    if mf.tell()==0:
        writer.writerow(["sn","code","date","dept","title","sizekb","url","file"])

    import calendar
    p=Portal()
    tot_ok=tot_skip=tot_fail=0
    print(f"Historical sweep: {len(slice_list)} monthly slices  {args.start} .. {args.end}")
    print(f"Output merges into: {args.out}\n")

    for (y,m) in slice_list:
        key=f"{y}-{m:02d}"
        if key in done:
            print(f"[{key}] already done — skip"); continue
        last_day=calendar.monthrange(y,m)[1]
        frm=time.strftime(DATE_FMT,(y,m,1,0,0,0,0,0,0))
        to =time.strftime(DATE_FMT,(y,m,last_day,0,0,0,0,0,0))

        print(f"\n[{key}] range {frm} .. {to}")
        got=False

        # --- Phase 1: OCR auto-solve (unattended-capable) ---
        if args.ocr:
            for a in range(1,args.max_auto+1):
                p.open(); p.captcha_jpg(cap_img)
                guess=ocr_solve(cap_img)
                if not guess:
                    continue                       # implausible read -> new captcha
                try:
                    html=p.search(frm,to,guess)
                except Exception:
                    continue
                if in_slice(parse_rows(html),y,m):
                    got=True; print(f"  OCR solved on try {a}: {guess!r}"); break
            if not got:
                msg=f"  OCR failed after {args.max_auto} tries"
                if args.unattended:
                    print(msg+" — logging for a manual pass, moving on.")
                    with open(os.path.join(args.out,"_ocr_failed_slices.txt"),"a") as fh:
                        fh.write(key+"\n")
                    continue
                print(msg+" — falling back to manual entry.")

        # --- Phase 2: manual entry (fallback / --ocr 0) ---
        if not got:
            for attempt in range(1,args.max_captcha_tries+1):
                p.open(); p.captcha_jpg(cap_img)
                if args.auto_open:
                    try: os.startfile(cap_img)      # noqa (Windows)
                    except Exception: print("  (couldn't auto-open; view it manually)")
                sug=ocr_solve(cap_img) if args.ocr else ""
                print(f"  CAPTCHA image: {cap_img}")
                prompt=f"  enter CAPTCHA (attempt {attempt}/{args.max_captcha_tries}"
                prompt+=f", suggest {sug!r}" if sug else ""
                code=input(prompt+", blank=skip slice): ").strip() or sug
                if not code:
                    print("  skipped."); break
                try:
                    html=p.search(frm,to,code)
                except Exception as e:
                    print(f"  search error: {e}; retrying"); continue
                if in_slice(parse_rows(html),y,m):
                    got=True; break
                print("  -> results not in requested month (wrong CAPTCHA?). new code.")
        if not got:
            continue

        total_rec=dev2int(span(p.html,"SitePH_ucPaging_lblTotalRecords"))
        total_page=dev2int(span(p.html,"SitePH_ucPaging_lblTotalPages"))
        print(f"  ✓ {total_rec} GRs across {total_page} pages")

        page=1
        while True:
            rows=parse_rows(p.html)
            if not in_slice(rows,y,m):
                print(f"    page {page}: rows fell outside {key} (filter drift) — stopping slice safely.")
                break
            for r in rows:
                code=r["code"] or sanitize(r["title"],40)
                if code in seen:
                    tot_skip+=1; continue
                deptdir=os.path.join(args.out,sanitize(r["dept"],60) or "misc")
                os.makedirs(deptdir,exist_ok=True)
                fname=f'{(r["date"] or "").replace("-","")}_{sanitize(r["title"],70)}_{code}.pdf'
                dest=os.path.join(deptdir,fname)
                if os.path.exists(dest) and os.path.getsize(dest)>1000:
                    seen.add(code); tot_skip+=1; continue
                if not r["url"]:
                    tot_fail+=1; continue
                try:
                    n=download_pdf(r["url"],dest)
                    writer.writerow([r["sn"],code,r["date"],r["dept"],r["title"],r["sizekb"],r["url"],dest])
                    mf.flush(); seen.add(code); tot_ok+=1
                    time.sleep(0.25)
                except Exception as e:
                    tot_fail+=1; print(f"    FAIL {r['url']} ({e})")
            print(f"    page {page}/{total_page}  (running: ok={tot_ok} skip={tot_skip} fail={tot_fail})")
            if page>=total_page: break
            page+=1
            for retry in range(3):
                try: p.goto(page); break
                except Exception as e:
                    print(f"    page {page} error ({e}); reconnect+recover");
                    if retry==2:
                        print("    giving up on rest of slice"); page=total_page; break
                    time.sleep(2)
        done.add(key); json.dump(sorted(done),open(done_path,"w"))
        print(f"  [{key}] slice complete. progress saved.")

    mf.close()
    print(f"\nDONE. downloaded={tot_ok} skipped={tot_skip} failed={tot_fail}")
    print(f"archive: {args.out}\nindex: {meta_path}")

if __name__=="__main__":
    main()
