# Privacy Policy for SOLVORA

**Effective Date:** December 24, 2026  
**Application Name:** SOLVORA  
**Package Name:** `com.aistudio.solvora.k7m4xq`  
**Contact Email:** mumodaniel46@gmail.com  

SOLVORA ("we," "our," or "us") operates the SOLVORA mobile application. This Privacy Policy explains what information we collect, how we use and protect it, how long we retain it, and the privacy choices available to you.

---

## 1. Information We Collect

### Account & Authentication Data
When you sign in using Google Sign-In (via Android Credential Manager and Firebase Authentication), we receive:
- Your Google user ID (UID)
- Display name
- Email address and email verification status
- Profile photo URL (if provided by Google)

### User-Provided Profile & Content
Information you voluntarily enter inside SOLVORA:
- Profile bio, country/region, skills, preferred language, and theme preference (dark or light)
- Public problems, questions, solutions/answers, guide previews, full guide content, and guide ratings/reviews
- Optional public Expert Directory profiles (headline, bio, specialties, languages, timezone, hourly rate)
- Expert consultation booking requests (topic, preferred date/time, duration, notes)
- Sponsored business listing submissions (business name, tagline, category, website URL)

### Payment Intent Records
SOLVORA does **not** directly collect or store credit card numbers, bank account numbers, or mobile money PINs inside this app. When you request a paid guide, Pro membership, or consultation booking, we store only a metadata record (`PENDING_PAYMENT` intent, amount, currency, commission split, reference code, and status) so your payment gateway or verified administrator can confirm settlement.

### Technical & Diagnostic Logs
- Local device preferences stored via Android Jetpack DataStore (language code and theme setting).
- Error diagnostics written locally for troubleshooting failed cloud requests.

---

## 2. How We Use Information

We use the collected information strictly to:
- Authenticate your account and isolate private user data
- Display public problems, answers, guides, reviews, expert profiles, and admin-approved sponsored listings
- Manage consultation requests, notifications, and content moderation
- Maintain accurate payment intent and entitlement records for paid content and Pro memberships
- Enforce security rules and prevent unauthorized access or abuse

---

## 3. Advertising & Third-Party Tracking

**SOLVORA does not include third-party advertising SDKs (such as AdMob), does not access the Android Advertising ID (`AD_ID`), and does not sell or share your personal data for behavioral advertising.**

Business promotions inside the app are limited to first-party, admin-moderated **Sponsored Business Listings** clearly labeled as Sponsored.

---

## 4. Data Sharing & Service Providers

We share data only with essential infrastructure providers required to operate the app:
- **Google Firebase (Authentication & Cloud Firestore):** Hosts authentication, database storage, and access control rules.
- **External Payment Providers (when configured for production):** Payments processed through Google Play Billing or an external provider (such as Stripe Connect or Flutterwave) are governed by that provider's own privacy policy.

Publicly submitted content (problems, answers, guide previews, reviews, verified expert profiles, and approved sponsored listings) is visible to other authenticated SOLVORA users. **Private account fields (such as your email address, notification inbox, private payment intents, and consultation requests) are strictly restricted to you, relevant counterparties (for consultations), and verified platform administrators.**

---

## 5. Data Security

- All network traffic uses HTTPS/TLS encryption in transit.
- Firebase Firestore security rules enforce strict ownership checks, schema validation, and PII isolation.
- Paid guide full content is locked behind server/admin-verified entitlement records.
- We do not request sensitive device permissions (no camera, location, contacts, microphone, SMS, call log, or broad storage permissions). Only `INTERNET` and `ACCESS_NETWORK_STATE` are declared.

---

## 6. Children's Privacy

SOLVORA is intended for adults (**18 years and older**) and does not knowingly collect personal information from children under 13 (or under 18 where restricted by local law). If you believe a minor has created an account, contact us at `mumodaniel46@gmail.com` for removal.

---

## 7. Data Retention & Account Deletion

You may request editing or permanent deletion of your SOLVORA account and associated personal data at any time by emailing **mumodaniel46@gmail.com** with the subject line `"SOLVORA Data Deletion Request"` and the email address associated with your Google Sign-In account. We will process verified deletion requests within 30 days, retaining only records strictly required for legal, fraud-prevention, or financial accounting obligations.

---

## 8. International Users

Because SOLVORA serves users worldwide in English, Swahili, French, Spanish, Arabic, and additional languages, data may be processed on Google Cloud / Firebase servers located outside your country of residence, with appropriate encryption and access controls.

---

## 9. Changes to This Policy

We may update this Privacy Policy as features (such as live payment gateways) are added. The updated Effective Date will always appear at the top of this page.

---

## 10. Contact Us

For privacy questions, security reports, or data deletion requests:
- **Email:** mumodaniel46@gmail.com
- **Application:** SOLVORA (`com.aistudio.solvora.k7m4xq`)
