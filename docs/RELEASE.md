# Releasing

GitHub Actions does the release. `ci.yml` builds and tests pull requests and working branches;
`release.yml` releases from a tag. Neither has run on a real app yet: there is no Gradle
project until track 00.

## Each release

1. Raise `versionName` and `versionCode` in `version.properties`.
2. Write what users will read in `docs/releases/v<versionName>.md`.
3. Get both into `main` through a pull request.
4. Tag that commit on `main` and push the tag, for example `v2.0.0`.

`v2.0.0-rc1` rehearses: everything but publishing, with the APK attached to the run.

A release is a GitHub Release on this repo, holding the APK and its SHA-256. The app's update
check reads it from there.

## Secrets

Already set: `ANDROID_KEYSTORE_BASE64`, `ANDROID_STORE_PASSWORD`, `ANDROID_KEY_PASSWORD`,
`ANDROID_KEY_ALIAS`. Publishing uses the workflow's own token.

## What the Gradle project must do (track 00)

- Sign release builds from the file named by `PPDF_KEY_PROPERTIES`; without it, release builds
  stay unsigned and debug builds still work.
- Take `versionName` and `versionCode` from `version.properties`.
- Give one release APK, arm64-v8a, at `app/build/outputs/apk/release/app-release.apk`.
- Commit `gradlew` and the wrapper.
- `test`, `lintDebug`, `assembleDebug` and `assembleRelease` work on a clean Linux runner,
  with no path to this PC.
