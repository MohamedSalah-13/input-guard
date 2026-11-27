package com.hamzatech.inputguard.scan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.hamzatech.inputguard.scan.ScanReport.Finding;
import com.hamzatech.inputguard.scan.ScanReport.Kind;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProjectScannerTest {

    private static final String FXML = """
            <?xml version="1.0" encoding="UTF-8"?>
            <?import javafx.scene.control.*?>
            <?import javafx.scene.layout.VBox?>
            <VBox xmlns="http://javafx.com/javafx/21" xmlns:fx="http://javafx.com/fxml/1"
                  fx:controller="demo.InvoiceController">
                <TextField fx:id="txtCustomerName" promptText="a > b"/>
                <TextField fx:id="txtQty"
                           prefWidth="80"/>
                <TextField fx:id="txtPrice" styleClass="amount-box"/>
                <TextField fx:id="txtDiscount" styleClass="decimal-2"/>
                <TextField fx:id="txtTotalAmount" editable="false"/>
                <TextField fx:id="txtVatNumber" styleClass="free-text"/>
                <!-- <TextField fx:id="txtOld"/> -->
                <TextField fx:id="txtWeight">
                    <styleClass>
                        <String fx:value="wide"/>
                    </styleClass>
                </TextField>
                <DatePicker fx:id="dpDate"/>
            </VBox>
            """;

    private static final String CONTROLLER = """
            package demo;

            import java.math.BigDecimal;
            import javafx.fxml.FXML;
            import javafx.scene.control.TextField;

            public class InvoiceController {
                @FXML private TextField txtCustomerName, txtQty;
                @FXML private TextField txtPrice;
                @FXML private TextField txtDiscount;
                @FXML private TextField txtTotalAmount;
                @FXML private TextField txtVatNumber;
                @FXML private TextField txtWeight;
                private final TextField txtPaid = new TextField();

                void save() {
                    int qty = Integer.parseInt(txtQty.getText().trim());
                    String p = this.txtPrice.getText();
                    BigDecimal price = new BigDecimal(p);
                    BigDecimal discount = new BigDecimal(txtDiscount.getText());
                    double weight = Double.parseDouble(txtWeight.getText());
                    double paid = Double.valueOf(txtPaid.getText());
                    // int old = Integer.parseInt(txtCustomerName.getText());
                    String name = txtCustomerName.getText();
                }

                private int toInt(TextField field) {
                    return Integer.parseInt(field.getText());
                }
            }
            """;

    @TempDir
    Path project;
    private Path fxml;
    private Path controller;

    @BeforeEach
    void writeProject() throws IOException {
        fxml = project.resolve("src/main/resources/demo/invoice.fxml");
        controller = project.resolve("src/main/java/demo/InvoiceController.java");
        Files.createDirectories(fxml.getParent());
        Files.createDirectories(controller.getParent());
        Files.writeString(fxml, FXML);
        Files.writeString(controller, CONTROLLER);
        // Build output and tests must be ignored.
        Path copy = project.resolve("target/classes/demo/invoice.fxml");
        Files.createDirectories(copy.getParent());
        Files.writeString(copy, FXML);
        Path test = project.resolve("src/test/java/demo/SomeTest.java");
        Files.createDirectories(test.getParent());
        Files.writeString(test, "class SomeTest { TextField t; int i = Integer.parseInt(t.getText()); }");
    }

    private static List<String> ids(ScanReport report, Kind kind) {
        return report.findings(kind).stream().map(Finding::fieldId).toList();
    }

    @Test
    void reportsFieldsTheCodeReadsAsNumbers() {
        ScanReport report = ProjectScanner.scan(project);

        assertEquals(1, report.fxmlFiles());
        assertEquals(1, report.javaFiles());
        assertEquals(7, report.textFields());
        assertEquals(1, report.guardedFields());
        assertEquals(1, report.freeTextFields());
        assertEquals(1, report.datePickers());

        assertEquals(List.of("txtQty", "txtPrice", "txtWeight", "txtPaid"), ids(report, Kind.NUMERIC_UNMARKED));
        assertEquals(List.of("txtTotalAmount"), ids(report, Kind.SUSPECT_BY_NAME));
        assertEquals(1, report.findings(Kind.GUARD_NOT_INSTALLED).size());
        assertFalse(report.isClean());

        Finding qty = report.findings(Kind.NUMERIC_UNMARKED).get(0);
        assertEquals("integer", qty.marker());
        assertEquals(7, qty.line());
        assertTrue(qty.fixable());
        assertTrue(qty.evidence().contains("InvoiceController.java:17"), qty.evidence());

        Finding price = report.findings(Kind.NUMERIC_UNMARKED).get(1);
        assertEquals("decimal", price.marker());

        Finding weight = report.findings(Kind.NUMERIC_UNMARKED).get(2);
        assertFalse(weight.fixable(), "nested <styleClass> is left to the developer");

        Finding paid = report.findings(Kind.NUMERIC_UNMARKED).get(3);
        assertEquals(controller, paid.file());
        assertFalse(paid.fixable());

        AssertionError error = assertThrows(AssertionError.class, report::assertClean);
        assertTrue(error.getMessage().contains("txtQty"));
        assertTrue(error.getMessage().contains("NOT CLEAN"));
    }

    @Test
    void fixerAddsOnlyTheMissingMarkers() throws IOException {
        List<Finding> fixed = FxmlFixer.apply(ProjectScanner.scan(project));
        assertEquals(2, fixed.size());

        String expected = FXML
                .replace("<TextField fx:id=\"txtQty\"", "<TextField fx:id=\"txtQty\" styleClass=\"integer\"")
                .replace("styleClass=\"amount-box\"", "styleClass=\"amount-box, decimal\"");
        assertEquals(expected, Files.readString(fxml));

        ScanReport after = ProjectScanner.scan(project);
        assertEquals(List.of("txtWeight", "txtPaid"), ids(after, Kind.NUMERIC_UNMARKED));
        assertEquals(3, after.guardedFields());
    }

    @Test
    void projectIsCleanOnceEverythingIsMarkedAndInstalled() throws IOException {
        FxmlFixer.apply(ProjectScanner.scan(project));
        Files.writeString(fxml, Files.readString(fxml).replace("<String fx:value=\"wide\"/>",
                "<String fx:value=\"wide\"/><String fx:value=\"decimal-3\"/>"));
        Files.writeString(controller, Files.readString(controller).replace("void save() {",
                "void init() { InputGuard.decimal(txtPaid, 2); }\n    void save() {"));
        Path app = controller.resolveSibling("App.java");
        Files.writeString(app, "package demo; class App { void start() { InputGuard.install(); } }");

        ScanReport report = ProjectScanner.scan(project);
        assertEquals(List.of(), ids(report, Kind.NUMERIC_UNMARKED));
        assertTrue(report.isClean(), report.toText());
        assertFalse(report.isClean(true), "the field suspected by name still fails a strict check");
        report.assertClean();
    }

    @Test
    void followsTheProjectsOwnParsingMethods() throws IOException {
        Path ui = controller.resolveSibling("Ui.java");
        Files.writeString(ui, """
                package demo;
                import java.math.BigDecimal;
                final class Ui {
                    /** Parses what the user typed. */
                    static BigDecimal parseNumber(String field, String text, String label) {
                        if (text == null || text.isBlank()) {
                            return null;
                        }
                        return new BigDecimal(latinDigits(text.strip()).replace(',', '.'));
                    }
                    static Integer parseWholeNumber(String field, String text, String label) {
                        BigDecimal value = parseNumber(field, text, label);
                        return value == null ? null : value.intValueExact();
                    }
                    static String latinDigits(String text) { return text; }
                    static String describe(String field, String text, String label) { return label + text; }
                }
                """);
        Path dialog = controller.resolveSibling("TruckDialog.java");
        Files.writeString(dialog, """
                package demo;
                import java.math.BigDecimal;
                import javafx.scene.control.TextField;
                class TruckDialog {
                    private final TextField plate = new TextField();
                    private final TextField capacity = new TextField();
                    private final TextField trips = new TextField();
                    private final TextField price = new TextField();
                    private final TextField notes = new TextField();

                    void save() {
                        Object form = new Object[] {plate.getText(),
                                Ui.parseNumber("capacityM3", capacity.getText(), "Capacity, m3"),
                                Ui.parseWholeNumber("trips", trips.getText().strip(), "Trips"),
                                quiet(price.getText()), quiet(trips.getText()),
                                Ui.describe("notes", notes.getText(), "Notes")};
                    }
                    private static BigDecimal quiet(String text) {
                        try {
                            return Ui.parseNumber(null, text, "");
                        } catch (RuntimeException e) {
                            return null;
                        }
                    }
                }
                """);

        ScanReport report = ProjectScanner.scan(project);
        List<Finding> inDialog = report.findings(Kind.NUMERIC_UNMARKED).stream()
                .filter(f -> f.file().equals(dialog)).toList();
        assertEquals(List.of("capacity", "trips", "price"), inDialog.stream().map(Finding::fieldId).toList());
        assertEquals(List.of("decimal", "integer", "decimal"), inDialog.stream().map(Finding::marker).toList());
        assertEquals("parseNumber()", inDialog.get(0).evidence());
        assertEquals(6, report.textFieldsInCode());
    }

    @Test
    void aParsingMethodWithAnAmbiguousNameIsNotTrusted() throws IOException {
        Files.writeString(controller.resolveSibling("Settings.java"), """
                package demo;
                class Settings {
                    void put(String key, String value) { int n = Integer.parseInt(value); }
                }
                """);
        Files.writeString(controller.resolveSibling("Labels.java"), """
                package demo;
                import javafx.scene.control.TextField;
                class Labels {
                    private final TextField title = new TextField();
                    void put(String key, String value) { System.out.println(key + value); }
                    void save() { put("title", title.getText()); }
                }
                """);
        ScanReport report = ProjectScanner.scan(project);
        assertFalse(ids(report, Kind.NUMERIC_UNMARKED).contains("title"));
    }

    @Test
    void parametersAreNotFieldsAndMarkingFactoriesCount() throws IOException {
        Path pane = controller.resolveSibling("DesignerPane.java");
        String source = """
                package demo;
                import javafx.scene.control.TextField;
                class DesignerPane {
                    private final TextField xField = numberField();
                    private final TextField widthField = numberField();
                    private final TextField contentField = new TextField();

                    void apply() {
                        double x = parse(xField);
                        double width = parse(widthField);
                        String content = contentField.getText();
                    }
                    private static TextField numberField() {
                        TextField field = new TextField();
                        field.setPrefColumnCount(7);
                        return field;
                    }
                    private static double parse(TextField field) {
                        String input = field.getText().strip();
                        return Double.parseDouble(input);
                    }
                }
                """;
        Files.writeString(pane, source);

        List<String> found = ProjectScanner.scan(project).findings(Kind.NUMERIC_UNMARKED).stream()
                .filter(f -> f.file().equals(pane)).map(Finding::fieldId).toList();
        assertEquals(List.of("xField", "widthField"), found);

        // One line in the factory marks every field it builds.
        Files.writeString(pane, source.replace("field.setPrefColumnCount(7);",
                "field.setPrefColumnCount(7);\n        InputGuard.decimal(field, 2);"));
        found = ProjectScanner.scan(project).findings(Kind.NUMERIC_UNMARKED).stream()
                .filter(f -> f.file().equals(pane)).map(Finding::fieldId).toList();
        assertEquals(List.of(), found);
    }

    @Test
    void installCheckCanBeTurnedOff() {
        ScanReport report = ProjectScanner.scan(project, new ProjectScanner.Options(false));
        assertTrue(report.findings(Kind.GUARD_NOT_INSTALLED).isEmpty());
    }

    @Test
    void fxmlWithoutControllerIsMatchedByFieldName() throws IOException {
        Files.writeString(fxml, FXML.replace("fx:controller=\"demo.InvoiceController\"", ""));
        ScanReport report = ProjectScanner.scan(project);
        assertEquals(List.of("txtQty", "txtPrice", "txtWeight", "txtPaid"), ids(report, Kind.NUMERIC_UNMARKED));
    }

    @Test
    void markerSetInCodeCountsForAnFxmlField() throws IOException {
        Files.writeString(controller, CONTROLLER.replace("void save() {",
                "void init() { txtQty.getStyleClass().add(\"integer\"); }\n    void save() {"));
        ScanReport report = ProjectScanner.scan(project);
        assertEquals(List.of("txtPrice", "txtWeight", "txtPaid"), ids(report, Kind.NUMERIC_UNMARKED));
    }

    /** An FXML whose controller declares and reads nothing itself: it all lives in its base classes. */
    private Path writeInheritedController(String qtyStyle) throws IOException {
        Path screen = fxml.resolveSibling("stock.fxml");
        Files.writeString(screen, """
                <VBox xmlns:fx="http://javafx.com/fxml/1" fx:controller="demo.StockController">
                    <TextField fx:id="txtStockQty"%s/>
                </VBox>
                """.formatted(qtyStyle));
        Files.writeString(controller.resolveSibling("StockController.java"), """
                package demo;
                public class StockController extends FormController<Stock> {
                    void title() { }
                }
                """);
        Files.writeString(controller.resolveSibling("FormController.java"), """
                package demo;
                public abstract class FormController<T>
                        extends BaseController {
                }
                """);
        Files.writeString(controller.resolveSibling("BaseController.java"), """
                package demo;
                import javafx.fxml.FXML;
                import javafx.scene.control.TextField;
                public abstract class BaseController {
                    @FXML protected TextField txtStockQty;
                    void save() {
                        int qty = Integer.parseInt(txtStockQty.getText());
                    }
                }
                """);
        return screen;
    }

    @Test
    void aFieldDeclaredAndReadInABaseControllerCountsAsMarkedInTheFxml() throws IOException {
        writeInheritedController(" styleClass=\"integer\"");
        ScanReport report = ProjectScanner.scan(project);

        assertFalse(ids(report, Kind.NUMERIC_UNMARKED).contains("txtStockQty"), report.toText());
        assertEquals(List.of(), ids(report, Kind.MARKER_MISMATCH));
    }

    @Test
    void anUnmarkedFieldReadInABaseControllerIsReportedOnTheFxml() throws IOException {
        Path screen = writeInheritedController("");
        ScanReport report = ProjectScanner.scan(project);

        List<Finding> stock = report.findings(Kind.NUMERIC_UNMARKED).stream()
                .filter(f -> f.fieldId().equals("txtStockQty")).toList();
        assertEquals(1, stock.size(), report.toText());
        assertEquals(screen, stock.get(0).file());
        assertTrue(stock.get(0).fixable(), "the marker goes into the FXML, so --fix can add it");
        assertEquals("BaseController.java:7 Integer.parseInt", stock.get(0).evidence());
    }

    @Test
    void aDecimalMarkerIsComparedWithAReadInABaseController() throws IOException {
        writeInheritedController(" styleClass=\"decimal-2\"");
        ScanReport report = ProjectScanner.scan(project);

        assertEquals(List.of("txtStockQty"), ids(report, Kind.MARKER_MISMATCH));
    }

    @Test
    void readsTheSuperclassPastTypeParameters() {
        assertEquals("Base", ProjectScanner.superclass(
                "class Box<T extends Number, U extends List<T>>\n    extends demo.Base<T> { }", "Box"));
        assertEquals("Base", ProjectScanner.superclass(
                "class Inner extends Other { } public class Screen extends Base { }", "Screen"));
        assertEquals(null, ProjectScanner.superclass("class Plain implements Runnable { }", "Plain"));
        assertEquals(null, ProjectScanner.superclass("record Point(int x) { }", "Point"));
    }

    @Test
    void aCycleOfExtendsDoesNotHangTheScan() throws IOException {
        Files.writeString(fxml, FXML.replace("demo.InvoiceController", "demo.Loop"));
        Files.writeString(controller.resolveSibling("Loop.java"), "package demo; class Loop extends Back { }");
        Files.writeString(controller.resolveSibling("Back.java"), "package demo; class Back extends Loop { }");
        ScanReport report = ProjectScanner.scan(project);
        assertEquals(List.of(), ids(report, Kind.MARKER_MISMATCH));
    }

    @Test
    void aDecimalMarkerOnAFieldReadAsAWholeNumberFailsTheCheck() throws IOException {
        // txtQty goes to Integer.parseInt, but decimal-2 lets the user type 12.5.
        Files.writeString(fxml, FXML.replace("<TextField fx:id=\"txtQty\"",
                "<TextField fx:id=\"txtQty\" styleClass=\"decimal-2\""));
        Files.writeString(controller.resolveSibling("App.java"),
                "package demo; class App { void start() { InputGuard.install(); } }");
        ScanReport report = ProjectScanner.scan(project);

        assertEquals(List.of("txtQty"), ids(report, Kind.MARKER_MISMATCH));
        assertFalse(ids(report, Kind.NUMERIC_UNMARKED).contains("txtQty"));
        Finding qty = report.findings(Kind.MARKER_MISMATCH).get(0);
        assertEquals(fxml, qty.file());
        assertEquals(7, qty.line());
        assertEquals("integer", qty.marker());
        assertFalse(qty.fixable(), "only the developer knows whether the marker or the read is wrong");
        assertEquals("marked \"decimal-2\", read by InvoiceController.java:17 Integer.parseInt", qty.evidence());
        assertTrue(report.toText().contains("Marked for decimals but read as whole numbers: 1"), report.toText());

        // With every unmarked field fixed, the mismatch alone still fails the check.
        FxmlFixer.apply(report);
        Files.writeString(fxml, Files.readString(fxml).replace("<String fx:value=\"wide\"/>",
                "<String fx:value=\"wide\"/><String fx:value=\"decimal-3\"/>"));
        Files.writeString(controller, Files.readString(controller).replace("void save() {",
                "void init() { InputGuard.decimal(txtPaid, 2); }\n    void save() {"));
        ScanReport after = ProjectScanner.scan(project);
        assertTrue(Files.readString(fxml).contains("fx:id=\"txtQty\" styleClass=\"decimal-2\""));
        assertEquals(List.of(), ids(after, Kind.NUMERIC_UNMARKED));
        assertEquals(List.of("txtQty"), ids(after, Kind.MARKER_MISMATCH));
        assertFalse(after.isClean(), after.toText());
        assertThrows(AssertionError.class, after::assertClean);
    }

    @Test
    void markersThatAgreeWithTheReadAreNotReported() throws IOException {
        Files.writeString(fxml, FXML
                // decimal-0 takes no decimal point, so Integer.parseInt is safe.
                .replace("<TextField fx:id=\"txtQty\"", "<TextField fx:id=\"txtQty\" styleClass=\"decimal-0\"")
                // A whole number read as a BigDecimal is fine.
                .replace("styleClass=\"amount-box\"", "styleClass=\"amount-box, integer\""));
        // InputGuard.integer replaces the decimal-2 the FXML gives txtDiscount.
        Files.writeString(controller, CONTROLLER
                .replace("new BigDecimal(txtDiscount.getText())", "Integer.parseInt(txtDiscount.getText())")
                .replace("void save() {", "void init() { InputGuard.integer(txtDiscount); }\n    void save() {"));
        ScanReport report = ProjectScanner.scan(project);

        assertEquals(List.of(), ids(report, Kind.MARKER_MISMATCH), report.toText());
        assertEquals(List.of("txtWeight", "txtPaid"), ids(report, Kind.NUMERIC_UNMARKED));
    }

    @Test
    void markersSetInCodeAreComparedToo() throws IOException {
        Path form = controller.resolveSibling("PaymentForm.java");
        Files.writeString(form, """
                package demo;
                import java.math.BigDecimal;
                import javafx.scene.control.TextField;
                class PaymentForm {
                    private final TextField months = new TextField();
                    private final TextField count = new TextField();
                    private final TextField installments = new TextField();
                    private final TextField amount = new TextField();

                    void init() {
                        InputGuard.decimal(months, 2);
                        count.getStyleClass().add("decimal");
                        InputGuard.decimal(installments, 0);
                        InputGuard.signed(InputGuard.decimal(amount, 2));
                    }
                    void save() {
                        int m = Integer.parseInt(months.getText());
                        int c = Inputs.integer(count);
                        int i = Integer.parseInt(installments.getText());
                        BigDecimal a = Inputs.decimal(amount);
                    }
                }
                """);
        ScanReport report = ProjectScanner.scan(project);

        List<Finding> inForm = report.findings().stream().filter(f -> f.file().equals(form)).toList();
        assertEquals(List.of("months", "count"), inForm.stream().map(Finding::fieldId).toList());
        assertTrue(inForm.stream().allMatch(f -> f.kind() == Kind.MARKER_MISMATCH));
        assertEquals("marked InputGuard.decimal(months, 2), read by Integer.parseInt", inForm.get(0).evidence());
        assertEquals(17, inForm.get(0).line());
        assertEquals("marked \"decimal\", read by Inputs.integer", inForm.get(1).evidence());
    }
}
