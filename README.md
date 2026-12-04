# Ludo Masti 🎲

A classic Indian Ludo game for Android, built with **Kotlin + Jetpack Compose**.
Ludo is the most-downloaded mobile game genre in India, so this is our starting point.

| Home | In game | Winner |
|---|---|---|
| ![Home](docs/screenshots/menu.png) | ![Game](docs/screenshots/game_mid.png) | ![Winner](docs/screenshots/game_over.png) |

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
│   └── BoardGeometry.kt  # Maps game positions to the 15x15 grid
├── ui/
│   ├── GameViewModel.kt  # Turn flow, dice, hop animation, bot scheduling
│   ├── Board.kt          # Board artwork + animated pawns + tap handling
│   ├── Pawn.kt           # Pawn & star drawing
│   ├── Dice.kt, PlayerPanel.kt, GameScreen.kt, MenuScreen.kt, Confetti.kt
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
```

Every push to `main` also builds the APK on GitHub Actions. You can download it from the run's **Artifacts**.

## Roadmap

- [ ] Online multiplayer (Firebase / WebSocket server). The `game/` package is already platform-free so it can run on a server.
- [ ] Turn timer ring around the avatar + auto-play on timeout
- [ ] Quick mode, Arrow mode, team mode (2v2)
- [ ] Recorded sound effects & background music
- [ ] Coins, rewards, daily spin, profiles & custom avatars
- [ ] Emoji reactions / quick chat during matches
- [ ] Play Store release signing & ads/IAP
