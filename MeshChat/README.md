# MeshChat (Android, Java)

An offline, peer-to-peer chat app where every phone acts as both a Bluetooth relay
and client, hopping messages device-to-device with store-and-forward. No servers, no
accounts, no internet.

> This is the mesh *app*, which must be native Android — it talks directly to the
> phone's Bluetooth radio. It is **not** a Spring Boot project. If you later add an
> optional internet bridge or a B2B backend, *that* piece could be Spring Boot.

---

## Status: code-complete, build-it-yourself

Every layer is implemented, **including the Bluetooth code** (advertise, scan,
connect, GATT read/write, and a serialized write queue). There are no stubs left.

It could not be compiled or tested in the environment where it was generated (no
Android SDK there, and BLE needs real phones). So treat it as a complete,
reviewed-by-eye codebase: build it in Android Studio, then test and iterate on real
devices. BLE behavior varies by phone — budget time for on-device tuning.

---

## Build the APK (about two clicks)

**In Android Studio**
1. Unzip, then *File → Open* the `MeshChat` folder.
2. Copy `local.properties.example` to `local.properties` (Android Studio usually sets
   the SDK path for you). Let Gradle sync; accept any version-upgrade prompt.
3. *Build → Build Bundle(s) / APK(s) → Build APK(s)*.
4. Find it at `app/build/outputs/apk/debug/app-debug.apk`. Install on a phone.

**From a terminal** (Android SDK + `ANDROID_HOME` set)
```
gradle wrapper          # once, to create the wrapper
./gradlew assembleDebug  # -> app/build/outputs/apk/debug/app-debug.apk
```

Install with `adb install app/build/outputs/apk/debug/app-debug.apk`.

BLE requires **physical devices** — emulators have no Bluetooth radio. Install on two
or three phones to see the mesh relay.

---

## Publishing to Google Play

Play needs a **signed release Android App Bundle (.aab)**, not a debug APK.

1. **Create a signing key** (keep it private — it's your app's identity forever):
   *Build → Generate Signed Bundle / APK → Android App Bundle*, and create a keystore.
   Or via CLI: `keytool -genkey -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias meshchat`.
2. Add the signing config to `app/build.gradle` (a `signingConfigs.release` block), or
   let the Generate Signed Bundle wizard handle it.
3. Build the bundle: `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`.
4. In the **Play Console** (one-time US$25 developer account): create the app, upload
   the `.aab`, complete the store listing, a **privacy policy** URL, the data-safety
   form, and a content rating.

Extra care for this kind of app: Play scrutinizes messaging and Bluetooth permissions,
so be explicit in the data-safety section that messages stay on-device and no personal
data is collected. Do a security review before promising privacy — get encryption
(below) working first.

---

## What each layer does

- `protocol/Packet`, `MessageType` — the wire format, byte-level encode/decode.
- `mesh/MeshRouter` — the brain: deliver / relay / drop, TTL flooding, de-dup, and the
  store-and-forward hook.
- `mesh/SeenCache`, `mesh/ForwardQueue` — loop prevention and store-and-forward.
- `ble/BleServer` — peripheral: advertise + GATT server (receives writes).
- `ble/BleScanner` — central: scan + connect + write.
- `ble/PeerConnection` — per-peer serialized write queue (BLE allows one op at a time).
- `ble/BleMeshTransport` — runs both roles at once; this is what makes it a mesh.
- `data/` — Room storage + device identity.
- `service/MeshService` — foreground service so relaying survives backgrounding.
- `ui/` + `MainActivity` — chat screen wired to the router and database.

---

## Recommended next steps

1. **Test the mesh on 2–3 phones** (send, then a three-phone A→B→C relay).
2. **Encryption** — implement `protocol/Crypto` (X25519 + AES-GCM, or the Noise
   framework). Use **Google Tink**; never hand-roll crypto. Derive the device id from
   the public key and move the private key into the Android Keystore.
3. **Move the mesh into `MeshService`** so one router instance is shared by UI and
   service, and relaying continues with no screen open.
4. **Panic wipe** — a triple-tap that calls `MessageDao.clear()` and drops keys.
5. **Fragmentation** — split packets larger than the negotiated MTU (today oversized
   packets are dropped with a log warning).
6. **Robustness** — for production, consider migrating the `ble/` layer to Nordic's
   BLE library (`no.nordicsemi.android:ble`) for a battle-tested connection queue.

## Versions

AGP 8.5.2 / Gradle 8.7 / compileSdk 34 / Java 17, `minSdk 31` (keeps Bluetooth
permissions to three runtime grants, no location). Android Studio may offer to bump
these — that's fine.
