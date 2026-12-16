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
$deadline = (Get-Date).AddMinutes(5)
$boot = ''
do {
    Start-Sleep -Seconds 2
    if ($emulator.HasExited) { throw 'The verification emulator exited during boot.' }
    if ((& $adb -s emulator-5554 get-state 2>$null) -eq 'device') {
        $boot = (& $adb -s emulator-5554 shell getprop sys.boot_completed | Out-String).Trim()
    }
} while ($boot -ne '1' -and (Get-Date) -lt $deadline)
if ($boot -ne '1') { throw 'Gardeno verification emulator did not finish booting.' }
& $adb -s emulator-5554 shell input keyevent KEYCODE_WAKEUP
& $adb -s emulator-5554 shell input keyevent KEYCODE_MENU
& $adb -s emulator-5554 install -r .\app\build\outputs\apk\debug\app-debug.apk
& $adb -s emulator-5554 shell am start -n io.github.wetwicky.gardeno/.MainActivity
```

The app is ready only when Doctor below confirms `MainActivity` is resumed and the UI hierarchy contains `Gardeno`, `Catalogue`, and `Ail`. The catalog is lazy-loaded, so `Tomates` may not be visible initially. The wiped emulator starts with an empty garden; bundled crop and frost/place data need no seed step. If any launch step fails, run Cleanup before retrying.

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
$deadline = (Get-Date).AddMinutes(2)
do {
    $appPid = (& $adb -s emulator-5554 shell pidof io.github.wetwicky.gardeno | Out-String).Trim()
    $activities = & $adb -s emulator-5554 shell dumpsys activity activities
    & $adb -s emulator-5554 shell uiautomator dump /sdcard/gardeno-window.xml
    & $adb -s emulator-5554 pull /sdcard/gardeno-window.xml (Join-Path $proofRoot 'doctor-window.xml')
    $window = if (Test-Path (Join-Path $proofRoot 'doctor-window.xml')) { Get-Content (Join-Path $proofRoot 'doctor-window.xml') -Raw } else { '' }
    if ($appPid -and ($activities -join "`n") -match 'topResumedActivity=.*io\.github\.wetwicky\.gardeno.*MainActivity' -and $window -match 'Gardeno' -and $window -match 'Catalogue' -and $window -match 'Ail') { break }
    Start-Sleep -Seconds 5
} while ((Get-Date) -lt $deadline)
if (-not $appPid -or ($activities -join "`n") -notmatch 'topResumedActivity=.*io\.github\.wetwicky\.gardeno.*MainActivity' -or $window -notmatch 'Gardeno' -or $window -notmatch 'Catalogue' -or $window -notmatch 'Ail') { throw 'Gardeno did not resume and render its usable Catalogue screen.' }
```

Gardeno has no authentication or app-owned network service to check. A missing, extra, or user-owned device is a hard stop; never point this workflow at the pilot phone or an emulator started by another run.

## Drive

Use the real `MainActivity` UI through the existing Android instrumentation tests. Stable Compose tags include `tab:catalogue`, `crop:tomatoes`, `tab:dates-de-gel`, `field:last-frost`, `field:first-frost`, `action:use-typed-dates`, `tab:calendrier`, `calendar:season`, and `bar:tomatoes:transplant`. Read the mapped feature recipe before choosing a journey.

The end-to-end garden path is the ordered `GardenProcessDeathTest` class. It selects tomatoes and garlic in the Catalogue, enters frost dates through the visible fields, opens the personalized calendar, and then verifies the saved garden after app-process death. Do not run only one method: the later methods depend on the earlier process-death steps.

Gradle's connected test task uninstalls the app afterwards, removing its saved data. Run it first to build and verify the test APK, then install both APKs and run each method in a separate instrumentation process to retain the garden for evidence.

```powershell
$env:ANDROID_SERIAL = 'emulator-5554'
.\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=io.github.wetwicky.gardeno.GardenProcessDeathTest' 2>&1 | Tee-Object -FilePath (Join-Path $proofRoot 'garden-process-death.log')
if ($LASTEXITCODE -ne 0) { throw 'GardenProcessDeathTest failed; retain its log and run Cleanup.' }
& $adb -s emulator-5554 install -r .\app\build\outputs\apk\debug\app-debug.apk
if ($LASTEXITCODE -ne 0) { throw 'App installation failed.' }
& $adb -s emulator-5554 install -r .\app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
if ($LASTEXITCODE -ne 0) { throw 'Test APK installation failed.' }
$class = 'io.github.wetwicky.gardeno.GardenProcessDeathTest'
$tests = @(
    'test1_aColdStartWithNoGardenFileOpensTheCatalogue',
    'test2_theGardenChosenOnTheScreensIsSaved',
    'test3_afterProcessDeathTheGardenOpensOnTheCalendrierUnchanged'
)
foreach ($test in $tests) {
    "Running $test in a separate instrumentation process" | Tee-Object -FilePath (Join-Path $proofRoot 'instrumentation-direct.log') -Append
    $output = & $adb -s emulator-5554 shell am instrument -w -e class "$class#$test" io.github.wetwicky.gardeno.test/androidx.test.runner.AndroidJUnitRunner 2>&1
    $output | Tee-Object -FilePath (Join-Path $proofRoot 'instrumentation-direct.log') -Append
    if ($LASTEXITCODE -ne 0 -or ($output -join "`n") -notmatch 'OK \(1 test\)') { throw "$test failed; run Cleanup." }
}
& $adb -s emulator-5554 shell am start -n io.github.wetwicky.gardeno/.MainActivity
$deadline = (Get-Date).AddMinutes(2)
do {
    & $adb -s emulator-5554 shell uiautomator dump /sdcard/gardeno-calendar.xml
    & $adb -s emulator-5554 pull /sdcard/gardeno-calendar.xml (Join-Path $proofRoot 'calendar-window.xml')
    $calendar = if (Test-Path (Join-Path $proofRoot 'calendar-window.xml')) { Get-Content (Join-Path $proofRoot 'calendar-window.xml') -Raw } else { '' }
    if ($calendar -match 'Saison' -and $calendar -match 'Ail' -and $calendar -match 'Tomates') { break }
    Start-Sleep -Seconds 5
} while ((Get-Date) -lt $deadline)
if ($calendar -notmatch 'Saison' -or $calendar -notmatch 'Ail' -or $calendar -notmatch 'Tomates') { throw 'The restored calendar did not render.' }
& $adb -s emulator-5554 shell screencap -p /sdcard/gardeno-calendar.png
& $adb -s emulator-5554 pull /sdcard/gardeno-calendar.png (Join-Path $proofRoot 'calendar.png')
if ($LASTEXITCODE -ne 0) { throw 'Calendar screenshot capture failed.' }
& $adb -s emulator-5554 shell run-as io.github.wetwicky.gardeno cat files/datastore/garden.json | Set-Content (Join-Path $proofRoot 'garden.json')
foreach ($value in @('tomatoes', 'garlic', '10-14')) {
    if (-not (Select-String -Path (Join-Path $proofRoot 'garden.json') -Pattern $value -SimpleMatch -Quiet)) { throw "The saved garden is missing $value." }
}
$results = Join-Path (Get-Location) 'app\build\outputs\androidTest-results\connected\debug'
if (Test-Path $results) { Copy-Item $results (Join-Path $proofRoot 'instrumentation-results') -Recurse -Force }
```

`CalendarSeasonTest` is the deterministic UI test for the separate next-season preview button; its exact command is in [that feature map](features/season-preview.md).

## Evidence

Keep the run's proof under `$proofRoot`, which resolves to `%LOCALAPPDATA%\Gardeno\verification\<runId>` and is outside Gradle's cleanable build directories. A proof includes both instrumentation logs and the Gradle XML results, `calendar.png` and `calendar-window.xml` showing the resulting screen, and `garden.json` showing the saved side effect. The test assertions verify actions; the logs alone do not record each click. Confirm the JSON contains the selected tomatoes/garlic and frost date `10-14`; the UI test also asserts the tomato transplant content description. Keep the emulator logs when diagnosing a failure.

Exercise the app through its visible screen and user controls; do not call ViewModel/service methods or treat a unit test as an end-to-end journey. The typed-date flow uses the app's real bundled data and app-private DataStore. No external service is mocked in this journey. `CalendarSeasonTest` uses a fixed clock and fixture garden solely to make the UI's year transition deterministic. If location permission, place search, or an untested entry point is not exercised, report it as unverified instead of inferring success.

## Cleanup

Only clean the disposable emulator started by this run. Preserve `$proofRoot` and all evidence. On Windows the launcher starts a separate QEMU child; stopping only the launcher can leave the AVD running. Verify the saved launcher and its QEMU child before stopping either process:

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
        $avdName = (& $adb -s emulator-5554 emu avd name 2>$null | Select-Object -First 1)
        if ($avdName -and $avdName.Trim() -eq 'gardeno-verify') {
            & $adb -s emulator-5554 shell am force-stop io.github.wetwicky.gardeno
            & $adb -s emulator-5554 shell pm clear io.github.wetwicky.gardeno
        }
        $qemuPath = Join-Path $sdk 'emulator\qemu\windows-x86_64\qemu-system-x86_64.exe'
        $children = @(Get-CimInstance Win32_Process -Filter "ParentProcessId=$emulatorPid" | Where-Object { $_.ExecutablePath -eq $qemuPath })
        foreach ($child in $children) {
            Stop-Process -Id $child.ProcessId
            Wait-Process -Id $child.ProcessId -Timeout 30 -ErrorAction SilentlyContinue
        }
        if (Get-Process -Id $emulatorPid -ErrorAction SilentlyContinue) {
            Stop-Process -Id $emulatorPid
            Wait-Process -Id $emulatorPid -Timeout 30 -ErrorAction SilentlyContinue
        }
    }
    Remove-Item $pidPath
}
$missingProof = @('calendar.png', 'calendar-window.xml', 'garden.json', 'garden-process-death.log', 'instrumentation-direct.log') | Where-Object { -not (Test-Path (Join-Path $proofRoot $_)) }
if ($missingProof) { throw "Evidence is missing after cleanup: $($missingProof -join ', ')" }
Write-Output "Evidence remains at $proofRoot."
```

If any build, doctor, or drive step fails, execute Cleanup before another attempt. Never use process-name termination, `pm clear`, or `-wipe-data` on a phone, shared emulator, or instance not started by this run. Verify `calendar.png` and the other proof files still exist after teardown.

## Helpers

No helper script is required. The commands above use PowerShell, Gradle, ADB, and the repository's existing instrumentation suite; keep `$runId`, `$proofRoot`, `$sdk`, and `$adb` in the same PowerShell session through Cleanup.
