<#
.SYNOPSIS
    Builds a release and writes target\release\bsk-manifest.json for bsk_update.ps1.

.DESCRIPTION
    1. Builds target\release (bsk.jar, client.jar, server.jar, lib\, bsk_update.ps1).
    2. Lists every file with its size and SHA-256.
       - lib\*.jar point at Maven Central, so dependency jars never need to be uploaded.
       - Everything else points at the GitHub release v<Version>.
    3. Prints the files to upload to that GitHub release.

    Clinic PCs read https://github.com/<Repo>/releases/latest/download/bsk-manifest.json, so the
    release must be published as the latest release (not a draft or pre-release).

    Without -Version it asks for the version and the notes: that is what make_release.bat does.

.PARAMETER Open
    Afterwards, open the folder with the files and the page of the release on GitHub.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File tools\make_release.ps1 -Version 1.6.0 -Notes "Mã hoá kết nối"
#>
param(
    [ValidatePattern('^\d+\.\d+\.\d+$')][string]$Version,
    [string]$Notes = '',
    [string]$Repo = 'lds217/BSK-All-in-One-Clinic-Management-System',
    [switch]$SkipBuild,
    [switch]$SkipUrlCheck,
    [switch]$Open
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12

$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $ProjectRoot
$ReleaseDir = Join-Path $ProjectRoot 'target\release'
$ManifestName = 'bsk-manifest.json'
$ReleasesUrl = "https://github.com/$Repo/releases"

if (-not $Version) {
    $latest = $null
    try {
        $response = Invoke-WebRequest -Uri "$ReleasesUrl/latest/download/$ManifestName" -UseBasicParsing -TimeoutSec 20
        $text = if ($response.Content -is [byte[]]) { [Text.Encoding]::UTF8.GetString($response.Content) } else { [string]$response.Content }
        $latest = ($text.TrimStart([char]0xFEFF) | ConvertFrom-Json).version
        Write-Host "The clinic now gets version $latest." -ForegroundColor Cyan
    } catch {
        Write-Host 'Could not read the latest version on GitHub.' -ForegroundColor Yellow
    }
    while ($true) {
        $entered = "$(Read-Host 'New version, for example 2.0.1')".Trim()
        if ($entered -notmatch '^\d+\.\d+\.\d+$') {
            Write-Host 'Three numbers with dots are needed, like 2.0.1.' -ForegroundColor Yellow
        } elseif ($latest -and [version]$entered -le [version]$latest) {
            Write-Host "It must be higher than $latest, or the PCs do not see it as new." -ForegroundColor Yellow
        } else { break }
    }
    $Version = $entered
    $Notes = "$(Read-Host 'What changed')".Trim()
}

# Maven from the PATH, otherwise the one that comes with IntelliJ IDEA.
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    $bundled = Get-ChildItem -Path "$env:ProgramFiles\JetBrains\*\plugins\maven\lib\maven3\bin\mvn.cmd" -ErrorAction SilentlyContinue | Select-Object -Last 1
    if (-not $bundled) { throw 'Maven was not found. Install Maven or IntelliJ IDEA.' }
    $env:Path = "$($bundled.DirectoryName);$env:Path"
}

if (-not $SkipBuild) {
    # The build replaces target\, which a program started from VS Code or IntelliJ is using.
    $running = @(Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" -ErrorAction SilentlyContinue |
        Where-Object { $_.CommandLine -match 'BsK\.(server\.Server|client\.Client)' })
    if ($running.Count -gt 0) { throw 'BSK is running from VS Code or IntelliJ. Close it, then try again.' }
    Write-Host 'Building (mvn clean package)...' -ForegroundColor Cyan
    & mvn -q clean package
    if ($LASTEXITCODE -ne 0) { throw 'Maven build failed.' }
}
foreach ($required in @('bsk.jar', 'client.jar', 'server.jar', 'bsk_update.ps1', 'lib')) {
    if (-not (Test-Path (Join-Path $ReleaseDir $required))) { throw "Missing target\release\$required. Run without -SkipBuild." }
}

