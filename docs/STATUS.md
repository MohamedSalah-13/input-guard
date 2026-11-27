# Project Status

- **Last reviewed:** 2026-11-27
- **Commit:** 12ea190 (main)
- **Summary:** 12 done · 3 in progress · 5 remaining

Sources: `README.md`, `CHANGELOG.md`, `docs/REVIEW.md` (the review of 1.0.1, whose weaknesses and
recommendations serve as the plan), git history and the code. No GitHub issues or open pull requests,
no `TODO`/`FIXME` markers, no disabled tests. Build and tests were not run for this review.

## Done
- [x] One-call runtime guard for every window, including later windows and fields — `src/main/java/com/hamzatech/inputguard/InputGuard.java`
- [x] Number markers `integer`/`numeric`, `decimal`, `decimal-N`, `signed`, `free-text`, in FXML and in code — `Markers.java`, `FieldSpec.java`
- [x] `max-digits-N`, 18 digits by default, and deleting the point kept within the limit (1.1.0, 1.1.1; review 🟠 "no digit limit") — `NumberRule.java:12`, commits bc8568c, 4122298
- [x] Every `DatePicker` guarded with no marker, impossible date flagged, also on JavaFX 23 (1.0.1) — `InputGuard.java:361`, commit f960293
- [x] Arabic-Indic digits, Arabic separators and pasted `1,250.50` cleaned — `NumberRule.java`, `Digits.java`
- [x] Table cells: `GuardedCells.integer/decimal/decimalAsDouble/of`, and a marker on the column; `integer()` capped at 9 digits so it never overflows silently — `GuardedCells.java`, `InputGuardFxTest.java:460`
- [x] `Inputs` readers: empty field never throws, `...OrNull`, `date` includes unconfirmed text, "number too large" message — `Inputs.java:135`
- [x] `GuardConfig`: feedback, guardDates, devWarnings, `-Dinputguard.dev=true` — `GuardConfig.java`
- [x] Project scanner: CLI with `--fix`, `--strict`, `--no-install-check`, and `assertClean()` as a test — `scan/ProjectScanner.java`, `scan/ScanMain.java`, `scan/FxmlFixer.java`
- [x] Text the program sets with `setText` kept while the field is focused (review 🔴) — `InputGuard.java:293`, commit 1708b9c
- [x] Version tagged: `v1.1.1` on origin (review 🟠 "no tag") — `git tag`
- [x] GitHub presentation: English README with Arabic copy, MIT LICENSE, CHANGELOG, repository topics (review 🟡) — `README.md`, `README.ar.md`, `LICENSE`, `CHANGELOG.md`

## In progress
- [ ] CI on JavaFX 21.0.1, 23.0.2, 25.0.5, 27.0.1 (JDK 25) and JavaFX 21.0.1 on JDK 17, Windows runners — workflow written on branch `ci/javafx-matrix`; not yet run on GitHub — `.github/workflows/tests.yml` — source: REVIEW.md recommendation 2
- [ ] Distribution — tag exists, but every machine still needs `git checkout` + `mvn install`; no JitPack or GitHub Packages, repository is private — `README.md:91`, `pom.xml`
- [ ] Test gaps (review 🟡) — `GuardedCells.integer()` is now tested; still no test for `Inputs.date`, `ScanMain`, `GuardConfig` switches or `GuardedCells.decimalAsDouble` — `src/test/`

## Remaining
- [ ] Scanner: warn when the marker contradicts how the field is read (`decimal-2` read by `Integer.parseInt` passes as clean) — `ProjectScanner.java:176` — source: REVIEW.md 🟠, recommendation 3
- [ ] Scanner: follow `extends` so a field declared and read in a base controller is not reported as unmarked — source: REVIEW.md 🟠, recommendation 3
- [ ] Scanner CLI: a missing folder gives a stack trace and exit 1 instead of the documented 2 — `ProjectScanner.java:124`, `ScanMain.java:46` — source: REVIEW.md 🟡
- [ ] `Inputs` errors carry the field so the app can show its own message and move focus (still a plain `IllegalArgumentException` with English text) — `Inputs.java:36` — source: REVIEW.md 🟡
- [ ] Move the scanner out of the runtime jar (it is exported from the library module and is the jar's main class) — `module-info.java`, `pom.xml:59` — source: REVIEW.md 🟡

## Open questions
- Are the product ideas in `docs/REVIEW.md` (`digits-N`, value ranges, `Spinner`/`ComboBox`, padding decimals, a hint with the flash, unguarded table columns) part of the plan? They are not counted above.
- Will the repository stay private? That decides between JitPack and GitHub Packages for distribution.
- `v1.1.1` points to 9263c36, before the changelog, README and LICENSE commits. The code is the same; is that intended?

## History
- 2026-11-27 (12ea190): First status review. Since the 1.0.1 review: setText fix, digit limit, v1.1.1 tag, English README, LICENSE, CHANGELOG.
