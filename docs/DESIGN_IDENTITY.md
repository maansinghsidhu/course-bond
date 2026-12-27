# CourseBond — Design Identity (`com.northfield.coursebond`)

## 1. Visual Archetype & Brand Mood
- **Archetype:** **Kiln Terracotta & Mortar Grid**
- **UX Navigation Paradigm:** **Interactive Course Elevation Studio**
- **Mood:** Architectural masonry drafting table meets tactile field gauge. Warm limestone/mortar paper surfaces in Light mode and kiln-charcoal drafting slate in Dark mode, anchored by fired terracotta brick accents (`#A63A2B`) and structural steel/mortar slate (`#5C6B73`).

## 2. Verified WCAG AA (`>= 4.5:1`) Color System
| Token | Light Mode | Dark Mode | Role |
|---|---|---|---|
| `background` / `surface` | `#FAF6F2` | `#1B1512` | Limestone paper / Kiln charcoal canvas |
| `surfaceContainer` | `#F2EAE2` | `#241C18` | Elevated card & parameter dock |
| `surfaceVariant` | `#E8DDD3` | `#302620` | Interactive chips & table zebra bands |
| `onSurface` | `#1E1714` | `#F5EDE6` | Primary text (`~16:1` / `~15.4:1` contrast) |
| `onSurfaceVariant` | `#52463F` | `#D3C4B8` | Secondary labels (`~7.8:1` / `~10.2:1` contrast) |
| `primary` | `#A63A2B` | `#E87B6B` | Kiln Terracotta CTA, active course highlight, brick fill |
| `onPrimary` | `#FFFFFF` | `#3E0D06` | High-contrast text on primary (`5.8:1` / `6.5:1`) |
| `secondary` | `#4E5D65` | `#A8BAC4` | Mortar Slate badges, CMU outlines, steel lintels (`~6.6:1`) |
| `onSecondary` | `#FFFFFF` | `#18242B` | High-contrast text on secondary |
| `tertiary` | `#356347` | `#89C29D` | Grouted rebar cells & bearing verification (`~6.7:1`) |
| `onTertiary` | `#FFFFFF` | `#0B2817` | High-contrast text on tertiary |
| `outline` | `#B8A99D` | `#695A50` | 3/8" mortar joint grid lines & hairline dividers |

- **Material You Dynamic Color:** Supported via an **optional Settings toggle** (default `false` so CourseBond's signature Kiln Terracotta & Mortar Grid palette renders out of the box).

## 3. Typography Pairing & Numeric Precision
- **Display & Body:** Clean geometric sans (`FontFamily.SansSerif` / DM Sans rhythm) with bold architectural section headers (`fontWeight = FontWeight.SemiBold` / `Bold`) and crisp line-height ratios.
- **Technical Metrics & Ratios:** `FontFamily.Monospace` (JetBrains Mono rhythm) with `fontFeatureSettings = "tnum"` applied to every brick/CMU count, mortar bag total, cubic-yard grout volume, lintel bearing dimension, and bid currency line item so values align vertically and never jitter while scrubbing.
- **Font Scaling Resilience:** All layouts wrap or scroll gracefully up to `150%` system `fontScale` without clipping or overlapping controls.

## 4. Signature Interactive Control & Motion
- **Interactive Course Elevation Canvas (`CourseElevationCanvas`)**:
  - Pan/zoom-capable Compose `Canvas` rendering live masonry elevation course-by-course:
    - **Brick units** (Modular, Standard, Queen, King) or **CMU blocks** (`4"`, `6"`, `8"`, `12"` nominal) drawn to true aspect proportion with visible **3/8" mortar joint** gaps (`1/4"` and `1/2"` supported).
    - **Bond Patterns:** Running Bond (half-unit stagger), Stack Bond (aligned vertical head joints), and Flemish Bond (alternating stretchers & headers).
    - **Interactive Openings & Steel Lintels:** Tap openings or add window/door cutouts directly on the elevation to see deducted masonry units, hatched opening voids, and **steel angle / precast concrete lintel** extending `4"`–`8"` bearing onto solid jambs on both sides.
    - **Reinforced CMU Grouted Rebar Cells:** Highlighted sage-grout vertical cells at `16"`, `24"`, `32"`, `48"` O.C. or solid grout, plus dashed horizontal ladder/truss wire courses every 2nd course.

## 5. Native Android Superpowers
1. **Haptic Detent Course Ruler:** A vertical elevation scrubber rail beside the Canvas that snaps to integer masonry courses (`courseHeightInches`) and fires `HapticFeedbackType.TextHandleMove` on every course step.
2. **Adaptive Foldable/Tablet Split-View:** Automatically switches at `>= 600.dp` width to pair the Interactive Course Elevation Canvas on the left with live Mortar-Batch Mixing Ratios & Schedule on the right.
3. **Jetpack Glance Home Screen Widget (`CourseBatchGlanceWidget`):** Resizable, theme-aware widget displaying the active wall name, total masonry units, premixed mortar bag count, and live Type M/S/N/O sand-cement-lime batch ratio.
4. **Static App Shortcuts (`shortcuts.xml`):** Quick-launch actions for *CMU Grout Wall* and *AI Wall Inspector*.
