$ErrorActionPreference = "Stop"
$here = $PSScriptRoot
$assetsRoot = [System.IO.Path]::GetFullPath((Join-Path $here "..\app\src\main\assets"))
$pdfsRoot   = [System.IO.Path]::GetFullPath((Join-Path $assetsRoot "pdfs"))
$labelsPath = Join-Path $here "marathi-labels.json"
$out        = Join-Path $assetsRoot "topics.json"

$labelsRaw = [System.IO.File]::ReadAllText($labelsPath, [System.Text.UTF8Encoding]::new($false))
$labelsObj = $labelsRaw | ConvertFrom-Json
$labels = @{}
$labelsObj.PSObject.Properties | ForEach-Object { $labels[$_.Name] = $_.Value }

function Get-AllPdfs([string]$folderPath, [string]$relativeBase) {
    $pdfs = @()
    Get-ChildItem -Path $folderPath -Recurse -File -Include "*.pdf","*.PDF" | ForEach-Object {
        $full = $_.FullName
        $rel  = $full.Substring($relativeBase.Length).TrimStart('\').Replace('\','/')
        $pdfs += [PSCustomObject]@{
            file = $rel
            name = $_.BaseName
            size_kb = [int]($_.Length / 1024)
        }
    }
    return ,$pdfs
}

$topics = @()
Get-ChildItem $pdfsRoot -Directory | Sort-Object Name | ForEach-Object {
    $folder = $_.Name
    $label = $labels[$folder]
    if (-not $label) { $label = $folder }
    $pdfs = Get-AllPdfs $_.FullName $pdfsRoot
    $topics += [PSCustomObject]@{
        id = ($folder.ToLower() -replace '[^a-z0-9]+','_').Trim('_')
        folder = $folder
        label_mr = $label
        label_en = $folder
        pdf_count = $pdfs.Count
        pdfs = $pdfs
    }
}

$wrapper = [PSCustomObject]@{
    generated_at = (Get-Date -Format "yyyy-MM-dd HH:mm")
    topic_count = $topics.Count
    pdf_count = ($topics | Measure-Object -Property pdf_count -Sum).Sum
    topics = $topics
}

$json = $wrapper | ConvertTo-Json -Depth 10
[System.IO.File]::WriteAllText($out, $json, [System.Text.UTF8Encoding]::new($false))
"Wrote $out"
"Topics: $($topics.Count), PDFs: $($wrapper.pdf_count)"
"Sample label_mr: $($topics[10].label_mr)"
"Sample file path: $($topics | Where-Object { $_.pdf_count -gt 0 } | Select-Object -First 1 -ExpandProperty pdfs | Select-Object -First 1 -ExpandProperty file)"
