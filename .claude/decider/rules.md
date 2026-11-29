# Decider rules

- **Posture**: solo. Smallest shippable slice, iterate. The `sellsnap-release` skill ships to Play internal testing and TestFlight and submits the App Store version for review; promoting on Play is manual.
- **Users**: people selling second-hand items on OLX marketplaces (UA, PL, PT, RO, BG, KZ). Audience is small, so no live A/B testing; prompt and model changes are verified with a local batch run.
- **Collaborators**: none. The OLX partner API is the only external contract; changes to how it is called are not cross-team but are checked with the `olx-api-verify` skill.
- **Stack constraints**: Kotlin Multiplatform + Compose Multiplatform. Android, iOS, desktop and web build from `composeApp/src/commonMain`; platform code lives only in the platform source sets. Every feature works on every window size and for every connected OLX account (`AGENTS.md` rule 11).
- **Non-negotiables**: reuse `designsystem/` components; user-facing strings via resources, never `String.format`; git and compile rules as written in `AGENTS.md` (Git).
- **Tie-breaker override**: position 2 is "fastest to ship", position 3 is "easiest to undo".
- **Copy**: English base in `composeApp/src/commonMain/composeResources/values/strings.xml`; 7 other locales are filled by the `localize` agent, so flag `needs-translation` and name the keys.
