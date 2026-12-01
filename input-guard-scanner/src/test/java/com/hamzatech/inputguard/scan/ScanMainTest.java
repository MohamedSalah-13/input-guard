package com.hamzatech.inputguard.scan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScanMainTest {

    @TempDir
    Path dir;

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int run(String... args) {
        return ScanMain.run(args, new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    private String out() {
        return out.toString(StandardCharsets.UTF_8);
    }

    private String err() {
        return err.toString(StandardCharsets.UTF_8);
    }

    /** A one-screen project whose txtQty is read with Integer.parseInt and whose app installs the guard. */
    private Path project(String name, String fieldAttributes) throws IOException {
        Path root = dir.resolve(name);
        Path fxml = root.resolve("src/main/resources/demo/form.fxml");
        Path java = root.resolve("src/main/java/demo/FormController.java");
        Files.createDirectories(fxml.getParent());
        Files.createDirectories(java.getParent());
        Files.writeString(fxml, """
                <VBox xmlns:fx="http://javafx.com/fxml/1" fx:controller="demo.FormController">
                    <TextField fx:id="txtQty"%s/>
                </VBox>
                """.formatted(fieldAttributes));
        Files.writeString(java, """
                package demo;
                class FormController {
                    TextField txtQty;
                    void start() { InputGuard.install(); }
                    void save() { int qty = Integer.parseInt(txtQty.getText()); }
                }
                """);
        return root;
    }

    @Test
    void aFolderThatDoesNotExistIsAUsageErrorNotAFinding() {
        Path missing = dir.resolve("no-such-project");

        assertEquals(ScanMain.CANNOT_RUN, run(missing.toString()));
        assertTrue(err().contains("not a directory: " + missing.toAbsolutePath().normalize()), err());
        assertFalse(err().contains("Exception"), "no stack trace: " + err());
        assertEquals("", out());
    }

    @Test
    void everyFolderIsCheckedBeforeFixIsAppliedToAny() throws IOException {
        Path first = project("first", "");
        Path fxml = first.resolve("src/main/resources/demo/form.fxml");
        String before = Files.readString(fxml);

        assertEquals(ScanMain.CANNOT_RUN, run(first.toString(), dir.resolve("missing").toString(), "--fix"));
        assertEquals(before, Files.readString(fxml), "the first project must be left as it was");
    }

    @Test
    void aFileInsteadOfAFolderIsAUsageError() throws IOException {
        Path file = Files.writeString(dir.resolve("pom.xml"), "<project/>");
        assertEquals(ScanMain.CANNOT_RUN, run(file.toString()));
        assertTrue(err().contains("not a directory"), err());
    }

    @Test
    void missingOrUnknownArgumentsAreUsageErrors() {
        assertEquals(ScanMain.CANNOT_RUN, run());
        assertTrue(err().contains("no project directory given"), err());
        assertTrue(err().contains("usage:"), err());

        assertEquals(ScanMain.CANNOT_RUN, run(dir.toString(), "--bogus"));
        assertTrue(err().contains("unknown option: --bogus"), err());
    }

    @Test
    void usageNamesTheJarThatRunsOnItsOwn() {
        run();

        // Since 2.0.0 only the -cli jar runs with java -jar; input-guard.jar has no main class.
        assertTrue(err().contains("java -jar input-guard-scanner-<version>-cli.jar <project-dir>"), err());
        assertFalse(err().contains("input-guard.jar"), err());
    }

    @Test
    void exitCodeTellsCleanFromFound() throws IOException {
        assertEquals(ScanMain.CLEAN, run(project("marked", " styleClass=\"integer\"").toString()));
        assertTrue(out().contains("Result: CLEAN"), out());

        assertEquals(ScanMain.FOUND, run(project("unmarked", "").toString()));
        assertTrue(out().contains("Result: NOT CLEAN"), out());
    }

    @Test
    void fixThatResolvesEverythingEndsClean() throws IOException {
        Path root = project("fixable", "");

        assertEquals(ScanMain.CLEAN, run(root.toString(), "--fix"));
        assertTrue(out().contains("fixed: "), out());
        assertTrue(Files.readString(root.resolve("src/main/resources/demo/form.fxml"))
                .contains("fx:id=\"txtQty\" styleClass=\"integer\""));
    }

    @Test
    void strictAlsoFailsOnFieldsSuspectedByName() throws IOException {
        Path root = project("suspect", " styleClass=\"integer\"");
        Path fxml = root.resolve("src/main/resources/demo/form.fxml");
        Files.writeString(fxml, Files.readString(fxml).replace("</VBox>",
                "    <TextField fx:id=\"txtTotalAmount\"/>\n</VBox>"));

        assertEquals(ScanMain.CLEAN, run(root.toString()));
        assertEquals(ScanMain.FOUND, run(root.toString(), "--strict"));
    }
}
