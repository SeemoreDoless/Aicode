# AiCode — Build Guide (Phase 1 MVP)

## Fastest Path: Build the APK via GitHub Actions (No Local SDK Needed)

1. Unzip `AiCode-Phase1.zip` and push it to a new GitHub repo.
2. Open the **Actions** tab on GitHub — the **Build Debug APK** workflow runs automatically.
3. Download `AiCode-Phase1-debug-apk` from the workflow artifacts, unzip it, and install `app-debug.apk` on your Samsung phone.

## Local Build (Linux / Android Studio)

1. Unzip `AiCode-Phase1.zip`.
2. Ensure JDK 17 and Android SDK 34 (`ANDROID_HOME`) are installed.
3. Run:
   ```bash
   gradle assembleDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
   (Or open the unzipped folder directly in Android Studio and click Run.)

## Verification Checklist

- [ ] App installs on Samsung
- [ ] Add endpoint + model -> force-close -> reopen -> both persist
- [ ] Open folder via SAF -> open file -> edit -> Save -> close -> reopen shows saved content
- [ ] Send prompt with `reasoning_content` channel -> amber block appears while streaming, auto-collapses to "▸ Thought" when answer text begins, no `<think>` tags in answer, no 400 errors
- [ ] Stop button cancels mid-stream and finalizes the partial message
- [ ] Command palette icon in top bar opens, searching files and models works
- [ ] Toast messages appear (Snackbar) for save confirmations and HTTP errors
- [ ] Keyboard doesn't cover the composer (`imePadding` + `adjustResize`)
