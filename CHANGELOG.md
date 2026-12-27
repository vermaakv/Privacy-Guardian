# Changelog

## 1.4.1 (27 Dec 2026)
- Fix: the ☰ side menu now scrolls, so the last items (Danger alerts, Settings and others) can be reached.

## 1.4 (27 Dec 2026) — dark look, phone safety rating, scam checks
- New look: dark theme everywhere (Ashok's choice), MobiArmour-style Home header with two rings:
  Exposure score and **Phone safety "X of 6"** (same six checks as Secure your phone), and a big
  **Secure your phone** button. Quick tiles are now 3 per row: 9 tools.
- New: **Message scam check**. Paste an SMS or WhatsApp message; the phone looks for OTP / PIN asks,
  KYC / account-block threats, power-cut threats, "digital arrest", prizes, parcels, job tasks, refunds,
  screen-sharing apps and pressure words (English and Hindi), and checks every link in it. No SMS permission.
- New: **UPI ID and number check**: unknown UPI handle, bait words (refund, helpline, KYC…), foreign
  numbers, short codes, 140 series; buttons for Chakshu (Sanchar Saathi), 1930 and cybercrime.gov.in.
- New: **Weekly safety tip** notification (Settings switch, on by default) and a "Tip of the week" card on Home.
- New: **Home screen widget** with the last exposure score and phone safety count; tap opens the app.
- New: **Family check**: share this phone's summary on WhatsApp, send the app link to a parent.
- Fixes: links with Hindi letters in the site name (for example "पेटीएम.com") were "not a link"; they are
  now checked and flagged as look-alike. Leak check reads the reply with a hard size limit.
- Tests: 81 JVM tests (new: message check, UPI / number check, phone safety count, family summary, tips).

## 1.2 + 1.3 (26 Dec 2026) — MobiArmour-level safety tools, built as one release
- New: **Protect your accounts with 2-step verification**. Lists the social media and payment apps on
  this phone (WhatsApp, Instagram, Facebook, Google/Gmail/YouTube, Telegram, X, Snapchat, LinkedIn,
  Truecaller, PhonePe, Google Pay, Paytm, BHIM, Amazon, YONO SBI, HDFC). Tap one for the full steps in
  Hindi and English, an "Open app" button and your own "I have done this" tick. "All apps" chip shows the rest.
- New: **Secure your phone** checklist: screen lock, security update age (over 90 days = warning),
  developer options, USB debugging, apps that can install other apps, Wi-Fi; each with an Open settings button.
- New: **OTP safety** (apps that can read SMS or every notification, plus tips), **Wi-Fi safety**
  (open / WEP warning, public Wi-Fi tips), and a "Never share OTP / PIN, call 1930" card.
- New: **Link and QR check**: paste a link or scan a QR code (Google's scanner, no camera permission);
  checked on the phone for fake-bank names, number addresses, look-alike letters, short links, .apk
  files, risky endings and lure words. Online blacklist skipped: no free service works without a key.
- New: **Leak check**: email opens haveibeenpwned.com; password check is online, OFF by default, and
  sends only the first 5 characters of the SHA-1 code (k-anonymity), never the password.
- New: **Permissions** tab on the bottom bar: each permission shows "allowed / ask"; tap for every app
  that asks, with an Allowed / Not allowed switch that opens that app's Android page. Report moved to More, ☰ and ⋮.
- New: six quick tiles below the score on Home. Fix: Home showed "0 / Low risk" while the first scan
  was running; it now says "Checking your apps…".
- Fix: About and onboarding texts no longer say "no internet"; About no longer promises the Permissions page.
- Libraries: WorkManager 2.12.0, coroutines 1.11.0, AGP 9.5.3, Compose
  plugin 2.5.0 (4 of the 5 Dependabot updates; Compose BOM 2026.12 held: it needs compileSdk 37.1), plus Google code scanner 16.1.0. Version 1.2.<build>.
- Internet and network-state permissions added (internet only for the opt-in check); cleartext traffic off.
- Tests: link check, password hash/reply parsing, 2-step guide list, security-update age, Wi-Fi type,
  requested-vs-allowed permissions (57 JVM tests in total).

## 1.1 fixes, round 2 (13 Dec 2026)
- Fix: apps that are turned off (Android "Disable", or Samsung "Deep sleeping" showing an Enable
  button, like Ashok's PhonePe) were scored as if they could use SMS. A turned-off app cannot run,
  so it now scores 0, shows "Turned off on this phone", and is left out of the permission counts.
  The Details tab shows Status: On / Turned off.
- New: ☰ side menu on Home (top left) listing every page.

## 1.1 part 1 fixes (13 Dec 2026, from Ashok's check of 1.1.21)
- Fix: Camera, Microphone and Location showed 0 apps. For "Only while using the app" access, Android
  answers "ignored" while that app is in the background; that answer no longer counts as "not
  allowed" for those permissions (AccessRules, with tests).
- New: every page has a top bar with a back arrow (except Home) and a ⋮ menu: Check again,
  Permissions by type, Danger alerts, What changed, Help and safety, Settings. Back from the first
  page of a tab goes to Home.
- New: Details tab card "What Android reports" shows, for each permission, Android's own three
  answers (install flag, live check, app-op switch), so a finding can be compared with App info.
- Fix: "What changed" was blank when nothing changed; it now says so.
- Fix: "1 apps" now reads "1 app"; the Home chart label no longer cuts off "Photos, videos…";
  Settings › About names what is really coming next.

## 1.1 part 1 (13 Dec 2026)
- Fix: risk scores now count only what Android allows right now. Apps whose access Android removed
  (for example PhonePe and GPay in "Deep sleeping") no longer show "Can read your SMS and bank OTPs".
  Each permission is checked three ways: the install record, Android's live permission check, and
  the matching app-op switch.
- Fix: special access that is switched off (for example "Display over other apps") no longer adds to
  the score; it is shown as "Can ask for (off now)". A side-loaded app with an accessibility service
  stays a warning.
- Fix: apps from your phone's maker (Samsung Notes, Calculator, Recorder) were marked "Not from an
  app store". An app signed with the same digital key as the phone's built-in apps is now shown as
  "From your phone's maker". Apps copied by Smart Switch or Google restore show "Copied from your
  old phone". Older installer records are read too.
- New: the Details tab shows the installer name exactly as Android reports it.

## 1.0.x fix (7 Dec 2026)
- Fix: v1.0.8 closed on start on Ashok's phone. Code shrinking (R8) turned off, as in the working
  Sanatana app. Text-to-speech and background-alert setup can no longer stop the app from opening;
  an unexpected error during the app check is shown on screen instead of closing the app.
- New: if the app ever closes by itself, the next start shows the reason (app version, Android
  version, phone model, error) with a Share button. Nothing is sent unless the user shares it.

## 1.0 (7 Dec 2026)
- First version, from Ashok's blueprint and review
  (https://claude.ai/artifact/1se4D5ymkRLpaEjtEF42vb).
- Scanner, exposure score, danger alerts, install source, tracking kits, unused apps, alerts,
  fix list, Change permissions buttons, PDF report, WhatsApp picture, simple mode, Hindi and English.
