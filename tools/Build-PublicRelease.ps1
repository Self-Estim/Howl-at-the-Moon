#requires -Version 7.0
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$OutputDirectory,
    [string]$AndroidSdk = $env:ANDROID_HOME,
    [string]$BuildToolsVersion = '36.0.0',
    [string]$KeyStore = $env:MOON_KEYSTORE_PATH,
    [string]$KeyAlias = $env:MOON_KEY_ALIAS,
    [string]$ExpectedCertificateSha256 = '221a9c9d4e5af0e36c22a278310cebb57da553e9e5e74afaa95ad053ee9591e1',
    [switch]$SkipBuild,
    [switch]$Offline
)
$ErrorActionPreference = 'Stop'
if (!$KeyStore -or !$KeyAlias -or !$env:MOON_KEYSTORE_PASSWORD -or !$env:MOON_KEY_PASSWORD) {
    throw 'Supply the private keystore/alias and MOON_KEYSTORE_PASSWORD / MOON_KEY_PASSWORD environment variables. Never commit them.'
}
if ($ExpectedCertificateSha256 -notmatch '^[0-9a-fA-F]{64}$') { throw 'Expected a SHA-256 certificate fingerprint.' }
$project = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$buildTools = Join-Path $AndroidSdk ('build-tools/' + $BuildToolsVersion)
$aapt = Join-Path $buildTools 'aapt.exe'
$signer = Join-Path $buildTools 'apksigner.bat'
$align = Join-Path $buildTools 'zipalign.exe'
foreach ($tool in @($aapt,$signer,$align,$KeyStore)) { if (!(Test-Path -LiteralPath $tool -PathType Leaf)) { throw "Missing required file: $tool" } }
if (!$SkipBuild) {
    $arguments = @(':app:assembleRelease',':wear:assembleRelease','--no-daemon','--max-workers=1','--no-watch-fs','-Pkotlin.compiler.execution.strategy=in-process')
    if ($Offline) { $arguments += '--offline' }
    Push-Location $project
    try { & (Join-Path $project 'gradlew.bat') @arguments; if ($LASTEXITCODE -ne 0) { throw 'Release build failed.' } }
    finally { Pop-Location }
}
$tempRoot = [IO.Path]::GetFullPath([IO.Path]::GetTempPath())
$stage = Join-Path $tempRoot ('moon-release-' + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $stage | Out-Null
try {
    $signed = @{}
    $versions = @{}
    foreach ($role in @('phone','watch')) {
        $module = if ($role -eq 'phone') { 'app' } else { 'wear' }
        $unsigned = Join-Path $project "$module/build/outputs/apk/release/$module-release-unsigned.apk"
        $aligned = Join-Path $stage "$role-aligned.apk"
        $target = Join-Path $stage "$role-signed.apk"
        & $align -f -P 16 4 $unsigned $aligned
        if ($LASTEXITCODE -ne 0) { throw "$role APK alignment failed." }
        & $signer sign --ks $KeyStore --ks-key-alias $KeyAlias --ks-pass env:MOON_KEYSTORE_PASSWORD --key-pass env:MOON_KEY_PASSWORD --out $target $aligned
        if ($LASTEXITCODE -ne 0) { throw "$role signing failed." }
        $certificate = @(& $signer verify --print-certs $target)
        if ($LASTEXITCODE -ne 0 -or ($certificate -join "`n") -notmatch ('certificate SHA-256 digest: ' + $ExpectedCertificateSha256)) {
            throw "$role certificate does not match the intended update key."
        }
        $metadata = @(& $aapt dump badging $target) -join "`n"
        if ($LASTEXITCODE -ne 0 -or $metadata -notmatch "^package: name='com.selfestim.howlatthemoon' versionCode='[0-9]+' versionName='([A-Za-z0-9._-]+)'") {
            throw "$role application identity/version mismatch."
        }
        $versions[$role] = $Matches[1]
        if ($metadata -match '(?m)^application-debuggable') { throw 'Public release APKs must not be debuggable.' }
        $signed[$role] = $target
    }
    & (Join-Path $PSScriptRoot 'Test-WearCapability.ps1') -Apk $signed.phone -Aapt2Path (Join-Path $buildTools 'aapt2.exe')
    & (Join-Path $PSScriptRoot 'Build-ControllerPackage.ps1') -PhoneApk $signed.phone -WatchApk $signed.watch -OutputDirectory $OutputDirectory -AaptPath $aapt -ApkSignerPath $signer -PhoneFileName "Howl-at-the-Moon-phone-$($versions.phone).apk" -WatchFileName "Howl-at-the-Moon-watch-$($versions.watch).apk"
    if ($LASTEXITCODE -ne 0) { throw 'Package verification failed.' }
    Copy-Item -LiteralPath (Join-Path $project 'license.md') -Destination (Join-Path $OutputDirectory 'LICENSE.txt')
    Copy-Item -LiteralPath (Join-Path $project 'docs/release-notes-moon.3.md') -Destination (Join-Path $OutputDirectory 'Release-notes.md')
    Copy-Item -LiteralPath (Join-Path $project 'docs/testing-moon.3.md') -Destination (Join-Path $OutputDirectory 'Testing-checklist.md')
    Write-Output 'Prepared signed, non-debuggable Moon APKs and the verified installation package.'
} finally {
    $resolved = [IO.Path]::GetFullPath($stage)
    if (!$resolved.StartsWith($tempRoot,[StringComparison]::OrdinalIgnoreCase) -or
        [IO.Path]::GetFileName($resolved) -notmatch '^moon-release-[0-9a-f]{32}$') { throw 'Unexpected temporary signing directory.' }
    Remove-Item -LiteralPath $resolved -Recurse -Force
}
