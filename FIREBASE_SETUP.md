# Firebase setup for online play (about 15 minutes)

Online play with friends and sign-in (Google, mobile number, guest) use **Firebase**: Authentication plus the
**Realtime Database**. Until you finish these steps the app still works, and the *Play with friends* screen
just says online play isn't switched on yet.

You need a Google account. Everything except SMS sign-in is free on the no-cost **Spark** plan.

---

## 1. Create the Firebase project

1. Open <https://console.firebase.google.com> and click **Create a project**.
2. Name it e.g. `ludo-masti`. You can turn Google Analytics off. Click **Create project**.

## 2. Add the Android app

1. On the project home page click the **Android** icon (*Add app*).
2. **Android package name:** `com.vishnu.ludo` (it must match exactly).
3. **App nickname:** `Ludo Masti` (optional).
4. **Debug signing certificate SHA-1:** see step 3 below. You can also add it later under
   *Project settings → Your apps → Add fingerprint*.
5. Click **Register app**, then **Download google-services.json**.
6. Put the file in the project at **`app/google-services.json`**. It is already listed in `.gitignore`, so it
   won't be committed by accident.
7. Skip the remaining "add SDK" steps. The project already contains everything.

## 3. Add your signing fingerprints (needed for Google and phone sign-in)

Google sign-in and phone sign-in only work for app builds whose signing certificate is registered in Firebase.

**Builds from Android Studio on your PC.** In the project folder, run:

```bash
./gradlew signingReport
```

Copy the **SHA1** and **SHA-256** lines under `Variant: debug`.

**Builds from GitHub Actions (the Docker image).** Create one permanent release key, once:

```bash
keytool -genkeypair -v -keystore ludo-release.jks -alias ludo -keyalg RSA -keysize 2048 -validity 10000
keytool -list -v -keystore ludo-release.jks -alias ludo   # shows SHA1 and SHA-256
```

Keep `ludo-release.jks` and its password safe, and **never commit them**. This is also the key you'll use for
the Play Store.

In Firebase go to **Project settings → Your apps → Ludo Masti → Add fingerprint** and add every SHA-1 and SHA-256
you collected. Then **download google-services.json again**, because it now contains the OAuth client ID, and
replace the old file.

## 4. Turn on sign-in methods

**Build → Authentication → Get started → Sign-in method**, then enable:

| Provider | What to do |
|---|---|
| **Google** | Enable it and pick a support email. Save. |
| **Phone** | Enable it. Real SMS needs the pay-as-you-go **Blaze** plan, where each SMS is billed. While testing, add **test phone numbers** with fixed codes under *Phone numbers for testing* (for example +91 99999 00000 → 123456). |
| **Anonymous** | Enable it. This powers *Continue as guest*. |

> If you'd rather not enable billing yet, leave Phone on with only test numbers, or skip it.
> Google and guest sign-in are free.

## 5. Create the Realtime Database

1. **Build → Realtime Database → Create database.**
2. Location: **Singapore (asia-southeast1)** is the closest region to India.
3. Start in **locked mode**.
4. Open the **Rules** tab, delete everything, paste the contents of **`database.rules.json`** from this repo, and
   click **Publish**.

> **Updated in v1.5:** the rules now also cover `users/<uid>/save`, where each player's progress (stats, coins,
> shop items) is kept. Paste the new `database.rules.json` again, or let GitHub Actions publish it for you (see
> "Publish the rules automatically" below). Until you do, progress is still kept on the phone, but not in the cloud.

The rules are tested (`tools/rules_test.py`) to make sure that:
- only signed-in players can read rooms;
- only the creator can create a room, as its host;
- players can join only while the room is in its lobby, and only by adding themselves;
- only members of a room can change the game;
- outsiders can't delete or take over rooms;
- each player can read and write only their own saved progress.

## 5b. After your first upload to Google Play (important)

Google Play re-signs the app with its own **app signing key**. Phones that install from Play therefore carry a
different certificate than your upload key, and Google sign-in fails on them until Firebase knows it:

1. Play Console → your app → **Test and release → App integrity → App signing**.
2. Copy the **SHA-1** and **SHA-256** under *App signing key certificate*.
3. Firebase → **Project settings → Your apps → Ludo Masti → Add fingerprint**, add both.
4. Download `google-services.json` again and update the `GOOGLE_SERVICES_JSON` secret in GitHub.

## 5c. Crash reports, analytics and App Check

- **Crashlytics:** Firebase → **Run → Crashlytics → Enable**. Crashes from release builds then show up there.
- **Analytics:** nothing to do. Link AdMob to it later (AdMob → Apps → *Link to Firebase*) to see ad revenue per player.
- **App Check:** Firebase → **App Check → Apps → Ludo Masti → Play Integrity**, register it (Play Console must be
  linked to the same Google Cloud project). Watch the *Requests* chart for a few days, then press **Enforce** for
  Realtime Database. Only enforce after most players run v1.5 or newer.
- **Phone sign-in costs money per SMS:** if you switch it on, limit it to India under Authentication → Settings →
  *SMS region policy* to block SMS-fraud traffic.

## 6. Build and run

**Android Studio:** with `app/google-services.json` in place, press **Run**. Then open
**Play with friends → sign in → Create room → Invite friends**.

**GitHub Actions / Docker.** Add these in GitHub: **repo → Settings → Secrets and variables → Actions → New
repository secret**:

| Secret | Value |
|---|---|
| `GOOGLE_SERVICES_JSON` | The whole contents of `google-services.json` |
| `RELEASE_KEYSTORE_BASE64` | Output of `base64 -w0 ludo-release.jks` (on Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("ludo-release.jks"))`) |
| `RELEASE_KEYSTORE_PASSWORD` | The keystore password |

Every push to `main` then builds, signed with your release key:

- `ludo-masti.apk`: the app with real ads;
- `ludo-masti-test-ads.apk`: the same app with Google's test ads, for checking ads on your own phone;
- `ludo-masti-playstore.aab`: the bundle to upload in Play Console.

They are attached to the workflow run (*Actions → the run → Artifacts*) and published as the **Latest build**
release (*Releases* on the repo page).

### Publish the rules automatically (optional)

Add one more secret, `FIREBASE_SERVICE_ACCOUNT`: Firebase → Project settings → **Service accounts → Generate new
private key**, and paste the whole JSON file. Every push to `main` then publishes `database.rules.json`.

Local Docker build with the same secrets:

```bash
DOCKER_BUILDKIT=1 docker build \
  --secret id=google_services,src=app/google-services.json \
  --secret id=keystore,src=<(base64 -w0 ludo-release.jks) \
  --secret id=keystore_password,env=KEYSTORE_PASSWORD \
  -t ludo-masti .
```

---

## How online play works

- **Rooms:** the host creates a room and gets a 6-digit code. Friends type the code to join (2–4 players,
  Classic or Quick). The host taps **Start**.
- **Sync:** every action (roll, move) is a Firebase transaction that runs the shared game rules
  (`online/OnlineReferee.kt`). Two phones can never corrupt a game, and every phone replays the same animation.
- **Turn timer:** each turn lasts 30 seconds. If a player runs out of time or loses connection, the table plays
  their turn automatically after 10 seconds offline or 30 seconds idle, so the game never gets stuck.
- **Rewards:** online matches earn coins and count towards your profile stats.

### Testing locally with the emulator

```bash
npm i -g firebase-tools
firebase emulators:start --only database,auth --project demo-ludo
python3 tools/rules_test.py                                  # security rules (12 checks)
./gradlew :app:testDebugUnitTest -PemulatorTests             # two players through the real Android SDK
```
