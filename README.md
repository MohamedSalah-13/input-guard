# Input Guard

Keeps letters out of number and date fields in JavaFX applications, and finds the fields a project forgot to protect.

![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-21%2B-2E7DAF)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white)
![JUnit 5](https://img.shields.io/badge/Tests-JUnit_5-25A162?logo=junit5&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-yellow)
[![JitPack](https://jitpack.io/v/MohamedSalah-13/input-guard.svg)](https://jitpack.io/#MohamedSalah-13/input-guard)

**English** | [العربية](README.ar.md)

<p align="center">
  <img src="docs/screenshots/en/01-refused-letter.png" alt="An invoice form whose Quantity field flashes red after a letter was typed into it" width="368">
</p>
<p align="center"><em>A letter typed into the Quantity field is refused, and the field flashes red.</em></p>

## About

Input Guard is a small library for JavaFX desktop applications. It does two jobs:

1. **A runtime guard** that stops letters being typed into number and date fields in every window of the application, with one line of code.
2. **A project scanner** that reads a project's FXML and Java files, lists the number fields nobody marked, and can fix the FXML files itself.

It is meant for data-entry screens (quantities, prices, amounts, dates) where a stray letter would otherwise surface later as a parse error or a wrong value. It understands Arabic digits and separators.

## Features

- One call, `InputGuard.install()`, guards every window of the application, including windows and fields created later.
- Number fields are marked with a style class: whole numbers, decimals with a fixed number of decimal places, negative numbers, and a limit on the number of digits.
- Every `DatePicker` is guarded with no marker, and flashes red when the user leaves an impossible date in it.
- Arabic-Indic digits and the Arabic decimal separator are converted, and a pasted `1,250.50` is cleaned to `1250.50`.
- Editable table cells are guarded through ready-made cell factories, or a marker on the column.
- `Inputs` reads numbers and dates out of fields without the usual traps: an empty field never throws.
- The project scanner runs from the command line or as a unit test, so the build fails when a new number field has no marker. It is a separate artifact, `input-guard-scanner`, so it never ships inside the application.
- No dependencies besides JavaFX, which each application provides.

## What's New

### 2.0.1

The guard itself is unchanged, and upgrading needs no code changes.

**New**

- Releases are published to GitHub Packages, so a project can use the library without building it first (see [Installation](#installation)).

**Fixes**

- The scanner's usage message names the jar that runs, `input-guard-scanner-<version>-cli.jar`, instead of `input-guard.jar`.

### 2.0.0

**Before upgrading:** the project scanner is now a separate artifact. If your tests call `ProjectScanner`, add `input-guard-scanner` with `<scope>test</scope>` (see [Installation](#installation)). Package and class names are unchanged. The command line is now `java -jar input-guard-scanner-2.0.0-cli.jar`.

**New**

- `Inputs` throws `InputException`, which carries the field, the reason (`NOT_A_NUMBER`, `NOT_A_WHOLE_NUMBER`, `TOO_LARGE`) and the text, so a screen can show its own message and put the cursor back. It is still an `IllegalArgumentException` with the same message.
- The scanner fails a field marked `decimal` or `decimal-2` that the code reads as a whole number, because typing `12.5` there makes the read fail.

**Improvements**

- The application jar shrinks from 72 KB to 34 KB: the scanner, a development tool, no longer ships inside it.
- The scanner's `-cli` jar runs on its own, without JavaFX.

**Fixes**

- A field declared and read in a base controller (`BaseController`) is no longer reported as unmarked when its FXML marks it.
- The scanner's command line exits with `2` and one line, not a stack trace, when a project folder does not exist, and `--fix` no longer changes one project before failing on the next.

### 1.1.1

**New**

- `max-digits-N` limits the digits before the decimal point, for example `styleClass="integer, max-digits-4"` for a year, or `InputGuard.maxDigits(field, 4)` in code.

**Improvements**

- Every number field stops at 18 digits before the decimal point by default, so its value always fits in a `long`. Table cells from `GuardedCells.integer()` stop at 9 digits, so the value always fits an `Integer`.
- Deleting the decimal point is refused when it would join more digits than the field allows.

**Fixes**

- Text the program puts into a field with `setText` is no longer refused or altered when the cursor is in that field.
- A long number typed into an `Integer` table column no longer fails silently when the edit is saved.
- Reading a whole number too large for a `long` now fails with "number too large" instead of "not a whole number".

**Before upgrading:** if a number field really needs more than 18 digits, add `max-digits-N` with a larger N (up to 99).

Older changes are in [CHANGELOG.md](CHANGELOG.md).

## Screenshots

<p align="center">
  <img src="docs/screenshots/en/02-impossible-date.png" alt="The Invoice date field flashing red after the impossible date 45/13/2026 was typed and the user moved on to Save" width="368">
</p>

When the user leaves a date that cannot exist, such as `45/13/2026`, the date picker flashes red instead of JavaFX silently ignoring it.

The images show an example form rendered with the library itself; the data in it is made up.

## Tech Stack

- **Java 17** or later.
- **JavaFX 21** or later, as a `provided` dependency: each application brings its own JavaFX. GitHub Actions runs the test suite on JavaFX 21.0.1, 23.0.2, 25.0.5 and 27.0.1 for every push to `main` and every pull request, and also on Java 17 with JavaFX 21.0.1 ([workflow](.github/workflows/tests.yml)).
- **Maven** to build and install.
- **JUnit 5.11** for the tests.

## Getting Started

### Requirements

- Java 17 or later and JavaFX 21 or later.
- Maven, to build and install the library.

### Installation

There are three ways to get the two artifacts, the guard and the scanner. JitPack is the simplest: nothing to build and no token. Leave out `input-guard-scanner` if the project does not run the scanner as a test.

Use one way per project. JitPack gives the artifacts another group id, so Maven would not notice that the same library is there twice.

#### From JitPack

Add the repository to the project's `pom.xml`:

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>
```

Then the dependencies. The guard ships with the application; the scanner is only for its tests. The version is the tag's name, `v2.0.1` (`2.0.1` works too):

```xml
<dependency>
    <groupId>com.github.MohamedSalah-13.input-guard</groupId>
    <artifactId>input-guard</artifactId>
    <version>v2.0.1</version>
</dependency>
<dependency>
    <groupId>com.github.MohamedSalah-13.input-guard</groupId>
    <artifactId>input-guard-scanner</artifactId>
    <version>v2.0.1</version>
    <scope>test</scope>
</dependency>
```

JitPack builds a version the first time anyone asks for it, so that first download takes a minute or two.

#### From GitHub Packages

Nothing to build, but GitHub Packages asks every Maven client to sign in, even just to read. Once per machine, create a personal access token (classic) with only the `read:packages` scope, and put it in `~/.m2/settings.xml`:

```xml
<settings>
    <servers>
        <server>
            <id>github</id>
            <username>YOUR_GITHUB_USERNAME</username>
            <password>YOUR_TOKEN</password>
        </server>
    </servers>
</settings>
```

Then add the repository to each project's `pom.xml`. The `<id>` must match the server above:

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/MohamedSalah-13/input-guard</url>
    </repository>
</repositories>
```

The repository is public, so a token from any GitHub account works. The dependencies are [below](#the-dependencies-for-github-packages-and-the-source).

#### From the source

Once per machine, from the library folder. This installs both artifacts into the local Maven repository:

```powershell
mvn install
```

To install a particular release, check out its tag first, for example `git checkout v2.0.1`.

#### The dependencies for GitHub Packages and the source

In each project's `pom.xml`:

```xml
<dependency>
    <groupId>com.hamzatech</groupId>
    <artifactId>input-guard</artifactId>
    <version>2.0.1</version>
</dependency>
<dependency>
    <groupId>com.hamzatech</groupId>
    <artifactId>input-guard-scanner</artifactId>
    <version>2.0.1</version>
    <scope>test</scope>
</dependency>
```

**Upgrading from 1.x:** the scanner moved out of `input-guard` into `input-guard-scanner`. A project whose tests call `ProjectScanner` needs the second dependency above; nothing else changes in the code, and the package is still `com.hamzatech.inputguard.scan`.

If the project uses `module-info.java`:

```java
requires com.hamzatech.inputguard;
```

## Usage

### 1. Start the guard

One line in `Application.start()`:

```java
InputGuard.install();
```

From then on:

- every `DatePicker` is guarded automatically, with no marker;
- every `TextField` with a number marker is guarded;
- every table cell whose column has a number marker is guarded.

### 2. Mark the number fields

The marker is a `styleClass` on the field:

| Marker | What the field accepts |
|---|---|
| `integer` or `numeric` | Whole numbers only |
| `decimal` | Numbers with a decimal point |
| `decimal-2` | At most two decimal places (any number instead of 2) |
| `signed` | Added to the above: also allows a minus sign |
| `max-digits-6` | Added to the above: at most six digits before the decimal point (any number from 1 to 99 instead of 6). Without it the limit is 18 |
| `free-text` | Opt-out: the field takes any text and the scanner stops asking about it |

In FXML (several markers are separated by commas):

```xml
<TextField fx:id="qtyField" styleClass="integer"/>
<TextField fx:id="priceField" styleClass="amount-box, decimal-2"/>
<TextField fx:id="offsetField" styleClass="decimal-2, signed"/>
<TextField fx:id="yearField" styleClass="integer, max-digits-4"/>
```

In code:

```java
InputGuard.integer(qtyField);
InputGuard.decimal(priceField, 2);
InputGuard.signed(InputGuard.decimal(offsetField, 2));
InputGuard.maxDigits(InputGuard.integer(yearField), 4);
InputGuard.freeText(vatNumberField);
```

If your fields are built by one method, mark them inside it once, and the scanner understands that every field it returns is marked:

```java
private static TextField numberField() {
    TextField field = new TextField();
    InputGuard.decimal(field, 2);
    return field;
}
```

### 3. Table cells

```java
qtyColumn.setCellFactory(GuardedCells.integer());             // Integer column
priceColumn.setCellFactory(GuardedCells.decimal(2));          // BigDecimal column
weightColumn.setCellFactory(GuardedCells.decimalAsDouble(3)); // Double column
```

Or keep your current cell factory and put the marker on the column itself: `<TableColumn styleClass="decimal-2"/>`.

`GuardedCells.integer()` accepts at most 9 digits, so the value always fits an `Integer`. If you put the marker on a column of `Integer` values, add `max-digits-9` with it.

### 4. Reading values

```java
BigDecimal price = Inputs.decimal(priceField);             // empty field = zero
BigDecimal discount = Inputs.decimalOrNull(discountField); // empty field = null
int qty = Inputs.integer(qtyField);
LocalDate date = Inputs.date(datePicker);                  // includes a date typed but not confirmed with Enter
```

An empty field never throws. Text that is not a number at all (such as `12abc`) throws an `InputException` naming the field, because quietly turning it into zero would hide a real mistake. It carries the field, the reason and the text, so the screen can say what is wrong in its own words and put the cursor back:

```java
try {
    invoice.setQuantity(Inputs.integer(qtyField));
} catch (InputException e) {
    showError(switch (e.reason()) {
        case NOT_A_NUMBER -> "Type a number";
        case NOT_A_WHOLE_NUMBER -> "Type a whole number";
        case TOO_LARGE -> "The number is too large";
    });
    e.field().requestFocus();
}
```

`InputException` extends `IllegalArgumentException`, so code that already catches that keeps working.

## What the Guard Does

- Refuses a character that is not allowed as soon as it is typed, and covers pasting too.
- Converts Arabic digits `٠-٩` to `0-9`, and `,` and `٫` to `.` in decimal fields.
- Pasting `1,250.50` gives `1250.50`. Pasting text that contains letters is refused as a whole.
- Accepts at most 18 digits before the decimal point, or the number set by `max-digits-N`, so the user cannot type a number that does not fit in a `long`. An extra digit is refused with the flash like any refused character, and so is deleting the decimal point when that would join more digits than the limit.
- Completes a half-typed number when the user leaves the field: `12.` becomes `12` and `.5` becomes `0.5`.
- Flashes a date field red when the user leaves it holding an impossible date such as `99/99/9999`, because JavaFX silently ignores that text.
- Flashes briefly when it refuses a character, so the user does not think the keyboard is broken.

What it does **not** do, on purpose:

- It does not check text the program sets itself with `setText`, even when the cursor is in the field at that moment (such as a screen loading a record while the user stands in one of its fields). Only what the user types or pastes is restricted.
- It does not touch a field that has its own `TextFormatter`.
- It does not restrict a `DatePicker` whose format contains month names, such as `15 Mar 2026`.
- It does not allow a minus sign without `signed`.

## Configuration

```java
InputGuard.install(new GuardConfig()
        .feedback(false)      // no red flash
        .guardDates(false)    // leave date fields alone
        .devWarnings(true));  // log a warning for an unmarked field whose name suggests a number
```

Development warnings can also be turned on by running the application with `-Dinputguard.dev=true`.

## Project Scanner

### From the command line

```powershell
java -jar input-guard-scanner\target\input-guard-scanner-2.0.1-cli.jar J:\java\git\my-project
```

The `-cli` jar carries everything it needs. It runs on Java 17 or later and does not need JavaFX. Options:

| Option | What it does |
|---|---|
| `--fix` | Adds the missing `styleClass` to the FXML fields the code reads as numbers |
| `--strict` | Also fails on fields that only look numeric by their name |
| `--no-install-check` | Does not require a call to `InputGuard.install()` |

Exit code `0` when the project is clean, `1` when something was found, and `2` when the scan could not run: a usage error, or a project folder that does not exist or cannot be read. Every folder is checked before any is scanned, so `--fix` never changes one project and then stops on the next.

After `--fix`, review the change with `git diff` before committing. The fix touches only the `styleClass` attribute and changes nothing else in the file.

### As a test that fails the build

With `input-guard-scanner` as a test dependency (see [Installation](#installation)), add this test to each project, and no new number field will get through without a marker:

```java
class InputGuardCheckTest {
    @Test
    void numericFieldsAreGuarded() {
        ProjectScanner.scan(Path.of(".")).assertClean();
    }
}
```

In a multi-module project, when `InputGuard.install()` is in another module:

```java
ProjectScanner.scan(Path.of("."), new ProjectScanner.Options(false)).assertClean();
```

### How it knows a field holds a number

From how the code uses the field, not from its name:

- its text goes to `Integer.parseInt`, `new BigDecimal` and the like, directly or through a variable;
- its text goes to one of the project's own methods that ends in a number conversion, such as `Ui.parseNumber(...)`. The scanner recognises these methods by what their body does, and follows calls from one to another;
- the result type decides the suggested marker: `int` and `Integer` mean `integer`, `BigDecimal` and `double` mean `decimal`;
- the field may be declared and read in a base class the controller extends, such as a `BaseController` shared by several screens. The scanner follows `extends` through the project's own classes.

Fields whose name alone suggests a number (such as `totalAmountField`) appear in a second list for review, and fail the build only with `--strict`.

The scanner also checks that the marker agrees with how the field is read. A field marked `decimal` or `decimal-2` that the code reads as a whole number (`Integer.parseInt`, `Inputs.integer`, or a method that returns an `int`) fails the build, because typing `12.5` into it makes that read fail. Fix it by hand: mark the field `integer`, or read it as a decimal. The other way round, an `integer` field read as a `BigDecimal`, is fine and is not reported.

### Scanner limits

The scanner reads the source text and does not compile it, so:

- it can miss a field read in a way it does not know: `bindBidirectional` with a converter, a value saved from a table cell, or a `ComboBox` editor;
- it fixes FXML files only. For fields built in code it reports the place and the line to add, and you edit them by hand;
- it does not know whether a field needs negative values. Add `signed` yourself where needed;
- after a false alarm, put `free-text` on the field.

## Publishing a Release

Publishing a GitHub Release for a tag runs the [Publish workflow](.github/workflows/publish.yml), which deploys the parent pom, `input-guard` and `input-guard-scanner` (with its `-cli` jar) to GitHub Packages. It first checks that the poms carry the tag's version, and stops if they do not. To publish a tag that already exists, run the workflow by hand from the Actions tab and give it the tag.

To publish from a machine instead, add a `<server>` with the id `github` to `~/.m2/settings.xml` as above, with a token that has the `write:packages` scope, check out the tag, and run the command below. It names the repository itself, so it also works for tags made before the poms named it, such as `v2.0.0`:

```powershell
mvn deploy "-DaltDeploymentRepository=github::https://maven.pkg.github.com/MohamedSalah-13/input-guard"
```

GitHub Packages publishes a version only once: deploying the same version again is refused.

JitPack needs no publishing step: it builds the pushed tag by itself, with the Java version in [jitpack.yml](jitpack.yml).

## License

Released under the MIT License. See [LICENSE](LICENSE).
