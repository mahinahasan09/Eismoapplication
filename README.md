# Eismo Map

Eismo Map is an Android app that shows road weather conditions in Lithuania on an interactive map. Each marker is a road weather station. Its color shows the state of the road surface, and tapping it opens the latest measurements and warnings.

The app was created as a university lab project.

## Features

- Map of Lithuanian road weather stations, with nearby stations grouped together
- Markers colored by road surface, with a red ring for active warnings
- Station details: surface, grip, temperatures, wind, precipitation, visibility and warnings
- Search by station name, road number or road name
- Filters for warnings, road type and road surface
- Saved station data that you can view offline
- English and Lithuanian interface
- Light and dark themes that follow the device setting
- Email and password accounts, with password reset

## Screenshots

| Map | Legend |
|:---:|:---:|
| <img src="docs/screenshots/map.png" alt="Map with station markers" width="240"> | <img src="docs/screenshots/legend.png" alt="Expanded map legend" width="240"> |

## Your account

You need an account and must be signed in to see the map.

### Register

1. Select the **Create account** tab.
2. Enter your email and a password of at least 6 characters, then repeat the password.
3. Tap **Create account**. You are signed in and the map opens.

### Sign in

1. Select the **Sign in** tab.
2. Enter your email and password. The eye icon shows or hides the password.
3. Tap **Sign in**. You stay signed in the next time you open the app.

### Reset your password

1. On the **Sign in** tab, tap **Forgot password?**
2. Enter your email and tap **Send reset link**.
3. Open the link in the email you receive and choose a new password.

For privacy, the app shows the same confirmation whether or not an account exists for that email.

### Sign out

Open the **⋮** menu next to the search field and tap **Sign out**. This also deletes the station data saved on the device.

## Using the app

### Map

- Drag to move the map and pinch to zoom.
- A circle with a number is a group of nearby stations. Tap it to zoom in.
- A circle without a number is a single station. Tap it to see its details.
- The panel at the top shows how many stations match your filters, and when the app last downloaded data.
- Data is downloaded when the map opens. To update it later, open the **⋮** menu and tap **Refresh**.

### Station details

| Detail | What it shows |
|---|---|
| Location | Station name, road number, road name and kilometer |
| Road surface | Dry, damp, wet, snow, slush or unknown |
| Grip coefficient | The grip value reported by the station |
| Air and road temperature | In °C |
| Wind | Average speed, gust speed (m/s) and direction |
| Precipitation | Type and amount (mm) |
| Visibility | In meters |
| Collection time | When the station's data was collected |
| Warnings & notices | Warnings are highlighted; general notices are not |

**No data** means the station did not report that value. Swipe the panel down to close it.

### Search

Type a station name, road number or road name in **Search station or road**. The map updates as you type. Tap **✕** to clear the text.

### Filters

- **Warnings only** shows stations with an active warning.
- **All roads** opens a menu where you can choose all roads, main roads (numbers starting with A) or other roads.
- **Surface** lets you select one or more surface types.

Search and filters work together, so a station must match all of them. The **Clear filters** button in the top panel resets the filters and the search text.

### Legend

Tap **Legend** in the bottom-right corner to see what the colors mean. Tap it again to collapse it.

## Marker colors and the red ring

| Marker | Road surface |
|---|---|
| 🟢 Green | Dry |
| 🟢 Teal (blue-green) | Damp |
| 🔵 Blue | Wet |
| 🟣 Purple | Snow |
| 🟠 Orange | Slush |
| ⚪ Gray | Unknown or not reported |

**A red ring** means the station has an active warning, such as poor driving conditions, low visibility or freezing rain. Good, uncomplicated or satisfactory conditions and plain road surface notices do not add a ring.

Numbered group circles also have colors, but these show **how many stations** are in the group, not the road surface. Groups do not show a red ring, so zoom in or use **Warnings only** to find warnings.

## Offline use

After each successful update, the app saves the station data on your device. If you are already signed in and lose your connection:

- You can still view, search and filter the saved stations.
- A banner tells you that saved data is being shown. Tap **Retry** when you are back online.
- The **Updated** time shows how old the data is.

Registering, signing in, resetting a password and refreshing data need an internet connection. The background map is not saved for offline use, so parts of it may be blank.

## Languages

The app supports **English** and **Lithuanian** and follows your device language. Other languages fall back to English. On Android 13 and later, you can also choose a language just for this app in the system settings.

Station and road names are shown as supplied by the data source. A condition or warning the app does not recognize also appears in its original text, usually Lithuanian.

## Setup

You need [Android Studio](https://developer.android.com/studio), an internet connection, and an Android device or emulator.

1. Download or clone this repository and open its root folder in Android Studio.
2. Create your own project in the [Firebase console](https://console.firebase.google.com/).
3. Add an Android app to it with this package name:

   ```text
   com.example.eismoapplication
   ```

4. In Firebase **Authentication**, enable the **Email/Password** sign-in method.
5. Download your own `google-services.json` and place it in the `app/` folder:

   ```text
   app/google-services.json
   ```

6. Let Android Studio sync the project, choose a device and click **Run**.

The map needs no API key. Keep your `google-services.json` out of public repositories, for example by adding it to `.gitignore`.

## Tech stack

| Area | Technology |
|---|---|
| Language | Kotlin, coroutines and Flow |
| Interface | Jetpack Compose, Material 3, Navigation Compose |
| Map | MapLibre for Android with the OpenFreeMap Liberty style |
| Accounts | Firebase Authentication |
| Network | Retrofit, OkHttp, kotlinx.serialization |
| Local storage | Room |
| Tests | JUnit, kotlinx-coroutines-test, MockWebServer |

## Known limitations

- Data does not refresh automatically while the map stays open.
- There are no notifications for new warnings.
- The app does not show your own location or plan routes.
- Only the latest downloaded data is kept. There is no history.
- Search needs Lithuanian letters: `Siauliai` does not find `Šiauliai`.
- Search text and filters are not kept after the app is fully closed.
- Stations without valid coordinates are not shown.
- The map background stays light in the dark theme.
- The app depends on eismoinfo.lt, so its data may be delayed, incomplete or unavailable.

Use the app for information only. Always follow road signs, official warnings and actual road conditions.

## Credits

- **Road weather data:** Via Lietuva / [eismoinfo.lt](https://eismoinfo.lt/)
- **Map tiles and style:** [OpenFreeMap](https://openfreemap.org/)
- **Map data:** © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright)

In the app, open the **⋮** menu and tap **Data credit** to see the sources.
