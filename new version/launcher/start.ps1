# Kaname Strike - startet den Launcher. Kein Node.js und kein npm noetig.
# Nur ASCII-Zeichen verwenden, damit jede PowerShell-Version die Datei lesen kann.
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

# Deutsch auf deutschem Windows, sonst Englisch
$german = (Get-UICulture).TwoLetterISOLanguageName -eq 'de'
function T($de, $en) { if ($german) { $de } else { $en } }

$version = '37.10.3'
$sha256  = 'af69b8a4326432a8bf655eb23f808dcff02bcb2555cac9667e72e943f53542e4'
$name    = "electron-v$version-win32-x64.zip"
$urls    = @(
  "https://github.com/electron/electron/releases/download/v$version/$name",
  "https://npmmirror.com/mirrors/electron/$version/$name"
)

$base = Join-Path $env:LOCALAPPDATA 'KanameStrike'
$dir  = Join-Path $base "electron-$version"
$exe  = Join-Path $dir 'electron.exe'
$done = Join-Path $dir 'fertig.txt'
$zip  = Join-Path $base $name

try {
  Write-Host ''
  Write-Host '  KANAME STRIKE - Minecraft 1.8.9' -ForegroundColor Red
  Write-Host ''

  # Launcher-Dateien suchen: zuerst hier, dann in Unterordnern, dann eine Ebene hoeher.
  $need = @('main.js', 'preload.js', 'package.json', 'mods.json', 'forge-version.json', 'lib/core.js', 'lib/auth.js', 'lib/online.js', 'renderer/index.html', 'renderer/lang.js', 'client/kaname-client.txt', 'client/network.json')
  function Get-Missing($folder) { @($need | Where-Object { -not (Test-Path -LiteralPath (Join-Path $folder $_)) }) }
  $places = @($PSScriptRoot)
  $places += @(Get-ChildItem -LiteralPath $PSScriptRoot -Directory -Recurse -Depth 2 -ErrorAction SilentlyContinue | Where-Object { $_.FullName -notmatch 'node_modules' } | ForEach-Object { $_.FullName })
  $parent = Split-Path -Parent $PSScriptRoot
  if ($parent) { $places += $parent; $places += (Join-Path $parent 'launcher') }
  $app = $places | Where-Object { (Get-Missing $_).Count -eq 0 } | Select-Object -First 1
  $home2 = Join-Path $base 'app'

  if ($app) {
    # Feste Kopie anlegen. So startet der Launcher auch dann noch, wenn der Download-Ordner geloescht wird.
    try {
      $new = Join-Path $base 'app-neu'
      if (Test-Path -LiteralPath $new) { Remove-Item -LiteralPath $new -Recurse -Force }
      New-Item -ItemType Directory -Force -Path $new | Out-Null
      foreach ($item in @('main.js', 'preload.js', 'package.json', 'mods.json', 'forge-version.json', 'LIES-MICH.txt', 'START-HIER.bat', 'start.ps1', 'lib', 'renderer', 'client')) {
        $from = Join-Path $app $item
        if (Test-Path -LiteralPath $from) { Copy-Item -LiteralPath $from -Destination $new -Recurse -Force }
      }
      try { Get-ChildItem -LiteralPath $new -Recurse -File | Unblock-File } catch { }
      if ((Get-Missing $new).Count -eq 0) {
        if (Test-Path -LiteralPath $home2) { Remove-Item -LiteralPath $home2 -Recurse -Force }
        Move-Item -LiteralPath $new -Destination $home2
        $app = $home2
      }
    } catch {
      Write-Host "  Hinweis: Start direkt aus dem Ordner ($($_.Exception.Message))"
    }
  } elseif ((Get-Missing $home2).Count -eq 0) {
    Write-Host (T '  In diesem Ordner fehlen Dateien. Die installierte Version wird gestartet.' '  Files are missing in this folder. Starting the installed version.')
    $app = $home2
  } else {
    $list = (Get-Missing $PSScriptRoot | Select-Object -First 4) -join ', '
throw (T "In diesem Ordner fehlen Launcher-Dateien: $list`n  Ordner: $PSScriptRoot`n  Lade die ZIP bitte neu und entpacke sie in einen leeren Ordner. Falls es wieder passiert, hat der Virenscanner Dateien entfernt." "Launcher files are missing in this folder: $list`n  Folder: $PSScriptRoot`n  Please download the ZIP again and extract it into an empty folder. If it happens again, your antivirus removed files.")
  }

  if (-not ((Test-Path -LiteralPath $exe) -and (Test-Path -LiteralPath $done))) {
    New-Item -ItemType Directory -Force -Path $base | Out-Null
    $ok = $false
    foreach ($url in $urls) {
      Write-Host (T '  Einmaliger Download (ca. 130 MB). Bitte Fenster offen lassen ...' '  One-time download (about 130 MB). Please keep this window open ...')
      try {
        & curl.exe -L --fail --retry 3 --progress-bar -o $zip $url
        if ($LASTEXITCODE -ne 0) { throw "curl Code $LASTEXITCODE" }
      } catch {
        Write-Host (T '  Zweiter Download-Weg wird versucht ...' '  Trying a second download source ...')
        try { Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $zip } catch { continue }
      }
      if ((Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash -eq $sha256) { $ok = $true; break }
      Write-Host (T '  Datei war beschaedigt, naechste Quelle ...' '  The file was damaged, trying the next source ...')
    }
    if (-not $ok) { throw (T 'Download fehlgeschlagen. Bitte Internet und Virenscanner pruefen.' 'Download failed. Please check your internet and antivirus.') }

    Write-Host (T '  Wird entpackt ...' '  Unpacking ...')
    if (Test-Path -LiteralPath $dir) { Remove-Item -LiteralPath $dir -Recurse -Force }
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    [IO.Compression.ZipFile]::ExtractToDirectory($zip, $dir)
    if (-not (Test-Path -LiteralPath $exe)) { throw (T 'electron.exe fehlt. Der Virenscanner hat sie eventuell entfernt.' 'electron.exe is missing. Your antivirus may have removed it.') }
    Set-Content -LiteralPath $done -Value $version
    Remove-Item -LiteralPath $zip -Force
  }

  Write-Host (T '  Launcher wird geoeffnet ...' '  Opening the launcher ...') -ForegroundColor Green
  Remove-Item Env:ELECTRON_RUN_AS_NODE -ErrorAction SilentlyContinue
  $p = Start-Process -FilePath $exe -ArgumentList ('"' + $app + '"') -PassThru
  Start-Sleep -Seconds 3
  if ($p.HasExited -and $p.ExitCode -ne 0) {
    Write-Host (T '  Zweiter Versuch ohne Grafikbeschleunigung ...' '  Second try without graphics acceleration ...')
    $p = Start-Process -FilePath $exe -ArgumentList ('"' + $app + '" --disable-gpu') -PassThru
    Start-Sleep -Seconds 4
    if ($p.HasExited -and $p.ExitCode -ne 0) { throw "Der Launcher wurde sofort beendet (Code $($p.ExitCode))." }
  }
  exit 0
} catch {
  Write-Host ''
  Write-Host "  FEHLER / ERROR: $($_.Exception.Message)" -ForegroundColor Red
  Write-Host (T '  Mach bitte einen Screenshot von diesem Fenster.' '  Please take a screenshot of this window.')
  Write-Host ''
  exit 1
}
