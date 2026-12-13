# weather
![20200823_141732_720P](https://user-images.githubusercontent.com/43134192/90975895-84b63e80-e54d-11ea-9623-1d6123d70f24.gif)

Simple Weather Climate App for Android

City and map weather use Open-Meteo's public geocoding and forecast APIs. The location
map uses OpenStreetMap tiles and shows the required contributor attribution; neither feature
requires an API key. Long-press the map to get weather for that coordinate.

## Build and run

Install Android Studio with JDK 17 or newer and Android SDK Platform 37. The Android SDK
location should be set in `local.properties` (Android Studio can create this file).
If `JAVA_HOME` points to a JDK that is no longer installed on macOS, point it to the
installed JDK before running Gradle:

```shell
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
```

Build the debug APK:

```shell
./gradlew :app:assembleDebug
```

Install and launch on a connected device or emulator:

```shell
./gradlew :app:installDebug
```
