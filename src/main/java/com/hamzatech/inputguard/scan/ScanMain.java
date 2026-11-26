package com.hamzatech.inputguard.scan;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.hamzatech.inputguard.scan.ScanReport.Finding;

/**
 * Command line for the scanner: {@code java -jar input-guard.jar <project-dir>... [options]}.
 *
 * <p>Exit code 0 when every project is clean, 1 when something was found, 2 on a usage error.
 */
public final class ScanMain {

    private ScanMain() {
    }

    public static void main(String[] args) {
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
                        usage("unknown option: " + arg);
                        return;
                    }
                    projects.add(Path.of(arg));
                }
            }
        }
        if (projects.isEmpty()) {
            usage("no project directory given");
            return;
        }

        boolean clean = true;
        for (Path project : projects) {
            ProjectScanner.Options options = new ProjectScanner.Options(requireInstall);
            ScanReport report = ProjectScanner.scan(project, options);
            if (fix) {
                List<Finding> fixed = FxmlFixer.apply(report);
                for (Finding finding : fixed) {
                    System.out.println("fixed: " + finding.file() + "  " + finding.fieldId()
                            + "  styleClass += " + finding.marker());
                }
                if (!fixed.isEmpty()) {
                    report = ProjectScanner.scan(project, options);
                }
            }
            System.out.println(report.toText());
            clean &= report.isClean(strict);
        }
        System.exit(clean ? 0 : 1);
    }

    private static void usage(String problem) {
        System.err.println(problem);
        System.err.println("usage: java -jar input-guard.jar <project-dir>... [--fix] [--strict] [--no-install-check]");
        System.err.println("  --fix               add the missing styleClass to FXML fields the code reads as numbers");
        System.err.println("  --strict            also fail on fields that only look numeric by name");
        System.err.println("  --no-install-check  do not require a call to InputGuard.install()");
        System.exit(2);
    }
}
