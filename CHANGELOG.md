# Changelog

All notable changes to input-guard are listed here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added

- The library can be added from JitPack, with nothing to build and no token, under the group id
  `com.github.MohamedSalah-13.input-guard` and the tag as the version, such as `v2.0.1` (see
  Installation in the README). `jitpack.yml` pins the build to Java 17.

## [2.0.1] - 2026-12-01

The guard itself is unchanged since 2.0.0, and upgrading needs no code changes.

### Added

- Releases are published to GitHub Packages, so a project can depend on input-guard without building
  it first: add the repository and a token with `read:packages` (see Installation in the README).
  Publishing a GitHub Release runs a workflow that checks the poms carry the tag's version and
  deploys the parent pom, `input-guard` and `input-guard-scanner` with its `-cli` jar. It can also
  be run by hand for a tag that already exists. `mvn install` from the source still works.

### Fixed

- The scanner's usage message names the jar that runs: `input-guard-scanner-<version>-cli.jar`. It
  still said `input-guard.jar`, which has had no command line since 2.0.0.

## [2.0.0] - 2026-11-27

Everything that changed since 1.1.1. The major version goes up because the scanner moved to its own
artifact, which breaks projects that call it without the new dependency.

### Upgrade notes

- **The scanner is now a separate artifact.** `com.hamzatech.inputguard.scan` (`ProjectScanner`,
  `ScanReport`, `FxmlFixer`, `ScanMain`) moved out of `input-guard` into `input-guard-scanner`. A
  project whose tests call `ProjectScanner` must add it:
  `<artifactId>input-guard-scanner</artifactId>` with `<scope>test</scope>`. The package and every
  class name stay the same, so no code changes.
- The command line is now `java -jar input-guard-scanner-2.0.0-cli.jar <project-dir>`. The
  `input-guard` jar no longer runs with `java -jar`.
- The `input-guard` module no longer exports `com.hamzatech.inputguard.scan`.
- A project the scanner called clean can now fail it, when a field marked `decimal` or `decimal-N` is
  read as a whole number. That field was already broken: typing `12.5` into it made the read fail.

### Changed

- The repository builds two artifacts from one parent pom: `input-guard`, the runtime guard that
  ships with each application, and `input-guard-scanner`, used only in tests and from the command
  line. The application jar shrinks from 72 KB to 34 KB and no longer carries a development tool that
  rewrites files and calls `System.exit`. `mvn install` in the repository installs both.
- `input-guard-scanner` also builds a `-cli` jar that holds the few library classes it uses, so it
  runs with `java -jar` on its own and without JavaFX.

### Added

- The scanner compares each field's marker with how the code reads it. A field that takes a decimal
  point (`decimal`, `decimal-2`, `InputGuard.decimal(field, 2)`) but goes to `Integer.parseInt`,
  `Inputs.integer` or a method that returns an `int` is reported as "marked for decimals but read as
  whole numbers" and fails the check. `--fix` leaves it alone, since only the developer knows which
  side is wrong.
- `Markers.allowsDecimalPoint(styleClasses)` tells whether a set of style classes lets a field take a
  decimal point, decided the same way the guard decides it.
- `Inputs` now throws `InputException` when a field cannot be read as a number. It carries the field
  (`field()`), why (`reason()`: `NOT_A_NUMBER`, `NOT_A_WHOLE_NUMBER` or `TOO_LARGE`) and the text as
  the user wrote it (`text()`), so a screen can show its own message, in Arabic for example, and put
  the cursor back in the field. It extends `IllegalArgumentException` and keeps the same message, so
  existing `catch` blocks are unaffected. `Inputs.parseDecimalOrNull` and `parseLongOrNull` throw it
  too, with no field.

### Fixed

- The scanner follows `extends` from an FXML's controller through the project's own classes. Before,
  a field declared and read in a base controller (a `BaseController` shared by several screens) was
  reported as unmarked even when its FXML marked it, and failed the build. An unmarked one is now
  reported on the FXML, where `--fix` can add the marker, instead of on the base class.
- The scanner's command line exits with `2` and a one-line message when a project folder does not
  exist or cannot be read. Before, it printed a stack trace and exited with `1`, the code that means
  "something was found". Every folder is now checked before any is scanned, so `--fix` no longer
  changes the first project and then fails on a missing second one.

