# Zayi Browser feasibility (2026-12-07)

Design read: e-ink browser for Zen on Bigme B6. Main job: read the web
with Mozilla account sync. Pure black on white. Big bordered buttons.
No animation. Static UI.

## Base
- Fork of Firefox for Android (Fenix), mozilla-firefox/firefox main
  1f33ef71 (2026-12-07), version 164.0a1.
- GeckoView nightly-omni 164.0.20261207095226 from maven.mozilla.org.
- Application-services nightly 164.20261206050325 (in-tree pin).
- MPL-2.0. License notices stay. Source: github.com/zayi0702/zayi-browser.
- Firefox name, logos, icons removed. Name: Zayi Browser.

## Sync
- FxaServer.kt keeps Mozilla account client id a2270f727f45f648 and
  redirect urn:ietf:wg:oauth:2.0:oob:oauth-redirect-webchannel.
- This is the same path Mull/IronFox use. Sync works in those forks.
- No custom OAuth client id exists for third parties. Mozilla does not
  issue one for forks. Keeping the Fenix client id is the documented
  fork path in practice.
- Zen signs in on the device himself. No credentials handled here.

## Build without mach
- PC: 16 GB RAM, 53 GB free, 12 cores, JDK 17, SDK 35 + 37.2 installed,
  build-tools 37.0.0, no NDK (not needed: GeckoView is a Maven AAR).
- mozconfig.gradle patched: MOZ_OBJDIR env bypasses `mach environment`.
- config.status.json written by hand with the substs Gradle reads.
- MOZ_BUILD_DATE pins the GeckoView nightly build id.
