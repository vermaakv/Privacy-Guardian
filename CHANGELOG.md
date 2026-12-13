# Changelog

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
