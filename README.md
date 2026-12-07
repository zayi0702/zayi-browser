# Zayi Browser

An e-ink browser for the Bigme B6. It is a fork of Firefox for
Android (Fenix). It keeps the GeckoView engine and Mozilla account
sync. Bookmarks, history, open tabs, and passwords sync with the
Mozilla account. Sign in on the device. No account data passes
through this project.

Design read: read the web on e-ink, with sync. Pure black on
white. Big bordered buttons. No animation in the added controls.
Static UI. Plain words.

## What it does

- Full Firefox for Android feature set: tabs list, bookmarks,
  history, reader mode, downloads, share, open in other browser,
  desktop view, tracking protection, text size.
- Mozilla account sync: bookmarks, history, tabs, passwords.
  The sync client id and redirect stay as upstream Fenix ships
  them. This is the same path other forks use. Mozilla does not
  issue a separate client id for forks.
- E-ink UI: all theme colours map to gray by luminance. Light
  theme is the default. Web pages render in grayscale.
- Page up and Page down buttons sit at the bottom corners.
  The volume keys turn the page too.
- HTTPS-only is on by default.
- Updates check GitHub Releases once a day. The changelog shows
  first. Download and Install are two steps. The file is checked
  with SHA-256 before install.
- App id `id.zayi.browser`. Arm64 only.

## Source and licence

MPL-2.0. Licence notices stay in the files. This repo holds the
full patch set against upstream commit
`1f33ef717c9d8db6506e3205cdd37980c51ee3c4` of
mozilla-firefox/firefox (Firefox 164.0a1, 2026-12-07), plus the
new files. Apply `patches/zayi-browser.patch` to that commit,
add the new files, and build with the steps below. That is the
complete corresponding source for the APK.

Firefox is a trademark of the Mozilla Foundation. This app is
not Firefox and is not made by Mozilla. The Firefox name, logos,
and icons are removed.

## Build

Needs JDK 17, Android SDK platform 37.2, build-tools 37.0.0.
GeckoView and application-services come from Maven. No NDK.
No mach. The build runs on Windows or Linux.

1. Clone mozilla-firefox/firefox at the commit above, sparse
   `mobile/android` and `gradle`.
2. Apply the patch and copy the new files.
3. Write `config.status.json` in an objdir (see
   `work/config.status.json.example`) and set `MOZ_OBJDIR` to it.
4. Set `MOZ_BUILD_DATE=20261207095226`. This pins the GeckoView
   nightly build `164.0.20261207095226`.
5. Put `sdk.dir`, `branchBuild.fenix.version`, and
   `branchBuild.fenix.versionCode` in
   `mobile/android/fenix/local.properties`.
6. Put signing data in `mobile/android/fenix/keystore.properties`.
   That file is git-ignored. Never commit it.
7. Run `gradlew :app:assembleRelease` in `mobile/android/fenix`.

## Public repo rules

- No tokens, passwords, or keystores in the tree. Ever.
- Secret-scan before every push and every release.
