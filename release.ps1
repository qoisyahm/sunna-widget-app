# Build SUNNA for Google Play.
#
#   powershell -ExecutionPolicy Bypass -File .\release.ps1
#
# First run: creates the upload key (sunna-upload.jks) and keystore.properties,
# asking you for a password. Both files stay out of git. BACK THEM UP (Google Drive,
# flash disk): without them you cannot publish updates.
# Every run: builds a signed AAB (for Play) and a signed APK (to install directly)
# and copies them to .\release-output\.

$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$props = Join-Path $PSScriptRoot 'keystore.properties'
$jks = Join-Path $PSScriptRoot 'sunna-upload.jks'

function Find-Keytool {
    $cmd = Get-Command keytool -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    foreach ($p in @("$env:JAVA_HOME\bin\keytool.exe", 'C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe')) {
        if (Test-Path $p) { return $p }
    }
    throw 'keytool not found. Install Android Studio or a JDK.'
}

if (-not (Test-Path $props)) {
    if (Test-Path $jks) { throw 'sunna-upload.jks exists but keystore.properties is missing. Recreate keystore.properties by hand (see RELEASE.md).' }
    Write-Host 'Membuat upload key baru.' -ForegroundColor Cyan
    $s1 = Read-Host 'Password kunci (min. 6 karakter)' -AsSecureString
    $s2 = Read-Host 'Ulangi password' -AsSecureString
    $p1 = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s1))
    $p2 = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s2))
    if ($p1 -ne $p2) { throw 'Password tidak sama.' }
    if ($p1.Length -lt 6) { throw 'Password minimal 6 karakter.' }
    $name = Read-Host 'Nama kamu (untuk sertifikat)'
    & (Find-Keytool) -genkeypair -v -keystore $jks -alias upload -keyalg RSA -keysize 4096 -validity 10000 `
        -storepass $p1 -keypass $p1 -dname "CN=$name, O=SUNNA, C=ID"
    if ($LASTEXITCODE -ne 0) { throw 'keytool gagal.' }
    # Backslashes and colons would need escaping in .properties; the file sits next to this script.
    @(
        'storeFile=sunna-upload.jks'
        "storePassword=$p1"
        'keyAlias=upload'
        "keyPassword=$p1"
    ) | Set-Content -Encoding ascii $props
    Write-Host 'Upload key dibuat. BACKUP sunna-upload.jks dan keystore.properties sekarang.' -ForegroundColor Yellow
}

Write-Host 'Build rilis...' -ForegroundColor Cyan
& .\gradlew.bat :app:bundleRelease :app:assembleRelease
if ($LASTEXITCODE -ne 0) { throw 'Build gagal.' }

$out = Join-Path $PSScriptRoot 'release-output'
New-Item -ItemType Directory -Force $out | Out-Null
$ver = (Select-String -Path 'app\build.gradle.kts' -Pattern 'versionName = "([^"]+)"').Matches[0].Groups[1].Value
Copy-Item 'app\build\outputs\bundle\release\app-release.aab' "$out\sunna-$ver.aab" -Force
Copy-Item 'app\build\outputs\apk\release\app-release.apk' "$out\sunna-$ver.apk" -Force
Copy-Item 'app\build\outputs\mapping\release\mapping.txt' "$out\mapping-$ver.txt" -Force
Write-Host "Selesai. File ada di $out" -ForegroundColor Green
Get-ChildItem $out | Format-Table Name, Length
