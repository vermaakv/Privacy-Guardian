# Privacy Guardian

An Android app that shows ordinary people what their apps **can** access, and warns them about risky
apps, in English and Hindi. Everything is worked out on the phone; internet is used only for the opt-in password leak check (off by default).

## What version 1.0 does
- Exposure score (0 to 100) for the phone and for every app, with how it is worked out.
- Every permission group, like Android's own "App permissions" screen, with Allowed / Not allowed.
- Special access: Accessibility, notification access, device admin, display over apps, install apps.
- Danger alerts for fraud-style combinations (SMS/OTP reading, Accessibility, apps from outside a store).
- "Not from an app store" warning, with the app that started the install where Android tells us.
- Tracking kits found inside each app's code (offline).
- Allowed but not used for 30 days (needs Usage access, optional).
- Alerts: new risky app, update that adds access, weekly summary.
- Fix list and "Change permissions" buttons that open Android's own settings (only the user can change
  another app's permissions on Android).
- PDF report and a WhatsApp picture, simple mode with bigger text and read-aloud, help (1930).

## What it cannot know
Whether an app actually used a permission or what it sent. A permission means "allowed", not "used".

## Build
GitHub Actions builds the APK on every push and pull request (`.github/workflows/build.yml`).
Merging `dev` into `main` publishes a release: download
`https://github.com/vermaakv/privacy-guardian/releases/latest/download/PrivacyGuardian.apk`.

## Google Play (later)
`QUERY_ALL_PACKAGES` needs Google's approval through the Play Console declaration form, and the
store listing needs a privacy policy. See the review page linked in CHANGELOG.md.
