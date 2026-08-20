# Worry Time 🧠

**An AI-powered mental wellness app that helps you stop overthinking by scheduling a dedicated time to worry — instead of letting worry run all day.**

Built as a Google AI Studio prototype (Android / Kotlin), powered by the Gemini API.

---

## The Problem

Anxious, intrusive thoughts don't wait for a convenient time — they show up mid-meeting, at 2am, during a conversation with your kid. The instinct is to either suppress them (they come back louder) or spiral into them right then (they derail your day).

**Worry Time** is built on a real cognitive-behavioral technique called *scheduled worry time*: capture the worry the moment it shows up, "park" it, and give it your full attention later — at one dedicated, bounded session per day. The app is the container that makes that habit actually stick, with an AI layer that turns each parked worry into a structured reflection instead of a vague journal entry.

## How It Works

1. **Capture** — When a worry hits, log it in seconds as text or a voice note (audio is recorded and transcribed).
2. **Park it** — The worry goes into your Worry Inbox instead of your head. The app reinforces that you've *acknowledged* it, not ignored it.
3. **AI Analysis** — Gemini analyzes each worry and returns a structured breakdown:
   - Primary **emotion** (Anxiety, Fear, Stress, Frustration, Sadness, Hope, Optimism, Confusion) with a confidence score
   - **Category** (Career, Finance, Health, Family, Relationships, Education, Social Life, Other)
   - **Root cause** — the underlying fear or trigger
   - **Cognitive distortion** — e.g. Catastrophizing, Mind Reading, Fortune Telling — explained in plain language
   - Whether the worry is **actionable** or not
   - If actionable → 3 concrete steps (today / this week / longer-term)
   - If not actionable → an acceptance/mindfulness strategy
4. **Worry Session** — At the user's scheduled time (default 6:00 PM, in a chosen "worry zone"), a notification opens a dedicated session to actually sit with the day's parked worries and their AI reflections.
5. **Weekly Reflection** — Gemini synthesizes the week's worries into a top emotion, recurring themes, and a supportive weekly summary — showing the user their own patterns over time.

The app is designed to degrade gracefully: if there's no Gemini API key configured, every AI feature falls back to a rule-based, keyword-driven analysis so the app is still fully usable offline/without a key.

## Core Screens

| Screen | Purpose |
|---|---|
| **Onboarding** | Set worry time, worry zone (e.g. "Living Room"), and notification preferences |
| **Auth** | Sign up / sign in (email + password) |
| **Dashboard** | Home base — quick-add a worry (text or voice), see today's snapshot, launch companion |
| **Worry Companion** | AI-driven CBT chat companion for grounding, reframing, and parking racing thoughts |
| **Capture Worry** | Text or voice entry, with audio recording/playback |
| **Worry Inbox** | List of all parked worries with status: New, Reviewed, Action Planned, Resolved |
| **Worry Session** | Daily sit-down with pre-session guided breathing regulation & timers to process worries |
| **Weekly Reflection** | AI-generated weekly emotional summary and recurring themes, with a simple trend visualization |
| **Settings** | Per-day Worry Time schedules (Room-persisted), custom worry zones, durations, advance reminders, presets, export, dark mode |

## Tech Stack

- **Platform:** Android (Kotlin), Jetpack Compose + Material 3
- **Architecture:** MVVM — `MainViewModel` driving Compose screens, `WorryRepository` mediating data
- **Local storage:** Room database (`WorryEntity`, `WorryScheduleEntity`, `WeeklyInsightEntity`, `UserEntity`)
- **AI:** Google Gemini API (`gemini-3.5-flash`) via Retrofit + Moshi, called server-side through the Gemini API key
- **Other:** Custom `AudioRecorder` for voice worries, `NotificationScheduler` for the daily worry-time reminder
- **Testing:** Instrumented tests, Robolectric unit tests, screenshot testing scaffolding already in place

## Data Model (high level)

- **User** — email, worry time, worry zone, session duration, notification prefs
- **Worry** — title, text, optional audio + transcript, AI-derived emotion/category/root ccause/distortion/reflection questions/action plan, status, whether it "materialized" into a real problem (a nice feedback loop for the user to see how often worries were overblown)
- **Weekly Insight** — top emotion, recurring themes, total vs. resolved worries, AI summary, week start date

## Status

Early-stage prototype (2 commits, scaffolded from the `google-gemini/aistudio-repository-template`). Core loop — capture → AI analysis → inbox → session → weekly reflection — is implemented; auth, notifications, and settings are functional at a basic level. Not yet published/distributed.

## Product Angle (why this is interesting as a PM case study)

- **Clear, narrow user job:** don't suppress worry, *schedule* it — grounded in an established CBT technique rather than a generic "AI journal" concept.
- **AI as structure, not chat:** instead of a chatbot, Gemini's output is constrained to a strict JSON schema that maps directly onto UI (emotion, category, distortion, action plan) — a good example of designing AI output around a product surface rather than a conversation.
- **Graceful degradation:** the fallback logic (rule-based analysis when there's no API key) is a solid example of designing for AI unreliability/cost/availability rather than assuming the model call always succeeds.
- **Built-in outcome tracking:** the `materialized` flag on each worry — did this thing you worried about actually happen? — is a lightweight but powerful feedback loop that could become a core differentiator (showing users, with their own data, how often their catastrophizing didn't come true).
