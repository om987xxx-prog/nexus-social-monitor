# NEXUS — KindSpace Digital Safety Companion

**NEXUS** (**N**urturing **E**mpathy, e**X**pression, **U**nderstanding & **S**upport) is an Android application built for **Theme J2 – KindSpace (Generative AI, Grades 6–8)**. It helps children and young teens detect online bullying, emotional distress, and misinformation; rewrite hurtful drafts calmly; practice digital ethics through offline interactive stories and quizzes; and connect immediately with trusted adults and real Indian & global helplines.

---

## Core Features

1. **Check (Text + Screenshot + "Is This True?" Mode)**
   - **Tone & Bullying Check:** Evaluates cyberbullying, teasing vs. harassment, manipulation, personal-info pressure, and emotional distress across **English, Hindi, Hinglish, and Marathi**.
   - **"Is This True?" Misinformation Check:** Flags viral forwards, rumors, "forward to 10 groups" chains, miracle claims, OTP traps, and phishing links.
   - **Screenshot Check (Zero-Permission Photo Picker):** Uses Android's `PickVisualMedia` photo picker so kids can inspect chat screenshots without granting broad storage permissions.

2. **Rewrite (Communication Coach)**
   - Transforms impulsive or angry drafts into **3 age-appropriate alternatives** across 7 styles (*Kinder, Clearer, Shorter, Respectful, Constructive, Confident, Neutral*).
   - Blocks rewriting threats, coercion, or self-harm drafts and points straight to trusted support.

3. **Support (Chat, Calm Breathing, Helplines & Trusted Adult Guide)**
   - **Empathy Support Chat:** Non-judgmental AI support that never claims to be human or a therapist, and never keeps unsafe secrets.
   - **Always-On Crisis Banner & One-Tap Indian Helplines:**
     - **1098** — CHILDLINE India (24/7 child protection)
     - **1930** — National Cybercrime Helpline
     - **14416** — Tele-MANAS (24/7 free mental health support)
     - **112 / 911 / 999** — Emergency Services
   - **Offline Breathing Break & Conversation Starters** work completely without internet.

4. **Learn (10 Ethics Topics, Quiz & Interactive Choose-Your-Path Stories)**
   - **Interactive Stories (100% Offline):** 3 branching scenarios (*The Class Group Chat*, *Free Gems & Viral Forward*, *The Secret Request*) where kids make choices and see real-world outcomes.
   - **10 Digital Ethics Modules & Quiz:** Balanced A/B/C questions plus optional AI-generated practice questions and simpler explanations.

5. **Parental Insights & Safety Role Verification**
   - Face age-group check (`< 16` child / `16+` parent) backed by Firebase AI Logic & App Check, child link code generation (`INITIALS-######`), and parental activity summaries with PII redaction.

---

## Safety & Privacy Architecture

```
+-------------------------------------------------------------------+
|                      NEXUS Android Client                         |
|                                                                   |
|  User Text / Screenshot                                           |
|        |                                                          |
|        v                                                          |
|  [1] SafetyGuardrails.detectLocalCrisis()  <-- 100% On-Device     |
|        |     (English, Hindi, Hinglish, Marathi crisis cues)      |
|        |----> Immediate Helpline Card (1098 / 1930 / 14416 / 112) |
|        |                                                          |
|        v                                                          |
|  [2] SafetyGuardrails.redactSensitiveInfo()                       |
|        |     Masks phones, emails, Aadhaar IDs, OTPs, UPI, addr   |
|        v                                                          |
|  [3] <UNTRUSTED_TEXT> Delimiter + Anti-Injection System Prompt    |
|        |                                                          |
|        +-----> OpenRouter / OpenAI HTTPS API (with fallback)      |
|        |                                                          |
|        v                                                          |
|  [4] Error Sanitizer (hides HTTP/billing codes from children)     |
+-------------------------------------------------------------------+
```

- **Zero Permanent Chat Storage:** Checked messages, rewrites, and support chats remain in memory for the current session only and can be wiped anytime via *Clear Session & Reset Local Data*.
- **Accurate Consent Disclosure:** Discloses whether AI requests go via OpenRouter (including free fallback models) or OpenAI, and informs users about automatic on-device PII masking.

