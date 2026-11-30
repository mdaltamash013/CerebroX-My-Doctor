# My Doctor — Team CerebroX

My Doctor is a voice-first health companion prototype. The **native Android app is the source of truth** and is built with Kotlin and Jetpack Compose. Its Android source, location service, voice engine, and app screens live under `app/`.

## Docker browser companion

Docker runs the standalone browser companion in `public/index.html`. It is designed to reflect the Android app's voice-first entry and main sections while keeping the native Android code unchanged.

### Run locally

Requirements: Docker Desktop / Docker Engine with Docker Compose.

```bash
docker compose up --build -d
```

Open **http://localhost:3000**. To stop it:

```bash
docker compose down
```

After pulling new changes, rebuild the browser container so it uses the current `public/index.html`:

```bash
docker compose down
docker compose up --build -d
```

### Browser companion capabilities

- Voice-first screen with Hindi/English browser speech recognition where the browser supports it.
- Typed demo prompts with clearly labelled local demo responses (no live AI service connected).
- Voice, Facilities, Wellness, Records, and SOS sections.
- **Opt-in browser geolocation:** the user must press a location button and approve the browser permission. If allowed, the page shows coordinates locally and provides Google Maps search links for nearby hospitals/doctors.
- SOS section with a `tel:112` action for India and a separate opt-in location request.
- Starts without `.env` or API secrets; Nginx serves the static page on port 3000.

Location is not requested automatically and coordinates are not sent to a backend by this static demo. Browser geolocation normally requires HTTPS or localhost. Location availability depends on device settings, browser permission, and GPS/network signal. The browser demo does not verify provider credentials, real-time availability, or operating hours.

### Important: browser is not Android

A Docker container serving HTML **cannot execute a native Kotlin/Jetpack Compose Android app inside a browser**. The browser companion is a separate presentation layer. It does not replace the installed Android app, and it cannot automatically inherit Android runtime permissions, the native voice engine, local database, or other Android-only behaviour.

The native Android app's source code remains separate and is not modified by changes to the Docker browser companion. Run the native app from Android Studio on an Android device/emulator to use Android-specific functionality.

## Run the native Android app

1. Clone or download this repository and open the project root in Android Studio.
2. Allow Gradle sync to finish.
3. Run on a compatible Android emulator or physical Android device.
4. Grant location and microphone permissions when the app requests them, if you want to use those features.

Some optional AI / places integrations may need service credentials. Do not commit real keys; use local configuration and keep secrets private. `.env.example` contains placeholders only.

## Safety

My Doctor is a prototype, not a replacement for professional medical advice, diagnosis, or treatment. The browser companion does not provide live AI diagnosis or dispatch emergency services. For a life-threatening emergency in India, call **112**.
