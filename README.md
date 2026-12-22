# Pickleball Tally

Pickleball Tally is a Wear OS app that keeps score for doubles pickleball. You record who won each
rally with a tap or a swipe, and the app works out the score, the server number, and where the
server stands.

<p>
  <img src="docs/screenshots/choose-server.png" width="200" alt="Choosing which side serves first">
  <img src="docs/screenshots/score.png" width="200" alt="Score screen showing 2 - 2 - 1, with the ball on the server's position">
  <img src="docs/screenshots/new-game.png" width="200" alt="Starting a new game or ending the session">
  <img src="docs/screenshots/settings.png" width="200" alt="Settings">
  <img src="docs/screenshots/controls.png" width="200" alt="Choosing which gestures control the score">
</p>

## Features

- Tracks side-out scoring for doubles, and shows the score as *serving side - receiving side -
  server number*.
- Shows which player serves next, and from which position.
- Undoes mistakes, back to the start of the game.
- Ignores scoring input for five seconds after each point, so that an accidental touch doesn't
  change the score.
- Shows your heart rate zone during the game.
- Lets you choose which gestures control the score.
- Keeps the score visible in ambient mode.

## Requirements

- A watch that runs Wear OS with Android 12 (API level 31) or higher.

## Keep score

1. Open the app and select the side that serves first.
2. After each rally, tap the half of the screen for the side that won it. The top half is the
   opposing side, and the bottom half is your side.
3. To start another game or end the session, touch and hold the screen.

The default controls are as follows:

| Action | Gestures |
|---|---|
| Your side won the rally | Tap the bottom half, or swipe up from the bottom |
| Opposing side won the rally | Tap the top half, or swipe down from the top |
| Undo | Swipe from the left or right |
| New game or end session | Touch and hold the screen |

To change them, go to **Settings > Select controls**.

## Permissions

Both permissions are optional. The app keeps score without them.

- **Heart rate (sensors):** shows your heart rate zone while the score is on the screen.
- **Notifications:** shows an ongoing notification that returns you to your game.

The app doesn't request internet access, and it doesn't save your heart rate.

## Known limitations

- Heart rate zones assume that you're 40 years old (a maximum of 180 beats per minute). You can't
  change this in settings.
- The app doesn't save a game in progress. If the system stops the app, the score is lost.
- The app doesn't log games as workouts. Health Connect isn't available to apps on the watch, so
  logging needs a companion phone app. See
  [`ExerciseLogging.kt`](app/src/main/java/com/justneel/pickleballtally/service/ExerciseLogging.kt).

## Build the app

1. Install [Android Studio](https://developer.android.com/studio), which includes the JDK that the
   build needs.
2. Open this project, or build it from the command line:

   ```bash
   ./gradlew assembleDebug
   ```

3. To install the app on a connected watch or emulator, run the following command:

   ```bash
   ./gradlew installDebug
   ```

## Run the tests

The tests run on your computer, so you don't need a watch or an emulator:

```bash
./gradlew testDebugUnitTest
```

Use the JDK that comes with Android Studio (version 21).

## License

Copyright (C) 2025 Neel B Parekh

This program is free software: you can redistribute it and/or modify it under the terms of the GNU
General Public License as published by the Free Software Foundation, either version 3 of the License,
or (at your option) any later version.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
[GNU General Public License](LICENSE) for more details.