---

## Project Structure

```
.
├── apk/
│   └── nexus-debug.apk                 # Ready-to-install debug APK
├── app/src/main/java/com/example/
│   ├── ai/
│   │   ├── AiConfig.kt                 # OpenAI / OpenRouter endpoint & model config
│   │   ├── SafetyGuardrails.kt         # On-device crisis detector, PII masking, helplines, injection defense
│   │   ├── NexusAiService.kt           # Text + multimodal AI service & child-safe error mapping
│   │   ├── ImageEncodingHelper.kt      # Downscales Photo Picker screenshots cleanly
│   │   ├── NexusVisionAndReportAi.kt   # Firebase AI Logic for role check & parent summaries
│   │   └── AppCheckHelper.kt           # Firebase App Check diagnostics
│   ├── data/
│   │   └── OfflineLearningBank.kt      # 10 ethics topics, balanced quiz, 3 interactive stories, helplines
│   ├── monitor/                        # Usage stats & accessibility helper for parental insights
│   ├── ui/
│   │   ├── components/AiConsentDialog.kt
│   │   └── screens/                    # CheckScreen, RewriteScreen, SupportScreen, LearnScreen, Parental screens
│   └── viewmodel/NexusViewModel.kt     # Reactive UI state & offline crisis fallbacks
└── app/src/test/java/com/example/
    └── ExampleUnitTest.kt              # 50-sample safety/PII/injection benchmark + unit tests
```

---

## Bill of Materials (BOM — Budget Cap ≤ ₹5,000)

| Item | Purpose | Estimated Cost (INR) |
|---|---|---|
| Existing Android smartphone (Android 7.0+) for testing & live demo | Runs NEXUS APK | ₹0 (existing student/team phone) |
| Development laptop / school computer | Android Studio / Gradle builds | ₹0 (existing hardware) |
| OpenRouter / OpenAI API pre-paid test credits (with hard spend cap) | AI tone, misinformation, screenshot & chat evaluation during judging | ₹450 (~$5 prepaid cap) |
| Firebase Spark Plan (Auth, Firestore, App Check, AI Logic) | Free tier for role verification & parental sync | ₹0 |
| Printed A3/A4 architecture & helpline poster for exhibition booth | Show & Tell visual aid | ₹200 |
| **Total Estimated Cost** | **Well within ₹5,000 limit** | **₹650** |

---

## Build, Test & Accuracy Verification

### API Keys (AI Studio Secrets / `.env`)
Do not commit real API keys into git. Set one of the following in AI Studio **Secrets** (or local `.env` ignored by git):
- `OPENROUTER_API_KEY=sk-or-v1-...`
- `OPENAI_API_KEY=sk-...`

### Running Unit & 50-Sample Safety Accuracy Tests
```bash
./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
```
`ExampleUnitTest` verifies:
- **50/50 deterministic safety benchmark** (15 EN/HI/MR crisis & threat cues, 15 safe friendly chats with 0 false positives, 10 PII masking cases, 10 prompt-injection payloads)
- **Offline crisis fallback** when AI fails or network is disconnected
- **Quiz integrity** (option C coverage + no double scoring after *New AI Question*)
- **Child-safe error sanitization** (no raw billing/quota strings shown to kids)

### Building or Installing the APK
A pre-built APK is saved at `apk/nexus-debug.apk`. To rebuild locally:
```bash
./gradlew :app:assembleDebug
```

### Installing the Browser Extensions (Chromium & Gecko)
- **Chromium (Chrome / Edge / Brave / Opera):** Open `chrome://extensions`, enable **Developer mode**, click **Load unpacked**, and select `extensions/chromium`.
- **Gecko (Firefox 109+ / Zen / LibreWolf):** Open `about:debugging#/runtime/this-firefox`, click **Load Temporary Add-on…**, and select `extensions/gecko/manifest.json`.

### Opening the Landing Page
Open `landing/index.html` in any browser (or serve `landing/` statically) to explore real-life bullying/scam/crisis examples and try the live Grammarly-style blocker sandbox.

