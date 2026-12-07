# Ludo Masti 🎲

A classic Indian Ludo game for Android, built with **Kotlin + Jetpack Compose**.
Ludo is the most-downloaded mobile game genre in India, so this is our starting point.

<p align="center"><img src="docs/icon-512.png" width="128" alt="Ludo Masti icon"></p>

| Sign in | Play with friends | Room lobby | Online match |
|---|---|---|---|
| ![Sign in](docs/screenshots/online_signin.png) | ![Online](docs/screenshots/online_home.png) | ![Lobby](docs/screenshots/online_lobby.png) | ![Online game](docs/screenshots/online_game.png) |

| Home | In game (Teak Wood board) | Victory + coins |
|---|---|---|
| ![Home](docs/screenshots/menu.png) | ![Game](docs/screenshots/game_wood.png) | ![Win](docs/screenshots/win.png) |

| Shop · Dice | Shop · Boards | Daily reward |
|---|---|---|
| ![Dice](docs/screenshots/shop_dice.png) | ![Boards](docs/screenshots/shop_boards.png) | ![Daily](docs/screenshots/daily.png) |

| Lucky Spin | Daily missions | Dice, pawns & frames |
|---|---|---|
| ![Lucky Spin](docs/screenshots/lucky_spin.png) | ![Missions](docs/screenshots/missions.png) | ![Cosmetics](docs/screenshots/cosmetics.png) |

| Game setup | Profile | Characters & 3D dice |
|---|---|---|
| ![Setup](docs/screenshots/setup.png) | ![Profile](docs/screenshots/profile.png) | ![Characters](docs/screenshots/characters_dice.png) |

## What's new in v1.10

<p align="center"><img src="docs/store/feature-graphic-1024x500.png" width="600" alt="New icon and feature graphic"></p>

(The screenshot tests `shopTrial`, `findingPlayers`, `seasonPass` and `profile` render the new screens:
`./gradlew :app:testDebugUnitTest -Pscreenshots --tests '*ScreenshotTest*'`.)

- **New app icon:** Ludo Masti's mascot, a chubby smiling red pawn with sparkly eyes, rosy cheeks and a little
  crown, with a dice buddy and hearts on a bright four-colour Ludo board. Store icon and feature graphic regenerated
  (`tools/icon/gen.py`, `tools/icon/feature.py`).
- **Try free = one match:** in the Shop, TRY FREE on any dice, board, pawn or frame plays a video and unlocks that item
  for your next match ("IN USE · 1 MATCH"). It's taken back when that match ends (finished, quit, or the app closed
  mid-match). You can try a dice and a board at the same time. Buying with coins keeps an item forever.
- **Quick match never waits forever:** after 30 seconds, bots take the empty seats.
  - Alone: one bot joins for a 1-vs-1 game (2- or 4-player search).
  - Others already at the table: bots fill the remaining seats.
  - Bots are labelled "(Bot)", play at a human pace from the host's phone (any phone takes over if the host leaves),
    and wins against bots don't count on the weekly leaderboard.
- **A real Season Pass:** each 4-week season has a name and dates (Season 1 "Royal Winter", 30 Nov – 27 Dec 2026).
  - FREE track for everyone: coins, spins, the Season Champion dice (level 10) and Season Laurel frame (level 30).
  - GOLD track with the Gold Pass: bigger rewards at all 30 levels (20,000+ coins in total), the Gold Pass dice
    (level 1), the Champion Arena board (level 20) and +50% season XP. Levels already reached pay out at once.
  - Buy the Gold Pass with Google Play (`season_pass_10`) or with 6,000 coins. "Collect all" button.
  - Videos now give +50 season XP (3 a day) instead of a second reward row.
  - The track reads like the passes in big mobile games: FREE rewards are never shown locked (reached ones say
    COLLECT), only the Gold column carries a 🔒 until the pass is bought; a progress line runs through the levels,
    and chips show how XP is earned (play +20, win +50, capture +5, pawn home +3).
- **Profile:** Statistics moved behind a STATISTICS button (opens all the numbers); Achievements now sits above the
  Account box.

### Setup only you can do (for v1.10)
- Play Console product **`season_pass_10`**: in-app product, **consumable** behaviour is handled by the app (it
  consumes it after unlocking the season), ₹10. Until it exists, the Gold Pass can still be bought with coins.
- No database rules change: bots are written by the room's host, which the current rules already allow.

## What's new in v1.9

| Get coins | New boards |
|---|---|
| ![Coins](docs/screenshots/coin_store.png) | ![Boards](docs/screenshots/boards.png) |

