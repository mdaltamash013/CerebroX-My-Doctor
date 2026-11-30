# My Doctor — CerebroX

My Doctor is a voice-first health companion prototype from Team CerebroX. The primary product is a native Android application built with Kotlin and Jetpack Compose, designed for Hindi and English voice interaction.

## Run the Docker browser companion

Requirements: Docker Desktop/Engine with Docker Compose.

```bash
docker compose up --build -d
```

Open **http://localhost:3000**. The page provides the voice-first home screen plus Voice, Nearby, Wellness, Records, and SOS navigation. Stop the container with:

```bash
docker compose down
```

The browser companion starts without a `.env` file or API secrets. It supports browser speech recognition where available, typed demo prompts, and navigation. Live AI responses, live doctor/places search, persistent health records, and actual emergency dispatch are **not connected** in this browser companion. Do not use it for diagnosis or emergency triage.

**Important distinction:** Docker serves the browser companion from `public/index.html`; it does not execute the native Android/Jetpack Compose runtime. The native app source remains under `app/` and must be built/run using Android Studio on an Android device or emulator. The browser screen mirrors the native app's voice-first entry and main navigation, but is not a pixel-perfect native screen.

## Run the native Android app

Prerequisites: Android Studio and a compatible Android SDK/JDK.

1. Clone or download this repository and open it in Android Studio.
2. Allow Gradle sync to complete.
3. Run the app on an Android emulator or a physical Android device.
4. Optional AI or places integrations may need their own keys; the main screen should remain available without those secrets.

Keep real API keys private; never commit them. `.env.example` lists placeholder optional variable names only, and `.env` is ignored by Git.

## Optional integrations

- `GEMINI_API_KEY` — optional AI integration.
- `GOOGLE_PLACES_API_KEY` — optional nearby-care / places integration.

## Safety

My Doctor is a prototype and does not replace professional medical advice, diagnosis, or treatment. For a life-threatening emergency in India, call **112**.
