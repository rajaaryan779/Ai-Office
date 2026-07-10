<#
  Curated GR sorter for the Administration app.
  Maps PDFs from F:\Administration\Gore Avinash GR into the app's establishment
  topic folders. Subfolder-name mapping first (most reliable), then filename
  keyword matching for the big unsorted piles (GR1, Gedam Nagpur MCSR, G.R).

  Dry-run by default. Pass -Apply to actually copy.
  -PerTopic  : max PDFs to keep per topic (most recent by date in filename)
  -BudgetMB  : global cap on total MB added
#>
param(
    [switch]$Apply,
    [int]$PerTopic = 4,
    [double]$BudgetMB = 55
)

$src    = "F:\Administration\Gore Avinash GR"
$assets = "E:\Dad Project\app\src\main\assets\pdfs"

# --- Known subfolder -> app topic folder ---
$folderMap = @{
    "DA"                   = "DA"
    "ACP"                  = "ASWASIT PRAGATI YOJNA 10,20,30 LABH"
    "CAS"                  = "ASWASIT PRAGATI YOJNA 10,20,30 LABH"
    "Medical"              = "MEDICALBILL"
    "Medical Reibursment"  = "MEDICALBILL"
    "Anukampa"             = "ANUKAMPA"
    "Confidential Reports" = "GOPNIYA AHWAL"
    "RTI"                  = "MAHITI ADHIKAR"
    "DCRG & Pension"       = "Nivrutti vetan"
    "Advance Increment"    = "ONE STEP FIXATION"
    "Soprts Increments"    = "ONE STEP FIXATION"
    "Ban of Posts"         = "ADHISANKHYA PADE"
    "6th Pay"              = "4TH ,5TH,6TH,7THPAY"
    "TA Phy.Handi"         = "TRAVALING ALLOWENCE"
}

# Education-only subfolders to skip entirely (general establishment scope).
$skipFolders = @(
    "Jr college GR","Jr. College","Caste Validity","Reservation","Admission GR",
    "Minimum Qualification of Teaching Recruitment","Asso. to Professor",
    "Principal HRA Judgements","Increase in Retirement age Teaching","Non-Teaching",
    "Part Time","Teaching old Fixation","Non-Teaching Old Fixation","Schoolarship",
    "Vipashana","LMC 2017","ZP","HTE Sevarth","Patil Sir GR","Retirement Age Gr",
    "HRA GRs","HRA,CLA,TA","Jr. College"
)

# --- Filename keyword -> topic (for GR1 / Gedam MCSR / G.R / GAD piles) ---
# First match wins; order matters (specific first).
$kw = [ordered]@{
    "ASWASIT PRAGATI YOJNA 10,20,30 LABH" = @("acp","cas","assured career","career progression"," 10 20 30","10,20,30")
    "ANUKAMPA"                            = @("anukampa","compassionate")
    "MEDICALBILL"                         = @("medical","reimburs")
    "GOPNIYA AHWAL"                       = @("confidential","gopniya"," car ")
    "MAHITI ADHIKAR"                      = @("rti","right to info","mahiti adhikar")
    "Nivrutti vetan"                      = @("pension","commutation","dcrg","gratuity","nivrutt","superannuat")
    "GPF RULE"                            = @("gpf","g.p.f")
    "SUSPENTION"                          = @("suspension","suspend","nilamban")
    "GENERAL TRANSFER"                    = @("transfer","badli")
    "ALL TYPE LEAVE"                      = @(" leave","raja ","rajaa","earned leave")
    "ONE STEP FIXATION"                   = @("increment","one step","one-step","advance increment")
    "7th pay"                             = @("7th pay","7 pay","seventh pay","7thpay")
    "4TH ,5TH,6TH,7THPAY"                 = @("6th pay","5th pay","4th pay","sixth pay")
    "TRAVALING ALLOWENCE"                 = @(" ta ","travel","traveling","travelling")
    "DA"                                  = @("dearness"," da ","daarrear","da arrear")
    "nps"                                 = @("nps","dcps","new pension")
    "MANIV DINANK"                        = @("notional","maniv dinank")
    "PAY PROTECTION"                      = @("pay protection")
    "EXCESS PAY RECOVERY"                 = @("excess pay","recovery of pay","over payment","overpayment")
}

function Get-FileDate($name) {
    if ($name -match '(\d{1,2})[._](\d{1,2})[._](\d{4})') {
        try { return [datetime]::new([int]$matches[3],[int]$matches[2],[int]$matches[1]) } catch {}
    }
    if ($name -match '(\d{2})(\d{2})(\d{4})') {
        try { return [datetime]::new([int]$matches[3],[int]$matches[2],[int]$matches[1]) } catch {}
    }
    return $null
}

function Resolve-Topic($file) {
    $parent = $file.Directory.Name
    if ($skipFolders -contains $parent) { return $null }
    if ($folderMap.ContainsKey($parent)) { return $folderMap[$parent] }
    $hay = (" " + $parent + " " + $file.BaseName + " ").ToLower()
    foreach ($topic in $kw.Keys) {
        foreach ($k in $kw[$topic]) { if ($hay.Contains($k)) { return $topic } }
    }
    return $null
}

Write-Host "Scanning $src ..." -ForegroundColor Cyan
$all = Get-ChildItem $src -Recurse -File -Include *.pdf
$buckets = @{}
foreach ($f in $all) {
    $t = Resolve-Topic $f
    if ($null -eq $t) { continue }
    if (-not $buckets.ContainsKey($t)) { $buckets[$t] = New-Object System.Collections.ArrayList }
    [void]$buckets[$t].Add([pscustomobject]@{
        File = $f; Date = (Get-FileDate $f.Name); SizeMB = [math]::Round($f.Length/1MB,2)
    })
}

# Select per-topic: newest first, cap PerTopic, then enforce global budget.
$selected = New-Object System.Collections.ArrayList
$running = 0.0
foreach ($t in ($buckets.Keys | Sort-Object)) {
    $items = $buckets[$t] | Sort-Object @{e={$_.Date};Descending=$true}, @{e={$_.SizeMB}} | Select-Object -First $PerTopic
    foreach ($it in $items) {
        if (($running + $it.SizeMB) -gt $BudgetMB) { continue }
        $running += $it.SizeMB
        [void]$selected.Add([pscustomobject]@{ Topic=$t; Name=$it.File.Name; SizeMB=$it.SizeMB; Path=$it.File.FullName })
    }
}

"`n===== PLAN (PerTopic=$PerTopic, Budget=${BudgetMB}MB) ====="
$selected | Group-Object Topic | Sort-Object Name | ForEach-Object {
    "{0,2} files, {1,6:N1} MB  ->  {2}" -f $_.Count, (($_.Group | Measure-Object SizeMB -Sum).Sum), $_.Name
}
"`nTOTAL selected: {0} files, {1:N1} MB  (app goes ~146MB -> ~{2:N0}MB)" -f $selected.Count, $running, (146+$running)
"Topics matched: " + ($selected | Select-Object -ExpandProperty Topic -Unique).Count

if ($Apply) {
    "`nCopying..."
    foreach ($s in $selected) {
        $dest = Join-Path $assets $s.Topic
        if (-not (Test-Path $dest)) { New-Item -ItemType Directory -Path $dest -Force | Out-Null }
        Copy-Item $s.Path (Join-Path $dest $s.Name) -Force
    }
    "Done. Copied $($selected.Count) files."
} else {
    "`n(DRY RUN - no files copied. Re-run with -Apply to copy.)"
}
