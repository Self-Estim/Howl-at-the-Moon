param(
    [Parameter(Mandatory)][string]$Apk,
    [Parameter(Mandatory)][string]$Aapt2Path
)
$ErrorActionPreference = 'Stop'
$resources = @(& $Aapt2Path dump resources $Apk) -join "`n"
if ($LASTEXITCODE -ne 0) { throw 'Cannot inspect final phone APK resources.' }
$entry = [regex]::Match($resources, '(?ms)^\s*resource 0x[0-9a-f]+ array/android_wear_capabilities\s*\r?\n(?<body>.*?)(?=^\s*(?:resource |type )|\z)')
if (!$entry.Success -or $entry.Groups['body'].Value -notmatch '"control_host_v1"') {
    throw 'Phone APK is missing the Wear OS discovery array/value. Refusing to package a phone the watch cannot discover.'
}
Write-Output 'Final phone APK advertises control_host_v1 through android_wear_capabilities.'
