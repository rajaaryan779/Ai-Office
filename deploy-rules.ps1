# ---------------------------------------------------------------------------
#  Ai प्रशासन — Firebase rules deploy helper
#
#  चालवा:   .\deploy-rules.ps1
#
#  हे स्क्रिप्ट Firestore व Storage चे सुरक्षा नियम तैनात करते.
#
#  पहिल्यांदा वापरण्यापूर्वी एकदाच लॉगिन करा:
#      E:\npm-global\firebase.cmd login
# ---------------------------------------------------------------------------

$ErrorActionPreference = "Stop"
$FB = "E:\npm-global\firebase.cmd"
$PROJECT = "officer-diary-2ee32"

if (-not (Test-Path $FB)) {
    Write-Host "firebase CLI सापडले नाही: $FB" -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "[1/4] लॉगिन तपासत आहे..." -ForegroundColor Cyan
$accounts = & $FB login:list 2>&1 | Out-String
if ($accounts -match "No authorized accounts") {
    Write-Host "  लॉगिन केलेले नाही. आधी हे चालवा:" -ForegroundColor Yellow
    Write-Host "      $FB login" -ForegroundColor White
    exit 1
}
Write-Host "  ठीक आहे." -ForegroundColor Green

Write-Host ""
Write-Host "[2/4] स्थानिक नियमांची प्रत ठेवत आहे..." -ForegroundColor Cyan
# टीप: firebase CLI v15 मध्ये live नियम उतरवण्याची आज्ञा नाही.
# सध्याचे live नियम पाहण्यासाठी Firebase Console वापरा — तिथे नियमांचा
# इतिहास (History) असतो, त्यामुळे कधीही मागील आवृत्तीवर परत जाता येते:
#   https://console.firebase.google.com/project/officer-diary-2ee32/firestore/rules
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$bk = "rules-backup-$stamp"
New-Item -ItemType Directory -Force -Path $bk | Out-Null
Copy-Item firestore.rules (Join-Path $bk "firestore.rules") -Force
Copy-Item storage.rules   (Join-Path $bk "storage.rules")   -Force
Write-Host "  जतन: $bk" -ForegroundColor Green
Write-Host "  (live नियम Console च्या History मधून परत मिळवता येतात)" -ForegroundColor Gray

Write-Host ""
Write-Host "[3/4] Storage नियम तैनात करत आहे (सुरक्षित — क्लायंट कोडशी संघर्ष नाही)..." -ForegroundColor Cyan
& $FB deploy --only storage --project $PROJECT
if ($LASTEXITCODE -ne 0) {
    Write-Host "  Storage तैनाती अयशस्वी." -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "[4/4] Firestore नियम तैनात करत आहे..." -ForegroundColor Cyan
Write-Host "  सूचना: यानंतर क्लायंटकडून subscription फील्ड लिहिता येणार नाहीत." -ForegroundColor Yellow
Write-Host "  (अ‍ॅप Play वर निलंबित असल्याने सध्या नवीन खरेदी होत नाहीत — त्यामुळे ठीक.)" -ForegroundColor Gray
& $FB deploy --only firestore:rules --project $PROJECT
if ($LASTEXITCODE -ne 0) {
    Write-Host "  Firestore तैनाती अयशस्वी." -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "पूर्ण. नियम तैनात झाले." -ForegroundColor Green
Write-Host "पडताळणीसाठी Console: https://console.firebase.google.com/project/$PROJECT/firestore/rules" -ForegroundColor Gray
Write-Host ""