## [1.1.1] - 2026-11-27

Everything that changed since 1.0.1.

### Upgrade notes

- Number fields now accept at most 18 digits before the decimal point unless they say otherwise.
  If a field marked `integer` or `decimal` really needs more, add `max-digits-N` with a larger N (up to 99).
- A table column that is guarded by a style class on the column (rather than by `GuardedCells`)
  and holds `Integer` values should also get `max-digits-9`, so a value that does not fit an
  `Integer` cannot be typed.

### Added

- A `max-digits-N` marker (N from 1 to 99) limits how many digits a field takes before the decimal
  point, for example `styleClass="integer, max-digits-4"` for a year. From code use
  `InputGuard.maxDigits(field, 4)`. It works alongside `integer`, `decimal-N` and `signed`, and
  changing the kind of number keeps it. (#3)

### Changed

- Every number field now stops at 18 digits before the decimal point by default, so whatever it
  holds fits in a `long`. A digit past the limit is refused with the same red flash as a letter,
  and a pasted number that would go past it is refused as a whole. Deleting the decimal point is
  also refused when it would join more digits than the field allows. (#3, #4)
- The editor of a `GuardedCells.integer()` column now takes at most 9 digits, so its value always
  fits an `Integer`. (#3)

### Fixed

- Text the program puts into a field with `setText` is kept as written even when the cursor is in
  that field. Before, a form that loaded a record while the user stood in one of its fields could
  keep showing the previous value (`1,250.00 SAR` was refused) or show the new one altered
  (`1,250.00` became `1250.00`). This applies to date pickers too. (#2)
- Typing a long number into a `GuardedCells.integer()` column no longer fails silently when the edit
  is saved. Before, a value too large for an `Integer` was dropped with no sign to the user. (#3)
- Reading a whole number too long for a `long` now fails with "number too large" instead of the
  misleading "not a whole number". (#3)

## [1.0.1] - 2026-11-27

### Fixed

- On JavaFX 23, an impossible date typed into a date picker (such as `45/13/2026`) was silently
  replaced by the last valid date, without the red flash. It is now flagged the same way as on
  JavaFX 21. (#1)

## [1.0.0] - 2026-11-26

First release. Requires Java 17 and JavaFX 21 or later.

### Added

- One call to `InputGuard.install()` in `Application.start()` guards every window of the
  application, including windows and fields created later.
- Number fields are marked with a style class: `integer` (or `numeric`), `decimal`, `decimal-N` for
  at most N decimal places, `signed` to allow a minus sign, and `free-text` to opt out. Letters are
  refused as they are typed or pasted, with a short red flash.
- Every date picker is guarded with no marker: it refuses characters its date format does not use,
  and flashes when the user leaves a date that cannot exist, such as `99/99/9999`.
- Arabic-Indic digits and the Arabic decimal separator are converted to `0-9` and `.`. A pasted
  `1,250.50` becomes `1250.50`, and a half-typed number is completed when the user leaves the field
  (`12.` becomes `12`, `.5` becomes `0.5`).
- Fields built in code are marked with `InputGuard.integer`, `decimal`, `signed` and `freeText`.
- Editable table columns: `GuardedCells.integer()`, `decimal(scale)`, `decimalAsDouble(scale)` and
  `of(marker, converter)`, or a marker on the column with its own cell factory.
- `Inputs` reads values without the usual traps: an empty field reads as zero (or null with the
  `...OrNull` methods), text that is not a number fails with the field's name, and `Inputs.date`
  includes a date typed but not yet confirmed with Enter.
- `GuardConfig` turns off the flash, leaves date pickers alone, or logs a warning for unmarked
  fields whose names look numeric (also with `-Dinputguard.dev=true`).
- A project scanner lists the fields the code reads as numbers but nobody marked. Run it with
  `java -jar input-guard.jar <project-dir>` (`--fix` adds the missing marker to FXML files,
  `--strict` also fails on fields that only look numeric by name), or add
  `ProjectScanner.scan(Path.of(".")).assertClean()` as a test so the build fails on a new unmarked
  field.
