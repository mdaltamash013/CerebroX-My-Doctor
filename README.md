# My Doctor — CerebroX

My Doctor is a voice-first health companion prototype from Team CerebroX. The primary product is a native Android application built with Kotlin and Jetpack Compose. It is designed for Hindi and English voice interaction.

## Run the browser prototype with Docker

The repository includes a small browser demo so reviewers can open a working screen using Docker Compose without API keys.

**Requirements:** Docker Engine/Desktop with the Compose plugin.

```bash
docker compose up --build
```

Open **http://localhost:3000**. Stop it with `Ctrl+C` (or run `docker compose down` in another terminal).

The browser demo works without a `.env` file or secrets. It provides a key-free interface, demo feature buttons, and browser speech recognition where supported. Live AI answers and live location search are not connected in this browser demo.

**Important:** The Docker-served browser demo is a lightweight companion demonstration, not the native Android runtime. The Android application source remains under `app/` and must be built/run as an Android app.

## Run the native Android app

**Prerequisites:** Android Studio and a compatible Android SDK/JDK.

1. Clone or download this repository and open it in Android Studio.
2. Allow Gradle sync to complete.
3. The app's main screen should open without requiring API secrets; optional AI or places integrations may need keys.
4. Run the app on an Android emulator or a physical Android device.

If an optional service requires a key, configure it privately in your local development environment. Do not commit real keys. `.env.example` contains placeholder variable names only; `.env` is ignored by Git.

## Optional integrations

- `GEMINI_API_KEY` — optional AI integration.
- `GOOGLE_PLACES_API_KEY` — optional nearby-care / places integration.

The main screen must remain available if these values are absent. Never put real API keys in the repository.

## Safety

My Doctor is a prototype and does not replace professional medical advice, diagnosis, or treatment. For a life-threatening emergency in India, call **112**.
