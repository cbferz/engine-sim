# Engine Sim

A landscape Android powertrain simulator built with Kotlin, Jetpack Compose, and SceneView.

## Highlights

- Wide, dark instrument-cluster layout designed for landscape screens
- Live RPM and vehicle-speed gauges
- Interactive throttle and brake controls
- P / R / N / D transmission selector
- Start, stop, and reset controls
- Simulated coolant temperature, fuel level, oil pressure, and battery voltage
- Selectable engine-view presets: I4, V6, V8, inline-six diesel, boxer, and cutaway
- Automated Android debug-APK build with GitHub Actions

## Build and run

1. Open the repository in Android Studio.
2. Allow Gradle sync to finish.
3. Select an emulator or Android device in landscape orientation.
4. Run the `app` configuration.

The CI workflow builds the debug APK with:

```bash
gradle --no-daemon :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Successful GitHub Actions runs publish it as the `engine-sim-debug-apk` artifact.

## Controls

- **P / R / N / D** — park, reverse, neutral, and drive
- **Throttle** — increase engine load and acceleration
- **Brake** — slow the vehicle
- **START / STOP** — toggle the engine
- **RESET** — restore the initial simulation state

## Notes

This is an educational simulation, not a physical vehicle model. Engine-view models are requested from remote GLB URLs, so displaying a model requires an internet connection and the corresponding asset URL to remain available. The engine presets and telemetry simulation should not be interpreted as verified mechanical specifications.