- **Quick match with real players:** Play Online → Quick Match (2 or 4 players, Classic or Quick).
  - Players looking for the same game are put at one table automatically, and the host's phone starts it when it's full.
  - A 4-player table starts with whoever is there after 40 s.
  - If nobody is around after a minute, the game says so and offers Play Solo; there are no fake players.
  - Friends' rooms with codes still work as before.
- **Clearer names:**
  - Play Online: real players or your friends
  - Play Solo: beat Aarav, Diya & Kabir
  - Family Mode: 2–4 players on one phone
- **The + next to your coins opens Get Coins:**
  - free ways to earn first: video, free chest, Lucky Spin, missions, invites
  - then two ₹10 options: 3,000 coins, or a one-time Starter Bundle with 5,000 coins and the Lucky Charm dice
  - VIP at ₹50 a month
- **New boards** with their own art: Teak Wood, Cricket Stadium, Neon Arcade, Candy Land, Rangoli Festival, Ocean
  Breeze, Marble Palace, Starry Night. Shop previews show the real board.
- **Better dice:** real materials (polished gold and chrome, black onyx, see-through gems, wood grain) and new dice.
- **Rating prompt:** Google Play's own sheet, after a player's 3rd win, at most once a month.
- **How to play** in Settings.

### Setup only you can do (for v1.9)
- Paste the updated `database.rules.json` (new node: `matchmaking`).
- Play Console products:
  - **`coins_pack_10`**: consumable, ₹10 (Play's lowest price in India)
  - **`starter_bundle_10`**: one-time, ₹10
  - **`vip_monthly`**: subscription, ₹50/month

  They replace the v1.8 coin packs (`coins_5000`, `coins_15000`, `coins_50000`), which are no longer used.

## What's new in v1.8

| Snakes & Ladders | Season pass | VIP & coin packs | Hindi |
|---|---|---|---|
| ![Snakes](docs/screenshots/snakes.png) | ![Season](docs/screenshots/season.png) | ![Store](docs/screenshots/shop_store.png) | ![Hindi](docs/screenshots/home_hindi.png) |

- **Speed:**
  - a baseline profile, so first launch and screens open pre-compiled
  - sounds load off the main thread
  - the background is cached
  - a **Graphics** setting (Auto / High / Smooth); Auto picks Smooth on weaker phones
- **Coin tables vs computer:**
  - six tables from Practice to Royal (50,000 entry); the winner takes the pot, and the computer plays better at higher tables
  - tables unlock with your level
  - if you can't afford a table, a "coin rescue" video tops you up
- **Levels and ranks:** XP from every match, Bronze to Legend, coins and a celebration on every level-up.
- **Pass & play** now earns coins, XP and mission progress.
- **More videos players choose to watch:**
  - a free chest every 4 hours (open early or double it with a video)
  - double a mission reward
  - try any shop item free for one match
  - the season-pass bonus track
- **App-open ad** for regular players returning after 4+ hours (off until `admob.appOpenId` is set).
- **AdMob mediation:** AppLovin and Unity adapters are included; they bid once you switch them on in AdMob.
- **Online play:**
  - 12 emojis and 10 quick-chat phrases (computer players react too)
  - **Rematch** with the same friends
  - **WhatsApp invites** that drop a new player straight into your room
  - **referral rewards:** +300 for the friend, +500 for you
- **Weekly leaderboard:** online and coin-table wins count; the top 3 get 5,000, 3,000 and 2,000 coins.
- **Reminders:** at most 2 a day, 9 am to 10 pm, and they can be turned off.
- **Hindi** across the main screens (Settings → Language).
- **Polish:**
  - capture clash
  - captured pawns fly home in an arc
  - glowing footprints behind a moving pawn
  - a drawn trophy and fireworks on the win screen
  - vibration on sixes
- **Season pass (free):** 30 levels every 4 weeks, with season-only dice, frame and board, plus a video bonus track.
- **Achievements:** 11 achievements with tiers, collected from your Profile.
- **Snakes & Ladders:** a second game, chosen in the game setup.
- **VIP and coin packs** (Play Billing).

### Setup only you can do (for v1.8)
1. **Database rules:** paste `database.rules.json` into Firebase console → Realtime Database → Rules. New nodes:
   `reactions`, `referrals`, `leaderboard`. Without this, reactions, invites and the leaderboard are refused.
2. **Play Console products:** see v1.9 above.
3. **AdMob:**
   - create an **App open** ad unit and put its ID in `gradle.properties` as `admob.appOpenId`
   - turn on **Mediation** for AppLovin and Unity Ads (free accounts on their sites)
   - publish `app-ads.txt` on your website

## What's new in v1.7

- **New dice, Ludo King style.** A chunky face-on dice with deep glossy pips. It hops, tumbles and spins with motion
  trails while rolling, then lands with a squash-bounce and a shock ring.
- **14 dice skins** (8 new): Candy Heart (heart pips), Emerald (diamond pips), Cricket Ball, Ice Crystal, Tiger, Lava,
  Rainbow and Superstar (star pips), plus patterns on the older ones.
- **More to spend coins on:** two new shop sections:
  - **Pawns:** Coin Token, Sweetheart, King's Crown, Crystal Gem, Superstar
  - **Avatar frames**, shown on the home page, the profile and next to you in matches: Gold Ring, Champion Laurel,
    Neon Pulse, On Fire, Royal Crown, Rainbow Halo, Diamond Elite
  - plus two new boards: Rose Garden and Midnight Palace
- **More missions:** 4 a day (bonus chest 300) from a pool of 21, including:
  - roll sixes
  - win without losing a pawn
  - 3 captures in one match
  - win 2 in a row
  - spin the wheel
  - buy something in the Shop

  Online matches now count captures and sixes too.
- **Fixed: a changed name could be lost.** The profile only saved the name on the keyboard's Done button. It now saves
  on back, *Edit avatar*, *Sign out* and when the app goes to the background, and shows a ✓ button for unsaved edits.
- **Fixed: progress could be overwritten.** Signing in on a new phone (or after a reinstall) with a slow network
  could upload a fresh player over the account's saved progress. The app now waits until the real save has been read.
  Sign-out also waits for the last upload, while still signed in.
- **Fixed: the R8 "error occurred when parsing kotlin metadata" warning.** R8 9.5.34 is pinned (Kotlin 2.4 needs R8
  9.1.29 or newer; AGP 8.13 bundles an older one).

## What's new in v1.6

- **🎡 Lucky Spin.** One free spin every day on a lit-up prize wheel (40 to 1,000 coins, with a jackpot slice), plus
  up to 3 bonus spins a day for watching a video. Ticks and a bouncing pointer as it slows down.
- **🎯 Daily missions.** Three new missions every day (win a match, capture pawns, play with friends, win a 4-player
  game…). Each pays coins, and finishing all three opens a **bonus chest** (+250). A toast tells you when a match
  finished a mission, and a badge on the home page shows what is waiting to be collected.
- Spins and missions are saved to the account with the rest of the progress.
- **New home page layout:**
  - reward buttons (Daily, Spin, Missions, free-coin video) moved to rails beside the logo, so the top bar no longer
    squeezes the sound button into a thin line
  - the logo scales to the screen, so *MASTI* is never covered by the buttons
  - *Shop* and *Profile* always keep their full size
  - long titles shrink to fit instead of being cut off
  - the ad banner sits flush on the bottom edge
- Sign-in screen uses the full animated logo. `-Pscreenshots` renders the main screens to `app/build/screenshots`.

## What's new in v1.5 (Play Store release)

- **Progress follows your account.** Stats, coins and shop items are saved to your sign-in account (Firebase) and
  come back after signing out, reinstalling or switching phones.
- **Fixed:** the *Vs Computer* / *Pass & Play* setup no longer hides the START button on normal-size phones; it
  scrolls, has a back arrow and the phone's Back button returns home. The winner screen has a big **Home** button.
- **Ads:** videos retry automatically after a failed load, a *Double your coins* video on the winner screen, a home
  page banner (set `admob.bannerId`), and between-match ads only after a finished match (online ones too).
- **Remove ads** one-time purchase with Google Play Billing (product ID `remove_ads`).
- **Crashlytics, Analytics and App Check** (Firebase).
- Targets **Android 16 (API 36)**, as Google Play requires; current AndroidX, Firebase, AdMob and Kotlin.
- Release builds refuse to build without the upload key, so a debug-signed bundle can't reach Play by accident.
- CI: every push to `main` builds the APK, a test-ads APK and the Play Store bundle, and publishes them as the
  **Latest build** release. See **[PLAY_STORE_CHECKLIST.md](PLAY_STORE_CHECKLIST.md)** for the console steps.

## What's new in v1.2

- **🌐 Play with friends online.** Create a room and share its 6-digit code (one tap opens WhatsApp or any app).
  Friends join from their phones and the host starts the game. 2–4 players, Classic or Quick.
- **Sign-in** with **Google**, **mobile number + OTP**, or **guest**.
- **Live sync on Firebase Realtime Database:**
  - every move is a transaction validated by the shared rules engine
  - all phones replay the same dice rolls and pawn hops
  - online/offline dots in the lobby
  - a 30-second turn timer that auto-plays for absent players, so games never get stuck
- **Security rules** (`database.rules.json`) are tested against the Firebase emulator.
- **Setup:** follow **[FIREBASE_SETUP.md](FIREBASE_SETUP.md)** to switch online play on (about 15 minutes, free
  except SMS). Without the config file, everything else works as before.

## v1.1

- **🪙 Coins, Daily Rewards & Shop**, the feature that keeps players coming back:
  - **Earn coins** from every match against the computer:
    - a win pays 150 coins in Classic or 80 in Quick, plus a bonus of 25 for each extra player at the table
    - 2nd and 3rd place pay something too
    - every capture earns +10 and every pawn home +5
    - every new player starts with **500** coins
  - **7-day Daily Reward** calendar: 50 → 75 → 100 → 150 → 200 → 300 → 🎁 500. Miss a day and the streak resets. A wiggling gift icon tells you when a reward is waiting.
  - **Shop** with **6 dice skins** (Classic, Royal Gold, Ruby, Ocean, Neon Night, Galaxy) and **5 board themes** (Royal Gold, Teak Wood, Emerald, Cyber Neon, Diamond):
    - the dice skins are real 3D dice
    - tap a card to preview a roll
    - buy, equip and switch at any time
    - each board theme changes the frame, the table colour and the glow
- **Illustrated characters** replace the robot emoji. Aarav, Diya and Kabir are drawn in code:
  - they blink and glance around
  - they show a "thinking…" bubble on their turn
  - they smile when they win
- **3D graphics**:
  - a **real 3D dice** with perspective and lighting that tumbles and spins onto the rolled number
  - the board is a solid **3D slab** with bevelled frame edges, raised courts, recessed pockets and a faceted gold gem in the centre
  - pawns stand on **pedestals**
  - avatars are glossy **3D bubbles**

## v1.0

- **New app icon and splash screen**:
  - a glossy four-colour dice on a violet-to-pink gradient
  - an adaptive icon with a monochrome layer for Android 13+ themed icons
  - an Android 12+ splash screen
- **⚡ Quick Mode**: every pawn starts unlocked on its start square, and the first player to bring **2** pawns home wins. Matches take about 5 minutes. Classic Mode is still there.
- **🏆 Player Profile**:
  - your name and an avatar (12 to pick from), shown in every match
  - lifetime stats from matches against the computer: played, wins, win rate, best and current streak, captures, pawns home, Quick wins
  - a rank title: Rookie → Rising Star → Pro → Master → Grandmaster → Ludo Legend
  - an option to reset your stats
- **Animations**:
  - the menu builds itself as it opens: the icon drops in and bounces, the letters fall into place and the buttons slide up
  - 3D buttons sink when you press them
  - screens slide and zoom between each other
  - the dice lands with a squash-and-stretch thud
  - the profile shows a spinning colour halo and an animated win-rate ring
  - the winner screen has rotating gold rays, a floating trophy and rankings that slide in

## v0.2

- **You always sit bottom-left**, like Ludo King. The board rotates to your colour.
- **Richer graphics**:
  - gold board frame and glossy yards
  - animated light-ray background with drifting dice
  - pawns hop along an arc
  - particle bursts for captures and pawns reaching home
  - **SIX! / CAPTURED! / HOME!** pop-ups
  - shine on buttons
  - a new menu illustration
- **Turn timer ring** around your avatar. If it runs out after 20 s, the game plays the best move for you.
- **Lighter app**: the minified release APK is **under 1 MB** (the debug build was 9.6 MB).
- **Docker build + GitHub Actions deploy** (see below).

## Features (v0.1)

- **Classic 15×15 board**: coloured yards, star safe squares, home paths with entry arrows, centre triangles.
- **Glossy pin-style pawns** that hop square by square; captured pawns slide back to their yard.
- **3D dice** with a tumbling roll animation, shown next to the active player's avatar.
- **Full classic rules**:
  - A 6 opens a pawn.
  - 6, capture or reaching home gives an extra roll.
  - Three 6s in a row lose the turn.
  - Start and star squares are safe.
  - You need the exact roll to get home.
- **Vs Computer** (2–4 players, pick your colour) with a heuristic bot AI.
  - The bot ranks moves: finish > capture > escape danger > open pawn > safety, minus risk.
- **Pass & Play** (2–4 players on one phone).
- Auto-move when only one choice exists, turn indicator, home counter, and a winner screen with rankings and confetti.
- **Sound effects** are generated in code, so the game needs no audio files. You also get haptic feedback, and the sound toggle is saved.

## Project structure

```
app/src/main/java/com/vishnu/ludo/
├── game/                 # Pure Kotlin rules – no Android deps, unit tested
│   ├── Model.kt          # PlayerColor, Token, GameState, constants
│   ├── LudoEngine.kt     # Moves, captures, safe squares, turn order
│   ├── BotBrain.kt       # Computer opponent
│   ├── Rewards.kt        # Coin & daily-reward rules (unit tested)
├── online/               # Rooms, online referee, Firebase backend, auth
│   ├── OnlineReferee.kt  # Turn rules for online play (pure, unit tested)
│   ├── RoomService.kt    # Create / join / start / roll / move / timeout
│   ├── FirebaseRoomBackend.kt, AuthManager.kt, OnlineViewModel.kt
│   └── BoardGeometry.kt  # Maps game positions to the 15x15 grid
├── ui/
│   ├── GameViewModel.kt  # Turn flow, dice, hop animation, bot scheduling
│   ├── Board.kt          # Board artwork + animated pawns + tap handling
│   ├── Pawn.kt           # Pawn & star drawing
│   ├── Dice.kt, PlayerPanel.kt, GameScreen.kt, MenuScreen.kt, Confetti.kt
│   ├── Effects.kt        # Animated background, particle bursts, pop-ups, button shine
│   ├── ProfileStore.kt   # Name, avatar & lifetime stats (SharedPreferences)
│   ├── ProfileScreen.kt  # Profile & stats screen
│   ├── Logo.kt           # In-app rendering of the launcher icon
│   ├── Dice3D.kt         # Perspective 3D dice renderer (+ DiceMath.kt)
│   ├── Avatars.kt        # Illustrated, animated bot characters
│   ├── EconomyStore.kt   # Coins, owned items, daily-reward state
│   ├── Cosmetics.kt      # Dice skins & board themes
│   ├── ShopScreen.kt, DailyReward.kt, Coin.kt
│   ├── SoundFx.kt        # Procedural sound effects + vibration
│   └── Palette.kt        # Colours
└── MainActivity.kt
```

## Build & run

1. Open the folder in **Android Studio** (Ladybug or newer). It will sync Gradle automatically.
2. Press ▶ Run on a device or emulator (Android 8.0+ / API 26+).

From the command line:

```bash
./gradlew :app:testDebugUnitTest   # rules + bot tests
./gradlew :app:assembleDebug       # APK in app/build/outputs/apk/debug/
./gradlew :app:assembleRelease -PallowDebugSigning=true   # local test APK (real releases need the upload key)
```

## Docker

The `Dockerfile` builds everything in a container. You need no Android Studio or SDK on your machine.

| Stage | What it is | Size |
|---|---|---|
| `builder` | JDK 17 + Android SDK. Runs unit tests and builds the minified release APK | (build only) |
| `apk` | Scratch image containing just `ludo-masti.apk` | ~1 MB |
| default | BusyBox web server with a download page for the APK | ~4 MB |

```bash
docker build -t ludo-masti .
docker run --rm -p 8080:8080 ludo-masti      # open http://<your-ip>:8080 on your phone and tap Download

# or only extract the APK
docker build --target apk --output type=local,dest=out .
```

### Deploy (GitHub Actions → GitHub Container Registry)

Every push to `main` runs `.github/workflows/docker.yml`. It does three things:

1. Builds the image. The APK, with its tests, is built inside Docker.
2. Pushes the image to **`ghcr.io/vishnuvardhana-vardheon/andriod-game:latest`** (plus a `sha-xxxxxxx` tag). Tags named `v*` are pushed too.
3. Uploads `ludo-masti.apk` as a workflow artifact.

Run the published image anywhere:

```bash
docker run -d -p 8080:8080 ghcr.io/vishnuvardhana-vardheon/andriod-game:latest
```

> The first time, GHCR makes the package **private**. To pull it without logging in, open GitHub → your profile → **Packages** → `andriod-game` → *Package settings* → change visibility to **Public**.

## Roadmap

- [ ] Public matchmaking (play with strangers), friends list & chat
- [ ] Arrow mode, team mode (2v2)
- [ ] Recorded sound effects & background music
- [ ] Achievements & seasonal events
- [ ] Emoji reactions / quick chat during matches
- [x] Play Store release signing & ads/IAP
