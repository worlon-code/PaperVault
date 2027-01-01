# Building and signing

## Where things live

| What | Where |
|---|---|
| Source | `D:\Repo\passwordpdf-kotlin` |
| Build copy, Gradle home, temp | `E:\Repo\passwordpdf-kotlin-build` |
| Signing key | `E:\Repo\secrets\passwordpdf-kotlin` |
| JDK 17, Android SDK 36 (shared, read only) | `E:\Repo\flutter` |

There is no Gradle project yet; it comes with stage 1. Then:

```powershell
. D:\Repo\passwordpdf-kotlin\tool\env.ps1
```

```powershell
D:\Repo\passwordpdf-kotlin\tool\sync.ps1
```

and run Gradle in `E:\Repo\passwordpdf-kotlin-build\src`.

The Gradle project must set `android.builder.sdkDownload=false`, so that a build never adds
components to the shared SDK.

## Signing

`key.properties` holds `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. The build
reads it from `PPDF_KEY_PROPERTIES`, which `tool/env.ps1` sets.

A signed APK must carry certificate SHA-1 `2c69f0ba8b9306c51d0f0e2a66de338fe73c8317`.

That fingerprint is the one the Flutter release check requires. It has not yet been read from
this copy of the keystore. To check (it asks for the store password):

```powershell
& E:\Repo\flutter\jdk\bin\keytool.exe -list -v -keystore E:\Repo\secrets\passwordpdf-kotlin\upload-keystore.jks
```

The key now exists in `D:\Quick Share` and `E:\Repo\secrets`. Keep a third copy off this PC.

## GitHub secrets

After the GitHub repo exists, run this yourself. It signs you in through the browser.

```powershell
D:\Repo\passwordpdf-kotlin\tool\release\set_secrets.ps1
```

It adds `ANDROID_KEYSTORE_BASE64`, `ANDROID_STORE_PASSWORD`, `ANDROID_KEY_PASSWORD` and
`ANDROID_KEY_ALIAS`.
