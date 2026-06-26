# Focus Desk

Focus Desk is an offline Android productivity app for personal use.

## What It Does

- Runs local focus sessions with preset or custom timers.
- Keeps a simple local checklist.
- Saves recent completed focus sessions on the device.
- Lets users reset all local app data.

## Privacy And Policy Posture

- No login.
- No ads.
- No analytics.
- No network access.
- No user data sent off device.
- No sensitive Android permissions.
- No health, finance, children, VPN, news, or government functionality.

This is intentional.

## Build

Requirements:

- Java 17
- Android SDK platform `android-35`
- Android build-tools `35.0.1`

Build the debug APK:

```powershell
.\gradlew.bat :app:assembleDebug
```

Build the release Android App Bundle:

```powershell
.\gradlew.bat :app:bundleRelease
```

If Java reports a certificate trust error while downloading Gradle or dependencies, run the command with the Windows root certificate store:

```powershell
$env:GRADLE_OPTS='-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT'
.\gradlew.bat :app:bundleRelease
```

The Play upload artifact will be:

```text
app/build/outputs/bundle/release/app-release.aab
```

## Release Signing

This project supports release signing through `keystore.properties`:

```properties
storeFile=upload-keystore.jks
storePassword=your-store-password
keyAlias=focusdesk_upload
keyPassword=your-key-password
```

Keep `upload-keystore.jks` and `keystore.properties` private and backed up. Losing the upload key can block future updates unless Google Play App Signing recovery is available for your account.

## Google Play Route

For a new personal Play Console account, the realistic milestone is **closed test live**.

1. Finish Play Console personal account verification.
2. Create a new app named `Focus Desk`.
3. Upload the signed release AAB.
4. Complete store listing, app content, content rating, target audience, and Data Safety.
5. Start a closed test with at least 12 real testers.
6. Keep those testers opted in for 14 continuous days.
7. Apply for production access after the 14-day requirement is met.

Supporting materials are in `docs/`.
