---
name: verify-gardeno
description: "Verify Gardeno's native Android UI and the gardener's crop, frost-date, and calendar journeys on an isolated emulator; use when checking user-visible app behavior or capturing end-to-end proof."
---

# Verify Gardeno

Gardeno is a native Android app built with Kotlin and Jetpack Compose. Its user surface is the app screens in French; it has no server, login, or `INTERNET` permission. Start with [the feature map](features/README.md) and use only a dedicated emulator created for this run.

## Launch

Use Windows PowerShell from the repository root. Install JDK 21, the Android SDK packages, and the dedicated Pixel 6 API 36 AVD by following [Local verification setup](../../../docs/verification-setup.md). Set `JAVA_HOME` to JDK 21 and `ANDROID_HOME`/`ANDROID_SDK_ROOT` to the SDK root; confirm `java -version` reports 21 and that `platform-tools\adb.exe` and `emulator\emulator.exe` exist under the SDK.

For each run, first ensure `adb devices -l` does not show `emulator-5554` or any other connected device. Build the debug APK, create a durable proof directory, then launch the disposable AVD with a clean data image:

```powershell
.\gradlew.bat assembleDebug
$runId = Get-Date -Format 'yyyyMMdd-HHmmss'
$proofRoot = Join-Path $env:LOCALAPPDATA "Gardeno\verification\$runId"
New-Item -ItemType Directory -Path $proofRoot -Force | Out-Null
$sdk = $env:ANDROID_HOME
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$emulator = Start-Process -FilePath (Join-Path $sdk 'emulator\emulator.exe') -ArgumentList @('-avd', 'gardeno-verify', '-wipe-data', '-no-snapshot-load', '-no-snapshot-save', '-port', '5554') -PassThru -RedirectStandardOutput (Join-Path $proofRoot 'emulator.stdout.log') -RedirectStandardError (Join-Path $proofRoot 'emulator.stderr.log')
$emulator.Id | Set-Content (Join-Path $proofRoot 'emulator.pid')
& $adb -s emulator-5554 wait-for-device
$deadline = (Get-Date).AddMinutes(3)
do {
    Start-Sleep -Seconds 2
    $boot = (& $adb -s emulator-5554 shell getprop sys.boot_completed).Trim()
} while ($boot -ne '1' -and (Get-Date) -lt $deadline)
if ($boot -ne '1') { throw 'Gardeno verification emulator did not finish booting.' }
& $adb -s emulator-5554 install -r .\app\build\outputs\apk\debug\app-debug.apk
& $adb -s emulator-5554 shell am start -n io.github.wetwicky.gardeno/.MainActivity
```

The app is ready only when Doctor below confirms `MainActivity` is resumed and the UI hierarchy contains `Gardeno`, `Catalogue`, and `Tomates`. The wiped emulator starts with an empty garden; bundled crop and frost/place data need no seed step. If any launch step fails, run Cleanup before retrying.

## Doctor

Run this read-only check before driving whenever the instance looks unhealthy. It verifies the PID saved at launch is still the emulator executable, the only connected device is the run's emulator, Android API 36 is ready, the installed `versionName` matches `version.txt`, and the Gardeno activity and first screen are usable:

