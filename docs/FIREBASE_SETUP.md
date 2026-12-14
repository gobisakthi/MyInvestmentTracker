# Firebase setup (cloud sync for both apps)

Use **one** Firebase project on the free Spark plan. Register **two** Android apps (different package names), enable **Authentication → Email/Password** and **Cloud Firestore**.

## 1. Console steps

1. [Firebase Console](https://console.firebase.google.com/) → Create project (or use existing).
2. **Add app** → Android:
   - **My Investment Tracker**: package `com.personal.investmenttracker`
   - **Kids Fees Tracker**: package `com.personal.kidsfeestracker`
3. Download each app’s `google-services.json` from Firebase and place it in that app’s `app/` folder (do not commit; it is gitignored). For a quick local compile before download, you can copy `app/google-services.json.example` → `app/google-services.json` and replace placeholders with real values from the console:
   - `MyInvestmentTracker/app/google-services.json`
   - `KidsFeesTracker/app/google-services.json`
4. **Build → Authentication → Sign-in method** → enable **Email/Password**.
5. **Build → Firestore Database** → Create database (production mode is fine with rules below).

## 2. Firestore security rules

```text
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /investment_portfolio/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
    match /kids_fees_portfolio/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

Each signed-in user gets one document per collection, keyed by their Firebase `uid`.

## 3. Same account on two phones

Create an account on phone A (sign up in the app). On phone B, use **Sign in** with the same email and password. Data pulls from Firestore on login; edits sync automatically (debounced upload + realtime listener).

## 4. GitHub Actions releases

Tag a release (`git tag v1.7.0 && git push origin v1.7.0`). In each GitHub repo → **Settings → Secrets → Actions**, add:

- **Name:** `GOOGLE_SERVICES_JSON`
- **Value:** base64 of that repo’s `app/google-services.json`:

```bash
base64 -i app/google-services.json | pbcopy
```

Paste into the secret (Investment and Kids each use their own JSON file).

## Troubleshooting: “API key not valid” / internal error on sign-up

The APK on your phone was built with a **placeholder** `google-services.json` (`REPLACE_ME`). Firebase rejects that key.

**Fix:** Complete steps 1–3 above with your real Firebase project, then on your Mac:

```bash
cd MyInvestmentTracker   # or KidsFeesTracker
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-universal-debug.apk
```

Repeat for both apps (each needs its own `google-services.json` for its package name, from the same Firebase project).

## 5. Optional: same email for both apps

Firebase Auth is **per project**. One email/password works for **both** apps if both use the same Firebase project’s `google-services.json` project ID. Portfolio data stays separate: `investment_portfolio` vs `kids_fees_portfolio`.