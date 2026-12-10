# S•S Minesweeper

An endless, top-down Minesweeper exploration game for Android.

## Gameplay
- Explore a procedurally generated, effectively endless grid with a camera that follows the player.
- Move with the on-screen joystick. Entering a tile reveals it automatically.
- Use the flag button to switch to flag mode, then tap a tile to place or remove a flag.
- Mines never end the run: stepping on one marks that tile red. Placing a flag on it clears the red warning.
- The first revealed area is protected so a new run always starts safely.
- Number tiles show the number of mines in their eight neighboring cells. Therefore the maximum is **8**, not 9; the generation probability makes **1** the most common numbered tile and higher numbers progressively rarer.

## Progress
- The timer starts with the first tile interaction, stops while paused or while the app is in the background, and resumes from the saved time.
- Discovered tiles, flags, player position, achievements, unlocked themes, and selected theme are saved locally.
- Achievements begin at 500, 1,000, 2,000, 2,500, 3,000, and 5,000 discovered tiles, then continue in 1,000-tile steps.
- Achievement rewards unlock new flag themes.
- Pause menu includes Shop, Settings, and Stats. Stats intentionally do not track mistakes.

## Build
The project uses Java, Android Gradle Plugin 8.6.1, Gradle 8.7, and Java 17.

Run:

```bash
gradle :app:assembleDebug
```

The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`.