```powershell
$sdk = $env:ANDROID_HOME
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$devices = & $adb devices
if (($devices | Select-String '^emulator-5554\s+device$').Count -ne 1 -or ($devices | Select-String '^\S+\s+device$').Count -ne 1) { throw 'Expected only the verification emulator emulator-5554.' }
$proofRoot = Join-Path $env:LOCALAPPDATA "Gardeno\verification\$runId"
$emulatorPid = [int](Get-Content (Join-Path $proofRoot 'emulator.pid'))
$process = Get-CimInstance Win32_Process -Filter "ProcessId=$emulatorPid"
if (-not $process -or $process.ExecutablePath -ne (Join-Path $sdk 'emulator\emulator.exe')) { throw 'The verification emulator process is not the process started by this run.' }
if ((& $adb -s emulator-5554 get-state).Trim() -ne 'device' -or (& $adb -s emulator-5554 shell getprop ro.build.version.sdk).Trim() -ne '36') { throw 'The verification emulator is not ready on API 36.' }
$expectedVersion = (Get-Content .\version.txt -Raw).Trim()
$packageInfo = & $adb -s emulator-5554 shell dumpsys package io.github.wetwicky.gardeno
if (($packageInfo -join "`n") -notmatch "versionName=$([regex]::Escape($expectedVersion))") { throw "Installed Gardeno version does not match $expectedVersion." }
if ((& $adb -s emulator-5554 shell pidof io.github.wetwicky.gardeno).Trim() -eq '') { throw 'Gardeno is not running.' }
$activities = & $adb -s emulator-5554 shell dumpsys activity activities
if (($activities -join "`n") -notmatch 'io\.github\.wetwicky\.gardeno.*MainActivity') { throw 'Gardeno MainActivity is not the resumed app.' }
& $adb -s emulator-5554 shell uiautomator dump /sdcard/gardeno-window.xml
& $adb -s emulator-5554 pull /sdcard/gardeno-window.xml (Join-Path $proofRoot 'doctor-window.xml')
$window = Get-Content (Join-Path $proofRoot 'doctor-window.xml') -Raw
if ($window -notmatch 'Gardeno' -or $window -notmatch 'Catalogue' -or $window -notmatch 'Tomates') { throw 'Gardeno did not render its usable Catalogue screen.' }
```

Gardeno has no authentication or app-owned network service to check. A missing, extra, or user-owned device is a hard stop; never point this workflow at the pilot phone or an emulator started by another run.

## Drive

Use the real `MainActivity` UI through the existing Android instrumentation tests. Stable Compose tags include `tab:catalogue`, `crop:tomatoes`, `tab:dates-de-gel`, `field:last-frost`, `field:first-frost`, `action:use-typed-dates`, `tab:calendrier`, `calendar:season`, and `bar:tomatoes:transplant`. Read the mapped feature recipe before choosing a journey.

The end-to-end garden path is the ordered `GardenProcessDeathTest` class. It selects tomatoes and garlic in the Catalogue, enters frost dates through the visible fields, opens the personalized calendar, and then verifies the saved garden after app-process death. Do not run only one method: the later methods depend on the earlier process-death steps.

```powershell
$env:ANDROID_SERIAL = 'emulator-5554'
.\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=io.github.wetwicky.gardeno.GardenProcessDeathTest' 2>&1 | Tee-Object -FilePath (Join-Path $proofRoot 'garden-process-death.log')
if ($LASTEXITCODE -ne 0) { throw 'GardenProcessDeathTest failed; retain its log and run Cleanup.' }
& $adb -s emulator-5554 shell am start -n io.github.wetwicky.gardeno/.MainActivity
Start-Sleep -Seconds 3
& $adb -s emulator-5554 shell screencap -p /sdcard/gardeno-calendar.png
& $adb -s emulator-5554 pull /sdcard/gardeno-calendar.png (Join-Path $proofRoot 'calendar.png')
& $adb -s emulator-5554 shell uiautomator dump /sdcard/gardeno-calendar.xml
& $adb -s emulator-5554 pull /sdcard/gardeno-calendar.xml (Join-Path $proofRoot 'calendar-window.xml')
& $adb -s emulator-5554 shell run-as io.github.wetwicky.gardeno cat files/datastore/garden.json | Set-Content (Join-Path $proofRoot 'garden.json')
if (-not (Select-String -Path (Join-Path $proofRoot 'garden.json') -Pattern '"10-14"' -Quiet)) { throw 'The saved garden does not contain the test first-frost date.' }
$results = Join-Path (Get-Location) 'app\build\outputs\androidTest-results\connected\debug'
if (Test-Path $results) { Copy-Item $results (Join-Path $proofRoot 'instrumentation-results') -Recurse -Force }
```

`CalendarSeasonTest` is the deterministic UI test for the separate next-season preview button; its exact command is in [that feature map](features/season-preview.md).

## Evidence

Keep the run's proof under `$proofRoot`, which resolves to `%LOCALAPPDATA%\Gardeno\verification\<runId>` and is outside Gradle's cleanable build directories. A proof includes the instrumentation log showing the actions and assertions, `calendar.png` and `calendar-window.xml` showing the resulting screen, and `garden.json` showing the saved side effect. Confirm the JSON contains the selected tomatoes/garlic and frost date `10-14`; the UI test also asserts the tomato transplant content description. Keep the emulator logs when diagnosing a failure.

Exercise the app through its visible screen and user controls; do not call ViewModel/service methods or treat a unit test as an end-to-end journey. The typed-date flow uses the app's real bundled data and app-private DataStore. No external service is mocked in this journey. `CalendarSeasonTest` uses a fixed clock and fixture garden solely to make the UI's year transition deterministic. If location permission, place search, or an untested entry point is not exercised, report it as unverified instead of inferring success.

## Cleanup

Only clean the disposable emulator started by this run. Preserve `$proofRoot` and all evidence. First clear the app data on `emulator-5554`, then verify the saved PID still belongs to the Android SDK's `emulator.exe` before stopping that exact process:

```powershell
$sdk = $env:ANDROID_HOME
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$proofRoot = Join-Path $env:LOCALAPPDATA "Gardeno\verification\$runId"
$pidPath = Join-Path $proofRoot 'emulator.pid'
if (Test-Path $pidPath) {
    $emulatorPid = [int](Get-Content $pidPath)
    $process = Get-CimInstance Win32_Process -Filter "ProcessId=$emulatorPid"
    if ($process -and $process.ExecutablePath -ne (Join-Path $sdk 'emulator\emulator.exe')) { throw 'The saved PID no longer belongs to this verification emulator; leave it untouched.' }
    if ($process) {
        if ((& $adb -s emulator-5554 get-state 2>$null) -eq 'device') {
            & $adb -s emulator-5554 shell am force-stop io.github.wetwicky.gardeno
            & $adb -s emulator-5554 shell pm clear io.github.wetwicky.gardeno
        }
        Stop-Process -Id $emulatorPid
        Wait-Process -Id $emulatorPid -Timeout 30 -ErrorAction SilentlyContinue
    }
    Remove-Item $pidPath
}
$missingProof = @('calendar.png', 'calendar-window.xml', 'garden.json', 'garden-process-death.log') | Where-Object { -not (Test-Path (Join-Path $proofRoot $_)) }
if ($missingProof) { throw "Evidence is missing after cleanup: $($missingProof -join ', ')" }
Write-Output "Evidence remains at $proofRoot."
```

If any build, doctor, or drive step fails, execute Cleanup before another attempt. Never use process-name termination, `pm clear`, or `-wipe-data` on a phone, shared emulator, or instance not started by this run. Verify `calendar.png` and the other proof files still exist after teardown.

## Helpers

No helper script is required. The commands above use PowerShell, Gradle, ADB, and the repository's existing instrumentation suite; keep `$runId`, `$proofRoot`, `$sdk`, and `$adb` in the same PowerShell session through Cleanup.
