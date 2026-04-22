# BotForge Runner — Android Source

A real, buildable Android app source. Builds an APK that uses an Android **Accessibility Service** to perform taps and swipes on your phone, driven by the BotForge backend.

## Build it without installing Android Studio (recommended)

1. Create a new GitHub repo (private or public).
2. Drop these files into the repo (drag the unzipped folder onto github.com or push from your machine).
3. In the repo, click **<> Code → Open with → github.dev** (or press `.`) to edit in the browser.
4. Open `app/build.gradle.kts` and replace `https://YOUR-BOTFORGE-HOST/api` with your BotForge API base URL (the `.replit.app/api` URL after you publish, or your custom domain).
5. Commit. The included **GitHub Actions** workflow (`.github/workflows/build-apk.yml`) builds the APK automatically.
6. When the action finishes, open the run → **Artifacts** → download `botforge-runner-apk` → install the `.apk` on your phone (enable "Install unknown apps" first).
7. Open the **BotForge Runner** app, paste your API URL + bot ID, save, then tap **Open Accessibility Settings** and enable BotForge Automation.

## Build locally with Android Studio

1. `File → Open` this folder in Android Studio Hedgehog or newer.
2. Let Gradle sync.
3. Edit `DEFAULT_API_BASE` in `app/build.gradle.kts`.
4. `Build → Build Bundle(s) / APK(s) → Build APK(s)`.

## What the APK does

- Polls `GET {API_BASE}/tasks` every 15s.
- For any queued task whose `parameters.actions[]` contains entries with normalized `x`, `y` (0..1) and an `action` of `tap` / `swipe` / `wait`, it dispatches a real touch gesture using `AccessibilityService.dispatchGesture(...)`.
- The screen-analysis endpoint `/ai/analyze-screenshot` already returns coordinates in the same 0..1 format, so AI-suggested actions can be queued straight into a task and the runner will execute them.

## Why this isn't shipped pre-built

A signed Android APK with the `BIND_ACCESSIBILITY_SERVICE` permission has to be built and signed by you (or your organization), and Play Store policies disallow bot apps. Building it from your own GitHub account keeps the signing key, package name, and source under your control.
