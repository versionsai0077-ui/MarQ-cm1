# CM41M Remote (v2.0) - Marq Technologies

Modern replacement for the original `MARQ.apk` remote. Same controller protocol, new UI.

## Build the APK (Android Studio)
1. Install Android Studio (latest) and open this folder (File > Open).
2. Wait for Gradle sync (needs internet the first time).
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
   The file appears at `app/build/outputs/apk/debug/app-debug.apk` - copy it to a phone and install.
4. For a release APK to share: Build > Generate Signed Bundle / APK > APK, create a keystore, keep it safe.

If Android Studio suggests newer plugin / SDK versions, accepting the upgrade is fine.

## Protocol (unchanged from the original app)
| Action | Wi-Fi (controller at 192.168.4.1) | Bluetooth (SPP, device "CM41M_BT") |
|---|---|---|
| Hold button id N (0..13) | GET /press?id=N | send "N+1" + newline |
| Let go | GET /release | send "0" + newline |

Buttons: 0/1 Back, 2/3 Knee, 4/5 Auto, 6/7 Height, 8/9 Trend (up/down), 10 Floor Light, 11 Shock, 12 Chair, 13 CPR.
Edit labels/layout in `Ui.kt` (top of file). Protocol constants live in `Protocol.kt`.

## What changed
- Your logo (icon-full.png) is the launcher icon (adaptive + themed) and the start-screen logo; light UI in Marq green/bronze, grouped Up/Down rows, status bar with Retry, haptic feedback
- Commands go through one ordered queue (release can't overtake press)
- Only one button can be held at a time; release is sent if the app is paused or closed
- Wi-Fi traffic is bound to the controller's Wi-Fi even though it has no internet
- Cleartext HTTP allowed only for 192.168.4.1; backups disabled; no debuggable flag in release
- Bluetooth reconnects once automatically if the link drops; clear error messages
- The two inert arrow buttons from the old app were removed
