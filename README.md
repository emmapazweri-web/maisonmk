# Maison MK (Android)

Java Android app for online public-secretary courses.
Package: `com.maisonmk.emmanuel` · Server: `maisonmk.alwaysdata.net`

## Build with GitHub Actions
1. Push this folder to a GitHub repository (branch `main`).
2. Open the **Actions** tab → **Build Android APK** runs automatically.
3. When it finishes, open the run and download **MaisonMK-debug-apk** under *Artifacts*.
4. Install the `.apk` on your phone.

Tag a version (`git tag v3.11 && git push --tags`) to also attach the APK to a GitHub Release.

## Build locally
Android Studio (JDK 17) → open this folder → Run. Or with Gradle 7.6.4: `gradle assembleDebug`.
