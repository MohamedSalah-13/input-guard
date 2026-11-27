package com.hamzatech.inputguard.scan;

import java.nio.file.Path;
import java.util.List;

/** What {@link ProjectScanner} found in one project. */
public final class ScanReport {

    public enum Kind {
        /** {@code InputGuard.install()} is never called, so nothing is guarded at runtime. */
        GUARD_NOT_INSTALLED,
        /** The code reads the field as a number, but the field carries no marker. Fails the check. */
        NUMERIC_UNMARKED,
        /**
         * The field's marker lets the user type a decimal point, but the code reads the field as a whole
         * number, so {@code 12.5} makes that read fail. Fails the check.
         */
        MARKER_MISMATCH,
        /** Only the field's name suggests a number. Reported for review, does not fail the check. */
        SUSPECT_BY_NAME
    }

    /**
     * @param file     the FXML file, or the Java file when the field is created in code
     * @param marker   the style class to add, or null when the scanner cannot tell; for a
     *                 {@link Kind#MARKER_MISMATCH}, the marker that matches how the code reads the field
     * @param evidence where and how the code reads the field as a number; for a
     *                 {@link Kind#MARKER_MISMATCH}, also the marker the field has now
     * @param fixable  true when {@link FxmlFixer} can add the marker itself
     */
    public record Finding(Kind kind, Path file, int line, String fieldId, String marker, String evidence,
                          boolean fixable) {
    }

    private final Path root;
    private final int fxmlFiles;
    private final int javaFiles;
    private final int textFields;
    private final int textFieldsInCode;
    private final int guardedFields;
    private final int freeTextFields;
    private final int datePickers;
    private final List<Finding> findings;

    ScanReport(Path root, int fxmlFiles, int javaFiles, int textFields, int textFieldsInCode, int guardedFields,
               int freeTextFields, int datePickers, List<Finding> findings) {
        this.root = root;
        this.fxmlFiles = fxmlFiles;
        this.javaFiles = javaFiles;
        this.textFields = textFields;
        this.textFieldsInCode = textFieldsInCode;
        this.guardedFields = guardedFields;
        this.freeTextFields = freeTextFields;
        this.datePickers = datePickers;
        this.findings = List.copyOf(findings);
    }

    public Path root() {
        return root;
    }

    public int fxmlFiles() {
        return fxmlFiles;
    }

    public int javaFiles() {
        return javaFiles;
    }

    /** Text fields declared in FXML. */
    public int textFields() {
        return textFields;
    }

    /** Text fields created in Java code with {@code new TextField(...)}. */
    public int textFieldsInCode() {
        return textFieldsInCode;
    }

    /** Text fields that carry a numeric marker. */
    public int guardedFields() {
        return guardedFields;
    }

    /** Text fields explicitly marked {@code free-text}. */
    public int freeTextFields() {
        return freeTextFields;
    }

    public int datePickers() {
        return datePickers;
    }

    public List<Finding> findings() {
        return findings;
    }

    public List<Finding> findings(Kind kind) {
        return findings.stream().filter(f -> f.kind() == kind).toList();
    }

    /**
     * True when the guard is installed, no field the code reads as a number is unmarked, and no field
     * marked for decimals is read as a whole number.
     */
    public boolean isClean() {
        return isClean(false);
    }

    /** @param strict also count the fields that are only suspected by name */
    public boolean isClean(boolean strict) {
        return findings.stream().noneMatch(f -> strict || f.kind() != Kind.SUSPECT_BY_NAME);
    }

    /** For a unit test: fails with the full report when the project is not clean. */
    public void assertClean() {
        if (!isClean()) {
            throw new AssertionError("\n" + toText());
        }
    }

    public String toText() {
        StringBuilder b = new StringBuilder();
        b.append("Input Guard scan: ").append(root).append('\n');
        b.append("  FXML files: ").append(fxmlFiles).append(", Java files: ").append(javaFiles).append('\n');
        b.append("  Text fields in FXML: ").append(textFields)
                .append(" (numeric marker: ").append(guardedFields)
                .append(", free-text: ").append(freeTextFields).append(")\n");
        b.append("  Text fields created in code: ").append(textFieldsInCode).append('\n');
        b.append("  Date pickers: ").append(datePickers).append(" (guarded automatically at runtime)\n");

        if (!findings(Kind.GUARD_NOT_INSTALLED).isEmpty()) {
            b.append("\n  [MISSING] InputGuard.install() is never called, so nothing is guarded at runtime.\n");
        }
        List<Finding> confirmed = findings(Kind.NUMERIC_UNMARKED);
        if (!confirmed.isEmpty()) {
            b.append("\n  Numeric fields without a marker: ").append(confirmed.size())
                    .append("  (the code reads them as numbers)\n");
            for (Finding f : confirmed) {
                b.append("    ").append(location(f)).append("  ").append(f.fieldId());
                if (f.file().toString().endsWith(".fxml")) {
                    b.append("  -> styleClass=\"").append(f.marker()).append('"');
                } else {
                    b.append("  -> InputGuard.").append(f.marker()).append('(').append(f.fieldId()).append(')');
                }
                b.append("  [").append(f.evidence()).append(']');
                if (!f.fixable()) {
                    b.append("  (fix by hand)");
                }
                b.append('\n');
            }
        }
        List<Finding> mismatches = findings(Kind.MARKER_MISMATCH);
        if (!mismatches.isEmpty()) {
            b.append("\n  Marked for decimals but read as whole numbers: ").append(mismatches.size())
                    .append("  (typing 12.5 makes the read fail: mark the field \"integer\","
                            + " or read it as a decimal)\n");
            for (Finding f : mismatches) {
                b.append("    ").append(location(f)).append("  ").append(f.fieldId())
                        .append("  [").append(f.evidence()).append("]  (fix by hand)\n");
            }
        }
        List<Finding> suspects = findings(Kind.SUSPECT_BY_NAME);
        if (!suspects.isEmpty()) {
            b.append("\n  Possibly numeric, judging by the name: ").append(suspects.size())
                    .append("  (add a numeric marker, or \"free-text\" to dismiss)\n");
            for (Finding f : suspects) {
                b.append("    ").append(location(f)).append("  ").append(f.fieldId()).append('\n');
            }
        }
        b.append("\n  Result: ").append(isClean() ? "CLEAN" : "NOT CLEAN").append('\n');
        return b.toString();
    }

    private String location(Finding f) {
        Path path = f.file().startsWith(root) ? root.relativize(f.file()) : f.file();
        return path.toString().replace('\\', '/') + ":" + f.line();
    }
}
