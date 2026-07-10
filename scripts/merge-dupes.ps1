<#
  Merges duplicate topic folders into one, dedupes identical PDFs by content
  hash (keeps a single copy), and deletes the now-empty duplicate folders.
  Dry-run by default; pass -Apply to make changes.
#>
param([switch]$Apply)

$pdfs = "E:\Dad Project\app\src\main\assets\pdfs"

$merges = @(
    @{ Keep="LEAVE ENCASHMENT";                    Sources=@("RAJA ROKHIKARAN","RAJA ROKHIKARANNew folder") },
    @{ Keep="VITTIYA ADHIKAR";                     Sources=@("VITTIY ADHIKAR") },
    @{ Keep="AC BILL";                             Sources=@("AC BII") },
    @{ Keep="CONTRACUAL APPOINTMENT";              Sources=@("CONTRATUAL SERVICE") },
    @{ Keep="4TH ,5TH,6TH,7THPAY";                 Sources=@("7th pay") },
    @{ Keep="NPS SUPERANUATION AND FAMILY PENTION";Sources=@("nps") }
)

function Hashes($dir) {
    $h = @{}
    if (Test-Path $dir) {
        Get-ChildItem $dir -File -Include *.pdf,*.PDF -Recurse | ForEach-Object {
            $hash = (Get-FileHash $_.FullName -Algorithm MD5).Hash
            $h[$hash] = $_.FullName
        }
    }
    return $h
}

$act = if ($Apply) { "" } else { "[dry] " }

foreach ($m in $merges) {
    $keep = Join-Path $pdfs $m.Keep
    if (-not (Test-Path $keep)) {
        if ($Apply) { New-Item -ItemType Directory -Path $keep -Force | Out-Null }
        "${act}create keep folder: $($m.Keep)"
    }
    $keepHashes = Hashes $keep
    foreach ($srcName in $m.Sources) {
        $src = Join-Path $pdfs $srcName
        if (-not (Test-Path $src)) { "${act}(missing source: $srcName)"; continue }
        Get-ChildItem $src -File -Include *.pdf,*.PDF -Recurse | ForEach-Object {
            $hash = (Get-FileHash $_.FullName -Algorithm MD5).Hash
            if ($keepHashes.ContainsKey($hash)) {
                "${act}skip duplicate '$($_.Name)' (already in $($m.Keep))"
            } else {
                $dest = Join-Path $keep $_.Name
                $n = 1
                while (Test-Path $dest) { $dest = Join-Path $keep ($_.BaseName + "_$n" + $_.Extension); $n++ }
                if ($Apply) { Move-Item $_.FullName $dest -Force }
                $keepHashes[$hash] = $dest
                "${act}move '$($_.Name)'  $srcName -> $($m.Keep)"
            }
        }
        if ($Apply) { Remove-Item $src -Recurse -Force }
        "${act}DELETE duplicate folder: $srcName"
    }
}

# --- Global within-folder dedupe (keep single copy of identical PDFs) ---
"`n--- within-folder duplicate files ---"
$dupCount = 0
Get-ChildItem $pdfs -Directory | ForEach-Object {
    $seen = @{}
    Get-ChildItem $_.FullName -File -Include *.pdf,*.PDF | ForEach-Object {
        $hash = (Get-FileHash $_.FullName -Algorithm MD5).Hash
        if ($seen.ContainsKey($hash)) {
            $dupCount++
            "${act}remove dup file '$($_.Name)' in $($_.Directory.Name) (== $($seen[$hash]))"
            if ($Apply) { Remove-Item $_.FullName -Force }
        } else { $seen[$hash] = $_.Name }
    }
}
"Within-folder duplicates: $dupCount"
if ($Apply) { "`nAPPLIED." } else { "`nDRY RUN - re-run with -Apply." }
