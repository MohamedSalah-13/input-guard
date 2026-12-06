# Project Status

- **Last reviewed:** 2026-12-06 (what changed since 2026-12-01 and the open items only; the rest as reviewed on 2026-11-27)
- **Commit:** beba91f (main; the latest tag, `v2.0.1`, is 9d81bc9)
- **Summary:** 22 done · 1 in progress · 0 remaining

Sources: `README.md`, `CHANGELOG.md`, `docs/REVIEW.md` (the review of 1.0.1, whose weaknesses and
recommendations serve as the plan), git history and the code. Open GitHub issues: #17–#27 and #29; no
open pull requests, no unmerged branches, no `TODO`/`FIXME` markers, no disabled tests. The CI on `main`
at beba91f: 98 tests pass, none skipped, on JDK 17 with JavaFX 21.0.1 and on JDK 25 with JavaFX 21.0.1,
23.0.2, 25.0.5 and 27.0.1
([run 46609535786](https://github.com/MohamedSalah-13/input-guard/actions/runs/46609535786)). The tests
were not run locally for this review. Releases: `v1.1.1`, `v2.0.0` and `v2.0.1` (Latest), each with a
GitHub Release. `main` is four commits past `v2.0.1`: documentation and `jitpack.yml` only, no Java
source, listed under `[Unreleased]` in `CHANGELOG.md`.

Since the 2.0 work the code lives in two modules. Paths below use `guard/` for
`input-guard/src/main/java/com/hamzatech/inputguard/` and `scanner/` for
`input-guard-scanner/src/main/java/com/hamzatech/inputguard/scan/`.

## Done
- [x] One-call runtime guard for every window, including later windows and fields — `guard/InputGuard.java`
- [x] Number markers `integer`/`numeric`, `decimal`, `decimal-N`, `signed`, `free-text`, in FXML and in code — `guard/Markers.java`, `guard/FieldSpec.java`
- [x] `max-digits-N`, 18 digits by default, and deleting the point kept within the limit (1.1.0, 1.1.1; review 🟠 "no digit limit") — `guard/NumberRule.java`, commits bc8568c, 4122298
- [x] Every `DatePicker` guarded with no marker, impossible date flagged, also on JavaFX 23 (1.0.1) — `guard/InputGuard.java`, commit f960293
- [x] Arabic-Indic digits, Arabic separators and pasted `1,250.50` cleaned — `guard/NumberRule.java`, `guard/Digits.java`
- [x] Table cells: `GuardedCells.integer/decimal/decimalAsDouble/of`, and a marker on the column; `integer()` capped at 9 digits so it never overflows silently — `guard/GuardedCells.java`
- [x] `Inputs` readers: empty field never throws, `...OrNull`, `date` includes unconfirmed text, "number too large" message — `guard/Inputs.java`
- [x] `GuardConfig`: feedback, guardDates, devWarnings, `-Dinputguard.dev=true` — `guard/GuardConfig.java`
- [x] Project scanner: CLI with `--fix`, `--strict`, `--no-install-check`, and `assertClean()` as a test — `scanner/ProjectScanner.java`, `scanner/ScanMain.java`, `scanner/FxmlFixer.java`
- [x] Text the program sets with `setText` kept while the field is focused (review 🔴) — `guard/InputGuard.java`, commit 1708b9c
- [x] Version tagged: `v1.1.1` on origin (review 🟠 "no tag") — `git tag`
- [x] GitHub presentation: English README with Arabic copy, MIT LICENSE, CHANGELOG, repository topics (review 🟡) — `README.md`, `README.ar.md`, `LICENSE`, `CHANGELOG.md`
- [x] Scanner fails a field marked for decimals that the code reads as a whole number (review 🟠, recommendation 3) — `scanner/ProjectScanner.java`, `scanner/ScanReport.java` (`MARKER_MISMATCH`), PR #7
- [x] Scanner follows `extends` from an FXML controller into its base classes (review 🟠, recommendation 3) — `scanner/ProjectScanner.java` (`withAncestors`, `superclass`), PR #8
- [x] Scanner CLI exits with 2 and one line for a missing or unreadable folder, and checks every folder before `--fix` touches any (review 🟡) — `scanner/ScanMain.java`, PR #9
- [x] `Inputs` throws `InputException` carrying `field()`, `reason()` and `text()`, still an `IllegalArgumentException` with the same message (review 🟡) — `guard/InputException.java`, PR #10
- [x] Scanner moved out of the runtime jar into its own module and artifact, `input-guard-scanner`, with a standalone `-cli` jar; runtime jar 72 KB → 34 KB (review 🟡) — `pom.xml`, `input-guard/pom.xml`, `input-guard-scanner/pom.xml`, PR #11
- [x] Released 2.0.0: tag `v2.0.0`, CHANGELOG `[2.0.0] - 2026-11-27`, What's New in both READMEs — `git tag`, `CHANGELOG.md`
- [x] Test gaps closed (review 🟡): `ScanMain` (PR #9), `Inputs.date` and every `GuardConfig` switch (PR #12), `GuardedCells.decimalAsDouble` (PR #13) — `input-guard-scanner/src/test/.../ScanMainTest.java`, `input-guard/src/test/.../GuardConfigTest.java`, `InputsTest.java`, `InputGuardFxTest.java`
- [x] CI on JavaFX 21.0.1, 23.0.2, 25.0.5, 27.0.1 (JDK 25) and JavaFX 21.0.1 on JDK 17, Windows runners (REVIEW.md recommendation 2) — `.github/workflows/tests.yml`, PR #6. First real run on 2026-12-01, a re-run of the latest `main` run once the Actions minutes had reset: all five jobs passed, `EndToEndTest` included ([run 46055218718](https://github.com/MohamedSalah-13/input-guard/actions/runs/46055218718), attempt 2). Closed #28
- [x] Released 2.0.1: tag `v2.0.1`, CHANGELOG `[2.0.1] - 2026-12-01`, What's New in both READMEs. It brings the scanner's usage message that names the `-cli` jar (PR #31); the guard's sources are the same as in 2.0.0 — `scanner/ScanMain.java`, `CHANGELOG.md`
- [x] Distribution through JitPack, with no token, now that the repository is public. JitPack built `v2.0.1` as it is, and a throwaway project with an empty local repository and no `settings.xml` resolved `input-guard` and `input-guard-scanner` from it, ran the scanner as a test, and failed when a marker was removed. `jitpack.yml` pins Java 17, JitPack's current default — `jitpack.yml`, `README.md` (Installation), PR #32

## In progress
- [ ] Distribution through GitHub Packages — merged in PR #15: the poms deploy there, and a Publish workflow runs on each GitHub Release or by hand for a tag. The deploy names the repository on the command line, so the `v2.0.0` tag, which predates it, could be published too. First publish on 2026-12-01: the workflow, run by hand for `v2.0.0`, checked out 20effb4, matched the pom version and deployed all three artifacts ([run 46571749711](https://github.com/MohamedSalah-13/input-guard/actions/runs/46571749711)). The maintainer sees `input-guard`, `input-guard-parent` and `input-guard-scanner` on the Packages page; the `gh` token here lacks `read:packages`, so their contents were not checked. `v2.0.1` was the first release to start the workflow by itself, and all three artifacts deployed ([run 46596761221](https://github.com/MohamedSalah-13/input-guard/actions/runs/46596761221)); 2.0.1 has not been looked up on the Packages page yet. Still missing: a project that resolves them from GitHub Packages with a `read:packages` token. A consuming project built against a local deploy and against `mvn install` works — `pom.xml` (`distributionManagement`), `.github/workflows/publish.yml`, `README.md` (Installation, Publishing a Release) — source: REVIEW.md 🟠 — tracked in #29

## Remaining
- Nothing from the declared plan. What is still open from `docs/REVIEW.md` is tracked as GitHub issues:
  - Features (`enhancement`): #17 `digits-N` marker, #18 value ranges, #19 `Spinner` and `ComboBox`, #20 padding decimals on leave, #21 `Inputs.required`, #22 a text hint with the flash, #23 the scanner reporting unguarded numeric table columns.
  - Not yet verified (`help wanted`): #25 a real consuming application and the scanner on a large project, #26 the module path and `jpackage`, #27 Linux and macOS.

## Open questions
- Should the scanner also fail an `integer` field read with `Integer.parseInt` that has no `max-digits-9`? The field takes 18 digits by default, so a 10-digit entry makes the read fail. Reporting it would fail most existing projects at once. Discussed in #24.

## History
- 2026-11-27 (12ea190): First status review. Since the 1.0.1 review: setText fix, digit limit, v1.1.1 tag, English README, LICENSE, CHANGELOG.
- 2026-11-27 (8b98ed3): PRs #6–#13 merged. Done since the last review: marker vs read check, base-controller tracking, CLI exit code, `InputException`, scanner split into its own module (2.0.0), and every listed test gap. CI is merged but blocked by Actions billing until 2026-12-01. New: the 2.0.0 release is pending.
- 2026-11-27 (release): 2.0.0 released and tagged `v2.0.0`; nothing remains from the declared plan.
- 2026-11-27 (feat/github-packages): distribution moved to GitHub Packages; waiting on the first publish.
- 2026-11-27 (080f729): PR #15 merged; publishing can now handle the `v2.0.0` tag. Counts unchanged: CI and the first package publish both wait on the Actions minutes reset on 2026-12-01, or a manual `mvn deploy`.
- 2026-11-27 (issues): what remained from `docs/REVIEW.md` became issues #17–#29; the two in-progress items link to #28 and #29.
- 2026-12-01 (7da3eb7): the Actions minutes reset. The CI ran for the first time and passed in all five jobs (#28 closed), and the Publish workflow published `v2.0.0` to GitHub Packages. #29 stays open until a project resolves the packages from there.
- 2026-12-01 (9d81bc9): the scanner usage message fixed (PR #31) and 2.0.1 released: tag `v2.0.1`, the CI green on it in all five jobs, GitHub Release published, and the Publish workflow started by that release succeeded. #29 unchanged.
- 2026-12-01 (public): the repository became public, after a search of the whole history, the Actions logs, the issues and the pull requests found no secrets. Actions minutes no longer limit the CI. #29 unchanged.
- 2026-12-01 (feat/jitpack): the library is documented on JitPack and its build pinned to Java 17. `v2.0.1` needed no new release. #29 is about GitHub Packages and is unchanged.
- 2026-12-06 (beba91f): PR #32 (JitPack) is merged and the CI is green on `main` in all five jobs. No commits, issues or comments since 2026-12-01; counts unchanged. #29 still waits on a project that resolves the packages from GitHub Packages, and the `gh` token here still lacks `read:packages`.
