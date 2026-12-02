# EyeBreak20 Android (cloud-build starter)

## What it does
- Monitors foreground app activity using Android Usage Access.
- Accumulates active screen-use time in 5-second checks.
- Shows a full-screen 20-second eye-rest overlay after 20 minutes.
- Pauses accumulation while the screen is off.
- Runs as a foreground service while monitoring is enabled.

## Build without Android Studio
1. Create a GitHub repository and upload the contents of this folder (not the outer folder itself).
2. Open the repository's **Actions** tab.
3. Select **Build EyeBreak20 APK** and click **Run workflow** (or push to `main`).
4. When the workflow finishes, open the run and download the `EyeBreak20-debug-apk` artifact.
5. Extract the downloaded artifact to get `app-debug.apk`.

## Install and first-run setup
1. Transfer `app-debug.apk` to the Android phone and install it.
2. Open EyeBreak20.
3. Grant **Usage access** to EyeBreak20 in Android Settings.
4. Grant **Display over other apps** permission.
5. Return to EyeBreak20 and tap **Start EyeBreak20**.

Android may show additional confirmation prompts depending on the phone manufacturer and Android version. Some manufacturers aggressively stop background services; if monitoring stops, allow EyeBreak20 to run unrestricted in the phone's battery settings.

## Notes
- This is a first working starter build, not yet device-tested. It needs a cloud build and a real-phone test.
- Active usage is estimated from Android's foreground-activity usage events and checked every five seconds; behavior can vary by Android version and manufacturer.
- The app does not use root access.
