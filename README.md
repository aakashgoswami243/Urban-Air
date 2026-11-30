# Urban Air — AI-Powered Family Air Quality Assistant (Android)

**Urban Air** is a native Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **Open-Meteo live environmental APIs**, and **Gemini (`gemini-3.8-flash`) via Firebase AI Logic & App Check**. It helps urban families understand real-time air pollution and make calm, practical everyday decisions around outdoor play, commuting, and indoor air management.

---

## 1. Chosen Vertical

**Environmental Health & Everyday Family Urban Living (Air Quality Intelligence)**

Urban families—particularly households with young children, daily two-wheeler/roadway commuters, and older adults—rarely know how to translate raw AQI numbers into concrete, hour-by-hour household decisions. Urban Air bridges that gap by pairing verified real-time environmental telemetry with a household's actual daily routine, commute mode, and home ventilation setup.

---

## 2. Approach & Logic

### Data Integrity First (Never Fabricate Readings)
Every AQI view and AI prompt explicitly tags its data source state:
- **`LIVE DATA`** — Real-time measurements & hourly forecasts fetched from Open-Meteo Air Quality & Weather APIs (CAMS / NOAA models) with exact source and model timestamps.
- **`DEMO DATA`** — An opt-in simulated high-pollution scenario (US AQI 158) clearly labeled in amber so users and evaluators can preview elevated-AQI alerts and protective guidance without ever pretending simulated numbers are live.
- **`UNAVAILABLE DATA`** — Transparent offline/API error handling with retry controls and general non-fabricated habits.

Only pollutants actually returned by the active data source (PM2.5, PM10, NO₂, O₃, CO, SO₂) are rendered.

### Responsible, Context-Grounded AI
- **No Hallucinated Readings:** `AirQualityAiService` injects a verified context block (active data mode, exact pollutant numbers, forecast cleanest/peak hours, weather, and household profile) into `gemini-3.8-flash` via `Firebase.ai`.
- **Non-Diagnostic & Calm:** System instructions strictly prohibit medical diagnoses, disease predictions, or fear-based messaging.
- **Outdoor-Aware Ventilation Safety:** Both `RecommendationEngine` and the AI system instructions **never** recommend automatically opening windows when outdoor US AQI exceeds 100 or is unavailable; instead, they explain the trade-off between outdoor infiltration and indoor pollution sources (cooking smoke, dust, aerosols, incense).
- **Emissions vs. Exposure Separation:** The Smart Commuting Analyzer and Impact Insights clearly separate *estimated avoided direct vehicle tailpipe CO₂* from *personal pollution exposure reduction*, and never claim measured clinical health improvements.

---

## 3. How the Solution Works

### Architecture (MVVM + Clean Modular Layers)
- **Presentation (`ui/screens/`, `ui/components/`, `ui/theme/`, `ui/viewmodel/`):**
  - **10 Dedicated Screens:**
    1. **Splash Screen** (`SplashScreen.kt`) — Branded animated welcome with floating nature emblem.
    2. **Family Onboarding** (`OnboardingScreen.kt`) — 4-step guided setup (privacy consent, city search/GPS with clear permission explanation, age-based household routine, indoor home setup).
    3. **Home Dashboard** (`HomeScreen.kt`) — Time-of-day family greeting, illustrated park banner, animated circular US AQI gauge, animated weather badge, shimmer loading states, AI daily brief, and illustrated quick-access toolkit.
    4. **AI Family Assistant** (`AiAssistantScreen.kt`) — Multi-turn streaming Gemini chat (`sendMessageStream`), animated 3-dot typing indicator, context grounding pill strip, and quick prompts.
    5. **Daily Action Plan** (`DailyPlanScreen.kt`) — Interactive Morning, Afternoon, Evening, and Night protective checklist with animated completion progress and rationale per task.
    6. **Indoor Air Analyzer** (`IndoorAirScreen.kt`) — Illustrated living room guide, outdoor-aware ventilation verdict, indoor vs. outdoor explainer, HEPA purifier tips, source reduction, and room-by-room playbook.
    7. **Commute Analyzer** (`CommuteScreen.kt`) — Map-inspired neighborhood visual, best available forecast window, location permission controls, and 5-mode transport comparison (Walking, Cycling, Motorcycle, Car, Public Transit) with one-tap trip logging.
    8. **Impact Insights** (`InsightsScreen.kt`) — Weekly & Monthly action consistency Canvas charts, dynamic family achievements unlocked from real user activity, commute emissions logger, and transparent formula disclosure.
    9. **Notifications Center** (`NotificationsScreen.kt`) — Dynamic AQI/weather/routine alert feed, `POST_NOTIFICATIONS` permission handling, threshold slider, and local on-device notification dispatcher.
    10. **Settings & Privacy** (`SettingsPrivacyScreen.kt`) — Household profile & member management, schedule/indoor editors, location controls, local storage consent toggle, one-tap Clear All Local Data, and About Urban Air.
    - Plus a full **Real-Time Air Quality & Weather Dashboard** (`AirQualityScreen.kt`) with 24-hour Canvas trend charts and pollutant breakdown cards.
