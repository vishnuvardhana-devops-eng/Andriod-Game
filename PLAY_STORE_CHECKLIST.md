# Google Play launch checklist

The code side is done: every push to `main` builds `ludo-masti-playstore.aab` (see the **Latest build** release).
These are the steps only you can do, in the order that saves the most time.

## 1. Start the closed test now (it takes 14 days)

New personal developer accounts must run a closed test with **at least 12 testers, opted in for 14 days in a row**,
before production is unlocked.

1. Play Console → **Test and release → Testing → Closed testing → Create track**.
2. Upload `ludo-masti-playstore.aab` from the latest build.
3. Add 15–20 Gmail addresses (spare testers in case someone drops out) and share the opt-in link.
4. Ask testers to install from Play (not the APK) and stay opted in for the full 14 days.

## 2. Right after the first upload

- **Firebase SHA-1 for Play:** follow *5b* in [FIREBASE_SETUP.md](FIREBASE_SETUP.md). Without it, Google sign-in
  fails for everyone who installs from Play.
- **Database rules:** paste the new `database.rules.json` in Firebase (cloud saves need it), or add the
  `FIREBASE_SERVICE_ACCOUNT` secret so CI publishes it.

## 3. app-ads.txt (AdMob)

AdMob looks for `app-ads.txt` at the **root** of the developer website listed on your Play page.

1. Create a public repo named exactly **`vishnuvardhana-vardheon.github.io`**.
2. Add a file `app-ads.txt` with the line from [`docs/app-ads.txt`](docs/app-ads.txt) and enable GitHub Pages.
3. In Play Console → **Grow users → Store presence → Store settings**, set the website to
   `https://vishnuvardhana-vardheon.github.io`.
4. AdMob → **Apps → app-ads.txt** shows "Verified" within a day or two.

## 4. AdMob

- Create a **Banner** ad unit and paste its ID into `gradle.properties` as `admob.bannerId` (the home banner is
  hidden until then).
- New apps often show few or no real ads until AdMob has reviewed the app (after it is live on Play). Use
  `ludo-masti-test-ads.apk` to see every ad placement on your own phone. **Never tap real ads in your own app.**
- Optional: AdMob → Apps → **Link to Firebase**, to see ad revenue per player in Analytics.

## 5. Remove-ads product

Play Console → **Monetize with Play → Products → In-app products → Create product**:
product ID **`remove_ads`**, name "Remove ads", price e.g. ₹129, then **Activate**. (This needs a merchant
account; the button stays hidden in the app until the product exists.)

## 6. Store listing and policy forms

| Form | What to answer |
|---|---|
| Privacy policy | `https://vishnuvardhana-vardheon.github.io/Andriod-Game/privacy.html` |
| App access | All features available after signing in with Google or as a guest (no special login needed) |
| Ads | **Yes, contains ads** |
| Content rating | Questionnaire: Game → no violence, no gambling with real money, users can interact (online rooms with friends) |
| Target audience | **13 and over** (choosing under-13 brings in the Families policy and limits ads) |
| Data safety | Collected: Name, Email, User IDs (account), Device or other IDs (advertising ID), App interactions, Crash logs, Diagnostics, Purchase history, Approximate location (from IP, by AdMob). Encrypted in transit: yes. Users can request deletion: yes, with the URL `https://vishnuvardhana-vardheon.github.io/Andriod-Game/delete-account.html` |
| Advertising ID | Yes, used for advertising and analytics |
| Store listing | Icon `docs/store/icon-512.png`, feature graphic `docs/store/feature-graphic-1024x500.png`, phone screenshots from `docs/screenshots/` |

## 7. Apply for production

After 14 days with 12+ testers: Play Console → **Dashboard → Apply for production**, answer the questions about
your test (what testers said, what you fixed), then roll out to production.
