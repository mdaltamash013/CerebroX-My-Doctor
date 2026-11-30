# My Doctor — Complete Flutter/Dart Master Build Prompt Plan

This plan outlines how we will synthesize the entire **My Doctor** Flutter/Dart application into a single, copy-ready master prompt so you can recreate the exact same cross-platform Android and iOS app from scratch. The finished prompt will be saved as a Markdown file in the project root and also provided directly in chat.

---

### User Review & Critical Decisions

> [!IMPORTANT]
> The following choices were confirmed in your answers and will guide the final master prompt:

- **Confirmed Target Platform**: Flutter and Dart mobile application (Android & iOS, Material 3, null-safe).
- **Confirmed Scope & Detail Level**: One complete, self-contained master prompt covering every feature, screen, visual token, voice capability, offline clinical safety rule, persistence layer, platform manifest requirement, and test suite.
- **Confirmed Delivery Format**: Delivered both as copy-ready text in chat and saved as a reusable Markdown file in the workspace root (`MY_DOCTOR_MASTER_PROMPT.md`).

---

### 1. Overview & Core Concept

- **What It Does**: Produces a production-grade, zero-ambiguity engineering specification prompt capable of instructing any coding agent or senior Flutter engineer to build **My Doctor** faithfully in a single pass.
- **Target Audience / Persona**: Developers, founders, or AI coding workflows recreating **My Doctor** — a voice-first, offline-first healthcare guidance and navigation companion tailored for Indian families (rural and urban, including elderly and first-time smartphone users).
- **Key Value**: Captures not only the visible screens and Liquid Glass aesthetic, but also the hard-won safety, voice-lifecycle, Android 11–15 TTS, and security hardening decisions already proven in this codebase so nothing breaks on regeneration.

---

### 2. User Experience & Visual Design (Captured in the Prompt)

- **Key User Flows Documented**:
  1. **Onboarding & Returning-User Flow**: Welcome screen with EN/HI switcher, Google Sign-In (honest cancel/error handling), offline local Mobile OTP / Email profile setup, Guest ("Skip for Now") mode, and automatic returning-user redirect to Home.
  2. **Voice-First Home & Live Waveform Loop**: Central gradient microphone button with dynamic audio-reactive radial waveform (`MicWaveformButton`), live partial transcript preview, stop/pause/resume/cancel/retry controls, foreground-only `"Hey Doctor"` toggle, edit-and-resend last turn, confirmation card for destructive conversation reset, and a typing fallback bar.
  3. **Deterministic Emergency Escalation**: Instant offline red-flag interception that bypasses AI follow-up questions and opens Emergency SOS with one-tap `108` / `112` dialing, verified saved contacts, and honest GPS/manual location sharing.
  4. **Healthcare Navigation & Personal Records**: Structured symptom assessment, shareable clinical summary, nearby facilities directory with Haversine GPS distance + manual fallback, tele-doctor directory, OTC/Rx medicine safety guide, SQLite health records & emergency contacts CRUD (with validation and delete confirmations), voluntary mental wellness & welfare officer hub, voice/language settings, and a 6-scenario clinical safety test runner.

- **Visual Identity & Theme (Liquid Glass System)**:
  - *Aesthetic Direction*: Translucent **Liquid Glass** surfaces layered over a soft, luminous aurora backdrop — calm, trustworthy, and approachable for low-literacy and elderly mobile users while preserving stark clinical severity clarity.
  - *Color Palette & Mood*:
    - Light Aurora Canvas (`#F1EFFF`) with soft indigo (`#6366F1`), pink (`#F472B6`), sky blue (`#60A5FA`), and violet (`#A855F7`) ambient blobs; Deep Navy Dark Canvas (`#0F0E24`) with deeper jewel-toned blobs.
    - Translucent glass cards (`78% → 45%` white gradient in light mode; translucent deep indigo in dark mode), `1dp` specular top-left border highlight, soft indigo-tinted drop shadows, and a low-end device no-blur performance toggle.
    - Brand Primary Gradient (`#5B5BF0 → #A855F7`), Emergency SOS Pill Gradient (`#FF9A00 → #FF5A00`), and preserved clinical severity tokens (Emergency Red `#B53434`, Moderate Amber `#C47320`, Low-Risk Green `#3E6D48`).
  - *Typography & Hierarchy*: `Plus Jakarta Sans` paired with `Noto Sans Devanagari` fallback for crisp bilingual English/Hindi/Hinglish legibility across WCAG AA light and dark contrast pairs.
  - *Layout & Ergonomics*: Strict `16dp` horizontal screen padding, floating pill top bar and 5-tab bottom navigation bar (`Voice`, `Nearby`, `Wellness`, `Records`, `SOS`), minimum `48×48dp` touch targets, safe-area inset compliance, and zero horizontal overflow.

- **Interactive Feedback & Motion**: Real-time audio-level-driven waveform bars and concentric pulse rings, clear voice state indicators (`idle`, `listening`, `processing`, `speaking`, `error`), offline/weak-network diagnostic banner, and explicit confirmation modals before any destructive action.

---

### 3. Key Product Decisions & Trade-Offs