- **Domain (`domain/RecommendationEngine.kt`):** Pure, unit-tested Kotlin logic for daily action planning, outdoor-aware indoor air assessment, and commute mode trade-offs.
- **Data (`data/remote/`, `data/local/`, `data/repository/`):**
  - **Retrofit + Moshi** clients for Open-Meteo Air Quality, Weather Forecast, and City Geocoding APIs (zero API keys required).
  - **Room SQLite Database** (`AppDatabase`) storing family profile, daily checklist progress, commute decision logs, and alert preferences strictly on-device.
- **AI & Security (`ai/AppCheckConfig.kt`, `ai/AirQualityAiService.kt`):**
  - **Firebase AI Logic (`Firebase.ai`)** authenticated via **Firebase App Check** (Debug provider in debug builds with launch-intent token wiring + synchronous `.commit()`, reCAPTCHA Enterprise in release builds). No Gemini API keys are stored in client code or `.env`.

---

## 4. Assumptions Made

1. **AQI Standard:** Primary index uses the **US EPA AQI scale** (0–50 Good, 51–100 Moderate, 101–150 Unhealthy for Sensitive Groups, 151–200 Unhealthy, 201–300 Very Unhealthy, 301+ Hazardous), alongside European AQI when provided by Open-Meteo.
2. **Emissions Estimation Factors:** Avoided direct tailpipe CO₂ estimates use representative per-passenger-kilometer averages:
   - Personal Car: `0.192 kg CO₂/km`
   - Motorcycle / Scooter: `0.095 kg CO₂/km`
   - Public Transit: `0.055 kg CO₂/km`
   - Walking & Cycling: `0.000 kg CO₂/km`
   - Formula: `max(0, BaselineFactor − ChosenModeFactor) × DistanceKm`
   - Clearly disclosed in-app as estimates of *tailpipe output*, distinct from personal inhaled exposure.
3. **Privacy-First Local Storage:** Household profiles, checklist completions, and commute logs stay locally on-device in Room by default (and can be disabled or wiped anytime). No medical diagnoses or sensitive personal identifiers are collected.
4. **Local Notifications:** Alerts are implemented using native Android `NotificationChannel` / `NotificationManagerCompat` triggered locally when refreshed live AQI crosses the user's threshold (with a 6-hour anti-spam cooldown). Remote cloud push notifications are intentionally not claimed.
5. **City-Level Location:** Only coarse/approximate location (`ACCESS_COARSE_LOCATION`) is requested if the user taps "Use GPS"; manual city search works fully with zero location permissions.

---

## 5. Alignment with Evaluation Focus Areas

| Focus Area | Implementation Highlights |
| :--- | :--- |
| **Code Quality** | Clean MVVM separation (`ui/`, `domain/`, `data/`, `ai/`, `notifications/`), Kotlin Coroutines + `StateFlow`, reactive Room DAOs, small modular Composables, zero hardcoded colors/API keys. |
| **Security** | Zero API keys in APK; Firebase AI Logic protected via App Check (`configureAppCheck` initialized in `MainActivity.onCreate()` before UI/ViewModels); input sanitization & chat rate-limiting; least-privilege permissions (`ACCESS_COARSE_LOCATION`, `POST_NOTIFICATIONS` runtime requests); local-first data minimization with full clear-data control. |
| **Efficiency** | Concurrent AQI + Weather fetching (`async`/`await`), lazy `Firebase.ai` model initialization, streaming responses (`sendMessageStream`) for low time-to-first-token, lightweight Compose `Canvas` charts & `remember`/`derivedStateOf` optimizations, no heavy third-party chart/animation bloat. |
| **Testing** | Pure JVM unit test suite (`RecommendationEngineTest.kt`) validating high/good/unavailable indoor ventilation safety, 4-period daily plan generation, demo data labeling, commute CO₂ math, and EPA AQI boundary mapping (`gradle :app:testDebugUnitTest --tests com.example.RecommendationEngineTest`). |
| **Accessibility** | Edge-to-edge safe insets (`WindowInsets.safeDrawing` & `navigationBars`), adaptive `NavigationBar` (phones) / `NavigationRail` (tablets), `48dp` interactive touch targets, meaningful `contentDescription` labels, `sp` scalable typography (`Plus Jakarta Sans`, `Inter`, `JetBrains Mono`), high-contrast EPA badges, and Compose `testTag` hooks. |
| **Problem Statement Alignment** | Directly serves urban families (with Bharuch pre-configured as an editable default alongside worldwide city search), delivering live AQI, responsible Gemini conversational guidance, daily plans, indoor air analysis, commute trade-offs, alerts, and honest impact tracking. |

---

## 6. Building & Testing

```bash
# Build debug APK
gradle :app:assembleDebug

# Run domain recommendation engine unit tests
gradle :app:testDebugUnitTest --tests com.example.RecommendationEngineTest
```
