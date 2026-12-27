# CourseBond (`com.northfield.coursebond`)

**Offline structural masonry course calculator, live bond elevation visualizer, and yard-order estimator for bricklayers and CMU masons.**

## Key Capabilities
- **Interactive Course Elevation Studio:** Zoomable Compose Canvas rendering live Running, Stack, and Flemish bonds for Modular, Standard, Queen, and King bricks plus 4", 6", 8", and 12" CMU blocks with exact 3/8" (or 1/4" / 1/2") mortar joints.
- **Opening Deductions & Lintel Bearing:** Add windows or doors on the elevation to deduct masonry units and compute steel angle, precast, or bond-beam lintel lengths with 4"–8" jamb bearings.
- **Mortar Batch & Core Grout Math:** Converts wall geometry into 70-lb and 80-lb premixed bags, ASTM C270 Type M/S/N/O bulk Portland/Lime/Sand ratios, reinforced CMU core-fill grout cubic yards, and 10-ft horizontal wire reinforcement rolls.
- **Native Android Superpowers:** Haptic Detent Course Ruler, Adaptive Foldable/Tablet Split-View pairing elevation with live mortar ratios, Jetpack Glance Home Screen Widget, and App Shortcuts.
- **Pro Tools (Google Play Billing v8):** Gemini 2.5 Flash multimodal wall photo bond & repointing assessor via zero-permission Photo Picker, branded client PDF masonry bids, ASTM Type M/S/N/O matrix, custom regional unit presets, and optional Google Sign-In + Cloud Firestore backup.

## Privacy & Offline Architecture
- Works 100% offline with zero ads and zero mandatory sign-up wall.
- Zero sensitive runtime permissions; photo inspection uses Android's system Photo Picker.

## Build
```bash
./gradlew assembleDebug
```
