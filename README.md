# Beacon Simulator (Android)

A minimal native Kotlin app that broadcasts an iBeacon frame (Apple manufacturer ID `0x004C`). The screen allows you to set the UUID, major, minor, and one of the four power levels available through Android BLE.

## Android limitations

- Android requires a foreground service for long-running background operation, and the service must display a notification. The app uses a low-priority notification channel with a “Stop” action; the notification cannot legally be hidden while broadcasting.
- `START_STICKY` allows the system to recreate the service after the process is killed. The saved state is also read after the phone restarts and after the app is updated.
- After the user force-stops the app, Android blocks its receivers and automatic startup until the app is launched manually again.
- The phone manufacturer's power-saving settings may limit broadcasting. The beacon requires a device that supports BLE advertising; available power levels depend on the hardware.

## Building

Open the project in Android Studio with Android SDK 35 and JDK 17, then build the `debug` variant. The minimum supported Android version is API 23.
