# Local verification setup

This optional setup is for contributors who want to run Gardeno's Android instrumentation tests or use the [verification skill](../.agents/skills/verify-gardeno/SKILL.md). It uses a dedicated Pixel 6 API 36 emulator because the process-death test deletes and rewrites `garden.json`; never run that test on the pilot phone.

## Requirements

- JDK 21. The app and tests target Java 17 bytecode, but Gradle requires JDK 21.
- Android SDK command-line tools, platform-tools, emulator, Android 37.2 platform, Build Tools 36.0.0, and the API 36 Google APIs x86_64 system image.
- Hardware acceleration enabled for the emulator.

The commands below use Windows PowerShell and the default SDK location. On other platforms, install the same SDK packages with Android CLI or Android Studio SDK Manager and create an equivalent dedicated AVD.

## Install JDK 21

On Windows, install an approved JDK 21 distribution; for example:

```powershell
winget install --id EclipseAdoptium.Temurin.21.JDK --exact
```

Set `JAVA_HOME` to the installed JDK 21 and add its `bin` directory to `PATH` in the terminal used for Gradle. Confirm `java -version` reports 21 before continuing.

## Install Android command-line tools and SDK packages

If Android command-line tools are not already installed, download the official [Windows command-line tools ZIP](https://dl.google.com/android/repository/commandlinetools-win_latest.zip). Extract its `cmdline-tools` contents into `%LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest` so that `bin\android.exe` is present.

Install the SDK packages used by the app and verification emulator:

```powershell
$sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
& "$sdk\cmdline-tools\latest\bin\android.exe" "--sdk=$sdk" sdk install platform-tools emulator platforms/android-37.2 build-tools/36.0.0 system-images/android-36/google_apis/x86_64
```

Accept the Android SDK terms if prompted. Android CLI is the current package manager; use `android sdk install` rather than the deprecated `sdkmanager` command.

## Create the dedicated emulator

Create the `gardeno-verify` AVD once. Do not force-recreate an existing AVD; check that it is the disposable Gardeno device before using it.

```powershell
& "$sdk\cmdline-tools\latest\bin\avdmanager.bat" create avd -n gardeno-verify -k 'system-images;android-36;google_apis;x86_64' -d pixel_6
```

Confirm it appears in `avdmanager.bat list avd`. The verification skill starts this AVD with a clean data image for each run. For the Gradle Managed Device command, `pixel6Api36DebugAndroidTest`, Gradle downloads its configured API 36 ATD image on first use.

## Run verification

From the repository root, run `./gradlew check` for the regular test suite. For the disposable emulator workflows and proof capture, follow the [verification skill](../.agents/skills/verify-gardeno/SKILL.md); its feature map describes the supported user journeys.