# Map each dependency file name to its Maven Central URL.
Write-Host 'Resolving dependency coordinates...' -ForegroundColor Cyan
$depsFile = Join-Path $ProjectRoot 'target\release-deps.txt'
& mvn -q dependency:list -DincludeScope=runtime "-DoutputFile=$depsFile"
if ($LASTEXITCODE -ne 0) { throw 'mvn dependency:list failed.' }
$central = @{}
foreach ($line in Get-Content $depsFile) {
    # group:artifact:type[:classifier]:version:scope [-- module ...]
    $coords = ($line -replace '\x1b\[[0-9;]*m', '' -replace '\s--\s.*$', '').Trim()
    $parts = $coords.Split(':')
    if ($parts.Count -lt 5) { continue }
    $group, $artifact, $type = $parts[0], $parts[1], $parts[2]
    if ($parts.Count -ge 6) { $classifier = $parts[3]; $ver = $parts[4] } else { $classifier = ''; $ver = $parts[3] }
    $fileName = if ($classifier) { "$artifact-$ver-$classifier.$type" } else { "$artifact-$ver.$type" }
    $central[$fileName] = 'https://repo1.maven.org/maven2/{0}/{1}/{2}/{3}' -f ($group -replace '\.', '/'), $artifact, $ver, $fileName
}

# Only the installation files are published; anything else in target\release is ignored.
$releaseFiles = @('bsk.jar', 'client.jar', 'server.jar', 'bsk_update.ps1' | ForEach-Object { Get-Item -LiteralPath (Join-Path $ReleaseDir $_) }) +
    @(Get-ChildItem -LiteralPath (Join-Path $ReleaseDir 'lib') -Filter '*.jar' -File | Sort-Object Name)
$files = @()
foreach ($file in $releaseFiles) {
    $relative = $file.FullName.Substring($ReleaseDir.Length + 1) -replace '\\', '/'
    if ($relative -like 'lib/*') {
        $url = $central[$file.Name]
        if (-not $url) { throw "No Maven coordinates found for $relative" }
    } else {
        $url = "https://github.com/$Repo/releases/download/v$Version/$relative"
    }
    $files += [pscustomobject][ordered]@{
        path   = $relative
        size   = $file.Length
        sha256 = (Get-FileHash -Algorithm SHA256 -LiteralPath $file.FullName).Hash.ToLowerInvariant()
        url    = $url
    }
}

if (-not $SkipUrlCheck) {
    Write-Host "Checking that $(@($files | Where-Object { $_.path -like 'lib/*' }).Count) dependency URLs exist on Maven Central..." -ForegroundColor Cyan
    foreach ($entry in $files | Where-Object { $_.path -like 'lib/*' }) {
        try {
            $head = Invoke-WebRequest -Uri $entry.url -Method Head -UseBasicParsing -TimeoutSec 30
            if ([int64]($head.Headers['Content-Length'] | Select-Object -First 1) -ne $entry.size) { throw "size differs from the local file" }
        } catch {
            throw "Dependency is not downloadable from Maven Central: $($entry.path) ($($entry.url)): $($_.Exception.Message)"
        }
    }
}

$manifest = [ordered]@{
    version      = $Version
    releaseNotes = $Notes
    files        = $files
}
$manifestPath = Join-Path $ReleaseDir $ManifestName
[IO.File]::WriteAllText($manifestPath, ($manifest | ConvertTo-Json -Depth 4))   # UTF-8 without BOM

$upload = @($files | Where-Object { $_.path -notlike 'lib/*' } | ForEach-Object { $_.path }) + $ManifestName + @('start_client.bat', 'start_server.bat')
$libMb = [math]::Round((($files | Where-Object { $_.path -like 'lib/*' } | Measure-Object -Property size -Sum).Sum) / 1MB, 1)

# A release with this tag can already exist, for example with the wrong files.
$exists = $false
try { $exists = (Invoke-WebRequest -Uri "$ReleasesUrl/tag/v$Version" -Method Head -UseBasicParsing -TimeoutSec 20).StatusCode -eq 200 } catch { }
$page = if ($exists) { "$ReleasesUrl/edit/v$Version" } else { "$ReleasesUrl/new?tag=v$Version&target=main&title=v$Version" }

Write-Host ''
Write-Host "Release $Version is ready in target\release" -ForegroundColor Green
Write-Host "  $($files.Count) files; $libMb MB of dependencies come from Maven Central."
Write-Host ''
if ($exists) {
    Write-Host "v$Version is already on GitHub. Open it, delete its old files and upload these instead:" -ForegroundColor Yellow
} else {
    Write-Host "Upload these files to the new release v$Version on GitHub:" -ForegroundColor Yellow
}
$upload | ForEach-Object { Write-Host "  $_" }
Write-Host ''
Write-Host 'Then tick "Set as the latest release" and publish. The clinic gets it the next time BSK is opened.' -ForegroundColor Yellow
Write-Host "  $page"
if ($Open) {
    Start-Process explorer.exe -ArgumentList "`"$ReleaseDir`""
    Start-Process $page
}
