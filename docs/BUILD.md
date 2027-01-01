# Building and signing

## Where things live

| What | Where |
|---|---|
| Source | `D:\Repo\PaperVault` |
| Build copy, Gradle home, temp | `E:\Repo\PaperVault-build` |
| Signing key | `E:\Repo\secrets\PaperVault` |
| JDK 17, Android SDK 36 (shared, read only) | `E:\Repo\flutter` |

The engine also needs Rust, `cargo-ndk` and an Android NDK. None is installed for this project
yet. `tool/env.ps1` keeps Rust and Cargo under `E:\Repo\PaperVault-build`. The NDK must go there
too, not into the shared SDK.

There is no Gradle project yet; it comes with stage 1. Then:

```powershell
. D:\Repo\PaperVault\tool\env.ps1
```

```powershell
D:\Repo\PaperVault\tool\sync.ps1
```

and run Gradle in `E:\Repo\PaperVault-build\src`.

The Gradle project must set `android.builder.sdkDownload=false`, so that a build never adds
components to the shared SDK.

## Signing

`key.properties` holds `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. The build
reads it from `PPDF_KEY_PROPERTIES`, which `tool/env.ps1` sets.

A signed APK must carry certificate SHA-1 `2c69f0ba8b9306c51d0f0e2a66de338fe73c8317`.

That fingerprint is the one the Flutter release check requires. To check that the password opens the
keystore and that the certificate matches (`set_secrets.ps1` does this first):

```powershell
D:\Repo\PaperVault\tool\release\check_key.ps1
```

Keep a copy of the key off this PC.

## GitHub secrets

After the GitHub repo exists, run this yourself. It signs you in through the browser.

```powershell
D:\Repo\PaperVault\tool\release\set_secrets.ps1
```

It adds `ANDROID_KEYSTORE_BASE64`, `ANDROID_STORE_PASSWORD`, `ANDROID_KEY_PASSWORD` and
`ANDROID_KEY_ALIAS`.
