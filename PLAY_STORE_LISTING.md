# SOLVORA — Google Play Store Publishing Kit

## 1. App Identity
- **App Name:** `SOLVORA` *(Note: Google Play metadata guidelines discourage ALL CAPS titles; if a reviewer flags `SOLVORA`, update the Store Listing display title to `Solvora`.)*
- **Package Name (`applicationId`):** `com.aistudio.solvora.k7m4xq`
- **Version:** `versionName = "2.0"`, `versionCode = 2`
- **Min / Target SDK:** `minSdk = 24` (Android 7.0+) / `targetSdk = 37`
- **Permissions Declared:** `INTERNET`, `ACCESS_NETWORK_STATE` only (zero dangerous/sensitive permissions, zero `AD_ID`)

## 2. Included Store Assets
- **Play Store Icon (512×512 PNG):** `play-store-assets/ic_play_store_512.png`
- **Feature Graphic (1024×500 PNG):** `play-store-assets/feature_graphic_1024x500.png`
- **Adaptive Launcher Icon:** `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` + density PNGs
- **Privacy Policy (Markdown & Hostable HTML):** `PRIVACY_POLICY.md` and `docs/privacy-policy.html` (host `docs/privacy-policy.html` via GitHub Pages or your domain and paste the HTTPS URL into Play Console)

## 3. Store Listing Copy (Ready to Paste)

**Short description (≤ 80 chars):**
> Share problems, discover solutions, publish guides & book global experts.

**Full description:**
> **SOLVORA — Every problem deserves a solution.**
>
> SOLVORA is a global, multilingual knowledge platform where people share real-world problems, discover practical solutions, publish educational guides, and book 1-on-1 consultations with experts worldwide.
>
> **Built for a global community**
> • Available in **English, Swahili, French, Spanish, and Arabic (full RTL)**, with support for additional languages.
> • Clean Dark Navy & Crisp White reading modes designed for Android phones and tablets.
>
> **Core Features**
> • Secure Google Sign-In powered by Android Credential Manager & Firebase Authentication
> • Post problems & questions, upvote helpful solutions, and mark accepted answers
> • Browse, search, and filter by category and language
> • Publish free and premium educational guides with transparent creator commission splits
> • Leave 1–5 star ratings and written reviews on guides
> • Apply as an expert, set hourly rates, and manage consultation booking requests
> • Real-time in-app notifications inbox
> • Admin moderation & configuration dashboard for platform operators
> • Zero third-party advertising SDKs or ad-tracking networks
>
> *Note: In-app purchases and paid consultations require a verified payment provider (Google Play Billing for digital goods/subscriptions and a server-verified gateway for services) before charging users.*

## 4. Screenshots (What You Need to Capture)
Play Console requires:
- **Phone screenshots:** 2–8 screenshots (16:9 or 9:16, min 320px, recommended 1080×2400 PNG/JPG)
- **Tablet screenshots (optional but recommended):** 7-inch and 10-inch screenshots showing the adaptive Navigation Rail layout

Recommended captures once you install the APK on your phone or open the emulator:
1. Sign-In & Welcome screen (showing 5-language switcher)
2. Home discovery feed with hero banner, categories & problems
3. Guides marketplace (free & premium guide preview)
4. Expert Consultation directory & booking breakdown
5. Profile / Dark & Light mode or Arabic RTL screen

## 5. How to Export, Sign & Build Your Release `.aab` (Google Play)

### Option A: Export directly from AI Studio
1. Use the **Settings / Export** menu in AI Studio to **Export ZIP** or **Push to GitHub** for the complete Android Studio source project.
2. You can also use AI Studio's APK/AAB export option if available in your workspace settings.

### Option B: Build Locally with Android Studio / Gradle (Recommended for Production Key)
**Required tools:**
- **JDK 17+** (included with Android Studio)
- **Android Studio** (latest stable, with Android SDK 37 installed)
- **Your private upload keystore (`my-upload-key.jks`)** — never commit this file to GitHub!

**Step 1 — Generate your Upload Keystore (run once, store safely with backups):**
```bash
keytool -genkey -v -keystore my-upload-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```

**Step 2 — Register Release & Play App Signing SHA-1 / SHA-256 in Firebase Console:**
1. Print your upload key fingerprints:
   ```bash
   keytool -list -v -keystore my-upload-key.jks -alias upload
   ```
2. Open Firebase Console → Project `gen-lang-client-0580955684` → Project Settings → Your Android app (`com.aistudio.solvora.k7m4xq`).
3. Add **both** your upload keystore SHA-1/SHA-256 **and** Google Play Console's *App signing key* SHA-1/SHA-256 (found under Play Console → Release → Setup → App signing).
4. Re-download the updated `app/google-services.json` into your project.

**Step 3 — Build the Signed Release App Bundle (`.aab`):**
```bash
export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
export STORE_PASSWORD="YOUR_STORE_PASSWORD"
export KEY_PASSWORD="YOUR_KEY_PASSWORD"
./gradlew :app:bundleRelease
```
Output file:
`app/build/outputs/bundle/release/app-release.aab`

**Step 4 — Build a Test APK for Your Phone:**
```bash
./gradlew :app:assembleDebug
```
Output file:
`app/build/outputs/apk/debug/app-debug.apk`

## 6. Google Play Console Data Safety Form Guide
- **Does the app collect or share user data?** Yes (collects; does NOT sell or share for ads).
- **Data encrypted in transit?** Yes (HTTPS/TLS).
- **Account creation / deletion supported?** Yes (Google Sign-In; deletion via email request).
- **Data types collected:**
  - *Personal info:* Name, Email address, User IDs (App functionality, Account management)
  - *User-generated content / In-app messages:* Problems, answers, guides, reviews, booking notes
  - *App info & performance:* Optional diagnostics
- **Advertising ID (`AD_ID`):** Not used.

## 7. Pre-Launch Checklist for Live Monetization
Before enabling live money collection on Google Play:
1. Integrate **Google Play Billing Library** for Paid Guides & Pro Memberships, verifying purchase tokens on your backend (Real-time Developer Notifications) before creating `/entitlements` or upgrading `membershipTier`.
2. Integrate **Stripe Connect, Flutterwave, or Paystack** server webhooks for international expert consultation escrow and creator payouts.
3. Host `docs/privacy-policy.html` at a public HTTPS URL and paste it into Play Console → App content → Privacy policy.
4. Set up a Content Rating questionnaire (PG-13 / Teen ceiling recommended) and Target Audience (18+).
