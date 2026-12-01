package com.hamzatech.inputguard.scan;

import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.hamzatech.inputguard.scan.ScanReport.Finding;

/**
 * Command line for the scanner:
 * {@code java -jar input-guard-scanner-<version>-cli.jar <project-dir>... [options]}.
 *
 * <p>Exit code 0 when every project is clean, 1 when something was found, and 2 when the scan could not
 * run: a usage error, or a project folder that does not exist or cannot be read.
 */
public final class ScanMain {

    static final int CLEAN = 0;
    static final int FOUND = 1;
    static final int CANNOT_RUN = 2;

    private ScanMain() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /** Runs the command line and returns its exit code, without exiting. */
    static int run(String[] args, PrintStream out, PrintStream err) {
        boolean fix = false;
        boolean strict = false;
        boolean requireInstall = true;
        List<Path> projects = new ArrayList<>();
        for (String arg : args) {
            switch (arg) {
                case "--fix" -> fix = true;
                case "--strict" -> strict = true;
                case "--no-install-check" -> requireInstall = false;
                default -> {
                    if (arg.startsWith("--")) {
                        return usage(err, "unknown option: " + arg);
                    }
                    projects.add(Path.of(arg));
                }
            }
        }
        if (projects.isEmpty()) {
            return usage(err, "no project directory given");
        }
        // Check every folder before scanning any, so --fix never changes one project and then stops.
        for (Path project : projects) {
            if (!Files.isDirectory(project)) {
                err.println("not a directory: " + project.toAbsolutePath().normalize());
                return CANNOT_RUN;
            }
        }

        boolean clean = true;
        ProjectScanner.Options options = new ProjectScanner.Options(requireInstall);
        for (Path project : projects) {
            try {
                ScanReport report = ProjectScanner.scan(project, options);
                if (fix) {
                    List<Finding> fixed = FxmlFixer.apply(report);
                    for (Finding finding : fixed) {
                        out.println("fixed: " + finding.file() + "  " + finding.fieldId()
                                + "  styleClass += " + finding.marker());
                    }
                    if (!fixed.isEmpty()) {
                        report = ProjectScanner.scan(project, options);
                    }
                }
                out.println(report.toText());
                clean &= report.isClean(strict);
            } catch (UncheckedIOException e) {
                err.println("cannot read " + project.toAbsolutePath().normalize() + ": " + e.getCause().getMessage());
                return CANNOT_RUN;
            }
        }
        return clean ? CLEAN : FOUND;
    }

    private static int usage(PrintStream err, String problem) {
        err.println(problem);
        err.println("usage: java -jar input-guard-scanner-<version>-cli.jar <project-dir>... "
                + "[--fix] [--strict] [--no-install-check]");
        err.println("  --fix               add the missing styleClass to FXML fields the code reads as numbers");
        err.println("  --strict            also fail on fields that only look numeric by name");
        err.println("  --no-install-check  do not require a call to InputGuard.install()");
        return CANNOT_RUN;
    }
}
