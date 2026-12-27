# CourseBond (`course-bond`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #34 of 150 (Wave 2 · Position #4/30)
- **Package ID:** `com.northfield.coursebond`
- **Google Play Title (`<= 30` chars):** `CourseBond: Brick & CMU Calc`
- **Cluster & Pillar:** `A2` — Civil, Exterior, Concrete, Framing, Roofing & Landscape Contractors (Pillar A — Field Trade & Solo-Business Estimators/Inspectors)
- **Research Rubric Score:** **88/100**
- **Firebase Blaze Project:** `fleet-03-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `course-bond-2k04z`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `course-bond`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#course-bond`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Brick, CMU block, mortar bag, core-grout & lintel course calculator.
- **Competitor Gap Verified:** Masonry calculators on Play Store are dominated by generic multi-trade apps that use crude wall-area division without accounting for 3/8" mortar joint geometry, bond pattern half-brick waste, CMU core-grout volume, or lintel bearing lengths—and lock basic block counts behind ad-heavy screens. CourseBond provides structural masonry course math and interactive bond visualization offline.
- **Primary ASO Keyword:** `brick and block calculator`
- **Secondary ASO Keywords:** `cmu block calculator`, `mortar bag estimator`, `masonry course calculator`, `lintel sizing calc`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Interactive Course Elevation Studio**
- **Design Archetype:** Kiln Terracotta & Mortar Grid
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#FAF6F2` · Dark Surface: `#1B1512`
  - Primary Accent: `#A63A2B` · Secondary Accent: `#5C6B73`
- **Typography Pairing:** DM Sans + JetBrains Mono (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Interactive Course Elevation Canvas rendering live brick/CMU running or stack bonds, 3/8" mortar joints, opening cutouts, steel lintel bearings, and grouted rebar cells
- **Native Android Superpower:** Haptic Detent Course Ruler & Adaptive Foldable/Tablet Split-View layout pairing full wall bond elevation with live mortar-batch mixing ratios plus Glance Widget for current batch ratio
- **Permissions Policy:** None (zero sensitive runtime permissions; use zero-permission Android Photo Picker where image import is needed)

## 3. Core Pure-Kotlin Domain Engine
Calculates modular/standard/queen/king brick and 4"/6"/8"/12" CMU block counts including exact 3/8" mortar joint thickness; bond-pattern waste (running, stack, Flemish); Type M/S/N/O 70-lb and 80-lb premixed mortar bag counts plus bulk sand-to-Portland/lime ratios; cubic yards of core-fill grout for reinforced CMU cells; 10-ft horizontal ladder/truss wire reinforcement rolls every 2nd course; and steel angle or precast concrete lintel length with minimum 4"-8" bearing per jamb.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline brick, CMU block, mortar bag, core grout, and lintel calculator with zero ads or sign-in wall
- Zoomable Running/Stack Bond Elevation Canvas with tap-to-place openings and live lintel bearing zones
- Exact 3/8" mortar joint geometry and Type M/S/N/O bag or bulk sand-cement mix converter
- Instant plain-text & CSV masonry yard order export for brickyards

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`coursebond_pro_monthly`): `$3.99/mo`
  - Annual Subscription (`coursebond_pro_yearly`): `$27.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`coursebond_pro_lifetime`): `$49.99`
- **Pro Features:**
- Firebase AI Logic (gemini-2.5-flash) existing wall photo bond-type & mortar repointing quantity estimator via Photo Picker
- Multi-device cloud backup & crew sync via Firebase Auth (Google Sign-In + Identity Platform) and Named Cloud Firestore DB
- Branded client-ready PDF masonry bid & structural reinforcement schedule with custom scaffold/labor rates
- Multi-wall project history, custom regional brick/CMU unit presets, and mortar-type comparison matrix
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Multimodal Wall Bond & Repointing Assessor via Firebase AI Logic (gemini-2.5-flash): pick a photo of an existing brick or CMU wall via Photo Picker to classify bond pattern, nominal unit dimension, and tuckpointing mortar condition into structured repair/build JSON quantities.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`users/{uid}/masonry_projects`, `users/{uid}/masonry_projects/{projectId}/walls`, `users/{uid}/unit_mortar_presets`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `android-qa-testing`
- `android-release-aso`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-cmu-wall-grout-calc.yaml`
- `.maestro/02-brick-opening-lintel-deduct.yaml`
- `.maestro/03-pro-pdf-masonry-bid.yaml`