- **Single Comprehensive Prompt vs. Multi-Turn Series**
  - *Chosen Approach*: One well-sectioned, copy-ready Master Prompt organized into 12 crisp specification blocks (Identity, Tech Stack, Liquid Glass Design Tokens, All 14 Screens & Routes, Voice Engine & Intent Router, Audio-Reactive Waveform, Clinical Safety Engine & Gemini Integration, Local SQLite & Auth Strategy, Platform Manifests & Security Hardening, Localization, Acceptance Criteria, and Automated Tests).
  - *Why*: Eliminates drift between turns and guarantees that safety rules, platform manifest queries, and design tokens stay mutually consistent from line one.
  - *Alternatives Considered*: Breaking into 4–5 phased prompts (slower to reuse and easy to lose cross-cutting rules like Android `TTS_SERVICE` queries or manual-location SOS safety).

- **Baking In Hardened Audit Fixes Directly Into the Specification**
  - *Chosen Approach*: Expressly mandate every lesson learned from our audit (Android 11–15 `TTS_SERVICE` manifest query, `android:allowBackup="false"`, `.gitignore` for `.env`, honest Google Sign-In failure handling, zero fabricated GPS coordinates on manual SOS share, seeded `108`/`112` contacts only, headless-safe voice teardown, and explicit symptom-assessment command routing).
  - *Why*: Ensures any fresh build generated from the prompt avoids all 12 defects discovered during our audit right out of the box.

---

### 4. Technical Architecture & Prompt Blueprint *(Technical Reference)*

```text
┌─────────────────────────────────────────────────────────────────────────┐
│                  MY_DOCTOR_MASTER_PROMPT.md (Deliverable)               │
├─────────────────────────────────────────────────────────────────────────┤
│  1. Identity, Mission & Strict Engineering Rules (Dart/Flutter only)    │
│  2. Exact Dependencies & SDK Constraints (Riverpod, go_router, sqflite) │
│  3. Liquid Glass Design System (Exact Hex Tokens, Typography, Layout)   │
│  4. Voice-First Engine (STT/TTS, Audio Waveform, Foreground Wake Word)  │
│  5. Voice Command Router (10 Intents + Symptom-Protection Precedence)   │
│  6. Clinical Safety Engine & Gemini AI (Offline Override + Citations)   │
│  7. All 14 Screens, Shell Navigation & Complete Interactive Handlers    │
│  8. Persistence & Privacy (SQLite Tables, Secure Storage, Auth Rules)   │
│  9. Android & iOS Platform Manifests, Permissions & Security Hardening  │
│ 10. Bilingual Localization (EN/HI/Hinglish) & Automated Test Suite      │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│              Target My Doctor Flutter Application Architecture          │
│                                                                         │
│  ┌───────────────────────┐     ┌─────────────────────────────────────┐  │
│  │  Liquid Glass Shell   │────▶│  14 Screens (go_router)             │  │
│  │  Top Pill + 5-Tab Nav │     │  Welcome, Home, Assessment, SOS,    │  │
│  │  Offline Banner       │     │  Facilities, Doctors, Medicines,    │  │
│  └───────────────────────┘     │  Records, Summary, Wellness (3),    │  │
│              │                 │  Settings, Admin Test Runner        │  │
│              ▼                 └─────────────────────────────────────┘  │
│  ┌───────────────────────────────────────────────────────────────────┐  │
│  │  Riverpod Controllers                                             │  │
│  │  • VoiceController (speech_to_text, flutter_tts, audioLevel)      │  │
│  │  • HealthController (VoiceCommandRouter -> Triage -> Chat/Nav)    │  │
│  │  • AuthController (Google Sign-In + On-Device Local Profile)      │  │
│  │  • WellnessController (Check-Ins, Support Queue, Audit Logs)      │  │
│  └───────────────────────────────────────────────────────────────────┘  │
│              │                                    │                     │
│              ▼                                    ▼                     │
│  ┌───────────────────────────┐      ┌────────────────────────────────┐  │
│  │  Offline-First Core       │      │  Online Services (HTTPS)       │  │
│  │  • SafetyRuleEngine       │      │  • GeminiService (Dio REST)    │  │
│  │  • MedicalKnowledgeBase   │      │    gemini-4-hydrogen /         │  │
│  │  • SQLite (sqflite)       │      │    gemini-3.1-flash-lite       │  │
│  │  • SecureStorage / Prefs  │      │  • Geolocator + Geocoding      │  │
│  └───────────────────────────┘      │  • Connectivity Diagnostics    │  │
│                                     └────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────┘
```

- **Data Model & State Strategy (Documented in Prompt)**:
  - **SQLite Tables**: Saved symptom assessments, emergency contacts (defaulting strictly to verified `108` and `112` helplines), wellness check-in records, confidential support requests, user consent preferences, and welfare audit logs.
  - **Preferences & Secure Storage**: Persisted EN/HI language code, TTS mute/rate/volume settings, glass blur toggle, and secure user profile metadata.
- **Interactive Component & State Mapping**: Every user interaction specified in the prompt — from voice waveform reactivity, edit-and-resend chat bubbles, and destructive delete confirmations to live GPS vs. manual location sharing and live AI connectivity diagnostics — will map explicitly to concrete state transitions, error recovery flows, and automated unit/widget test assertions.
- **Execution Deliverable Upon Approval**: Save the finished master prompt to `/MY_DOCTOR_MASTER_PROMPT.md` and output the complete copy-ready prompt directly in chat.
