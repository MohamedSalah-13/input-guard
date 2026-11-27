package com.hamzatech.inputguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;

import javafx.beans.property.SimpleObjectProperty;
import javafx.event.ActionEvent;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.StringConverter;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class InputGuardFxTest {

    /** A text field whose focus the test controls, standing in for the user clicking into it. */
    static final class Field extends TextField {
        void focus(boolean on) {
            setFocused(on);
        }
    }

    static final class Picker extends DatePicker {
        void focus(boolean on) {
            setFocused(on);
        }
    }

    private static Field focusedField(String... styleClasses) {
        Field field = new Field();
        field.getStyleClass().addAll(styleClasses);
        InputGuard.apply(field);
        field.focus(true);
        return field;
    }

    static StringConverter<LocalDate> converter(String pattern) {
        DateTimeFormatter format = DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH);
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : format.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                return text == null || text.isBlank() ? null : LocalDate.parse(text, format);
            }
        };
    }

    @AfterEach
    void restore() {
        InputGuard.editing = TextInputControl::isFocused;
    }

    // ---------------------------------------------------------------- numeric fields

    @Test
    void integerFieldRefusesLettersAndPoint() {
        Fx.run(() -> {
            Field field = focusedField("integer");
            field.appendText("12");
            field.appendText("a");
            field.appendText(".");
            field.appendText("3");
            assertEquals("123", field.getText());
        });
    }

    @Test
    void numericIsAnAliasOfInteger() {
        Fx.run(() -> {
            Field field = focusedField("numeric");
            field.appendText("4x5");
            field.appendText("6");
            assertEquals("6", field.getText());
        });
    }

    @Test
    void decimalFieldLimitsFractionDigits() {
        Fx.run(() -> {
            Field field = focusedField("decimal-2");
            for (char c : "-12.345".toCharArray()) {
                field.appendText(String.valueOf(c));
            }
            assertEquals("12.34", field.getText());
        });
    }

    @Test
    void signedFieldTakesAMinus() {
        Fx.run(() -> {
            Field field = focusedField("decimal-2", "signed");
            for (char c : "-12.5".toCharArray()) {
                field.appendText(String.valueOf(c));
            }
            assertEquals("-12.5", field.getText());
        });
    }

    @Test
    void styleClassesWrittenInOneStringAreUnderstood() {
        Fx.run(() -> {
            Field field = focusedField("amount-box decimal-2");
            field.appendText("1");
            field.appendText("x");
            assertEquals("1", field.getText());
        });
    }

    @Test
    void arabicDigitsAreConverted() {
        Fx.run(() -> {
            Field field = focusedField("integer");
            field.appendText("\u0667");
            field.appendText("\u0668");
            assertEquals("78", field.getText());
        });
    }

    @Test
    void pasteIsCleanedOrRefused() {
        Fx.run(() -> {
            Field field = focusedField("decimal-2");
            field.replaceSelection("abc");
            assertEquals("", field.getText());
            field.replaceSelection("1,250.50");
            assertEquals("1250.50", field.getText());
            assertEquals(7, field.getCaretPosition());
        });
    }

    @Test
    void textSetByTheProgramIsNeverFiltered() {
        Fx.run(() -> {
            Field field = new Field();
            field.getStyleClass().add("decimal-2");
            InputGuard.apply(field);
            field.setText("1,250.00 SAR");
            assertEquals("1,250.00 SAR", field.getText());
        });
    }

    /** A form loading a record while the cursor is still in one of its fields. */
    @Test
    void textSetByTheProgramWhileFocusedIsKept() {
        Fx.run(() -> {
            Field field = focusedField("decimal-2");
            field.appendText("10");
            field.setText("1,250.00 SAR");
            assertEquals("1,250.00 SAR", field.getText());
            field.setText("-100.0000");
            assertEquals("-100.0000", field.getText());
            // What the user types is still checked.
            field.appendText("x");
            assertEquals("-100.0000", field.getText());
        });
    }

    @Test
    void replacingTheWholeTextByPastingIsStillChecked() {
        Fx.run(() -> {
            Field field = focusedField("decimal-2");
            field.appendText("12");
            field.selectAll();
            field.replaceSelection("abc");
            assertEquals("12", field.getText());
            field.selectAll();
            field.replaceSelection("1,250.50");
            assertEquals("1250.50", field.getText());
        });
    }

    @Test
    void digitsStopAtTheLimit() {
        Fx.run(() -> {
            Field limited = focusedField("integer", "max-digits-3");
            for (char c : "12345".toCharArray()) {
                limited.appendText(String.valueOf(c));
            }
            assertEquals("123", limited.getText());

            // Without a limit of its own a field still stops at 18 digits before the point.
            Field unlimited = focusedField("decimal-2");
            for (int i = 0; i < 25; i++) {
                unlimited.appendText("9");
            }
            unlimited.appendText(".");
            unlimited.appendText("5");
            assertEquals("9".repeat(18) + ".5", unlimited.getText());
        });
    }

    @Test
    void halfTypedNumberIsTidiedOnLeaving() {
        Fx.run(() -> {
            Field field = focusedField("decimal-2");
            field.appendText("12");
            field.appendText(".");
            field.focus(false);
            assertEquals("12", field.getText());
        });
    }

    @Test
    void freeTextRemovesTheGuard() {
        Fx.run(() -> {
            Field field = focusedField("integer");
            assertNotNull(field.getTextFormatter());
            InputGuard.freeText(field);
            assertNull(field.getTextFormatter());
            field.appendText("abc");
            assertEquals("abc", field.getText());
        });
    }

    @Test
    void unmarkedFieldIsLeftAlone() {
        Fx.run(() -> {
            Field field = focusedField();
            assertNull(field.getTextFormatter());
        });
    }

    @Test
    void anApplicationFormatterIsNeverReplaced() {
        Fx.run(() -> {
            Field field = new Field();
            TextFormatter<String> own = new TextFormatter<>(change -> change);
            field.setTextFormatter(own);
            field.getStyleClass().add("integer");
            InputGuard.apply(field);
            assertSame(own, field.getTextFormatter());
        });
    }

    @Test
    void markingFromCodeAppliesAtOnceAndCanChange() {
        Fx.run(() -> {
            Field field = new Field();
            InputGuard.integer(field);
            field.focus(true);
            field.appendText("1");
            field.appendText(".");
            assertEquals("1", field.getText());

            InputGuard.decimal(field, 1);
            field.appendText(".");
            field.appendText("5");
            field.appendText("5");
            assertEquals("1.5", field.getText());
            assertFalse(field.getStyleClass().contains("integer"));
        });
    }

    /** Removing the point joins the digits on both of its sides; that must not take the field past its limit. */
    @Test
    void deletingThePointCannotGoPastTheLimit() {
        Fx.run(() -> {
            Field field = focusedField("decimal-2", "max-digits-3");
            for (char c : "123.45".toCharArray()) {
                field.appendText(String.valueOf(c));
            }
            field.deleteText(3, 4);
            assertEquals("123.45", field.getText());

            field.deleteText(5, 6);
            field.deleteText(4, 5);
            field.deleteText(3, 4);
            assertEquals("123", field.getText(), "the point goes once the fraction is gone");
        });
    }

    @Test
    void digitLimitFromCodeCanChange() {
        Fx.run(() -> {
            Field field = new Field();
            InputGuard.maxDigits(InputGuard.decimal(field, 2), 4);
            field.focus(true);
            for (char c : "12345.678".toCharArray()) {
                field.appendText(String.valueOf(c));
            }
            assertEquals("1234.67", field.getText());

            InputGuard.maxDigits(field, 6);
            field.insertText(4, "5");
            field.insertText(5, "6");
            field.insertText(6, "7");
            assertEquals("123456.67", field.getText());
            assertTrue(field.getStyleClass().contains("max-digits-6"));
            assertFalse(field.getStyleClass().contains("max-digits-4"));

            // Changing the kind of number keeps the limit.
            InputGuard.integer(field);
            assertTrue(field.getStyleClass().contains("max-digits-6"));
        });
    }

    @Test
    void digitLimitMustBeSensible() {
        Fx.run(() -> {
            assertThrows(IllegalArgumentException.class, () -> InputGuard.maxDigits(new Field(), 0));
            assertThrows(IllegalArgumentException.class, () -> InputGuard.maxDigits(new Field(), 100));
        });
    }

    // ---------------------------------------------------------------- scenes and windows

    @Test
    void watchedSceneGuardsAFieldWhenItGetsTheFocus() {
        Fx.run(() -> {
            Field plain = new Field();
            Field amount = new Field();
            amount.getStyleClass().add("decimal");
            Scene scene = new Scene(new VBox(plain, amount));
            InputGuard.watch(scene);

            plain.requestFocus();
            amount.requestFocus();
            assertSame(amount, scene.getFocusOwner());
            assertNotNull(amount.getTextFormatter());
            assertNull(plain.getTextFormatter());
        });
    }

    @Test
    void watchedSceneGuardsDatePickers() {
        Fx.run(() -> {
            DatePicker picker = new DatePicker();
            Scene scene = new Scene(new VBox(new TextField(), picker));
            InputGuard.watch(scene);
            picker.requestFocus();
            assertNotNull(picker.getEditor().getTextFormatter());
        });
    }

    @Test
    void installWatchesEveryWindowAndSceneChange() {
        Fx.run(() -> {
            InputGuard.install();
            Stage stage = new Stage(StageStyle.UTILITY);
            stage.setOpacity(0);
            Scene first = new Scene(new VBox(new TextField()), 40, 40);
            Scene second = new Scene(new VBox(new TextField()), 40, 40);
            stage.setScene(first);
            stage.show();
            try {
                assertTrue(InputGuard.isWatched(first));
                assertFalse(InputGuard.isWatched(second));
                stage.setScene(second);
                assertTrue(InputGuard.isWatched(second));
            } finally {
                stage.hide();
            }
        });
    }

    // ---------------------------------------------------------------- table cells

    @Test
    void editorInsideAMarkedCellIsGuarded() {
        Fx.run(() -> {
            ListCell<String> cell = new ListCell<>();
            cell.getStyleClass().add("decimal-2");
            Field editor = new Field();
            cell.setGraphic(editor);
            Scene scene = new Scene(new StackPane(cell));
            scene.getRoot().applyCss();
            assertSame(cell, editor.getParent(), "the editor must sit inside the cell");

            InputGuard.apply(editor);
            editor.focus(true);
            for (char c : "1.234x".toCharArray()) {
                editor.appendText(String.valueOf(c));
            }
            assertEquals("1.23", editor.getText());
        });
    }

    /** Shows {@code column} in a one-row editable table, starts editing it and hands over the editor. */
    private static <T> void editCell(TableColumn<String, T> column, Consumer<TextField> body) {
        TableView<String> table = new TableView<>(FXCollections.observableArrayList("row"));
        table.setEditable(true);
        table.getColumns().add(column);

        Stage stage = new Stage(StageStyle.UTILITY);
        stage.setOpacity(0);
        stage.setScene(new Scene(table, 300, 200));
        stage.show();
        try {
            table.applyCss();
            table.layout();
            table.edit(0, column);

            TextField editor = null;
            for (Node node : table.lookupAll(".table-cell")) {
                if (node instanceof TableCell<?, ?> cell && cell.isEditing()
                        && cell.getGraphic() instanceof TextField field) {
                    editor = field;
                }
            }
            assertNotNull(editor, "an editing cell with a text field");
            body.accept(editor);
        } finally {
            stage.hide();
        }
    }

    @Test
    void guardedCellFactoryGuardsItsEditor() {
        Fx.run(() -> {
            InputGuard.editing = control -> true;
            TableColumn<String, BigDecimal> price = new TableColumn<>("Price");
            price.setCellValueFactory(row -> new SimpleObjectProperty<>(new BigDecimal("1.5")));
            price.setCellFactory(GuardedCells.decimal(2));
            editCell(price, editor -> {
                assertNotNull(editor.getTextFormatter());
                assertEquals("1.5", editor.getText());
                editor.appendText("x");
                editor.appendText("2");
                editor.appendText("9");
                assertEquals("1.52", editor.getText());
            });
        });
    }

    /** Eleven digits used to reach the cell's converter and overflow it, with nothing shown to the user. */
    @Test
    void integerCellStopsBeforeTheValueOverflowsAnInteger() {
        Fx.run(() -> {
            InputGuard.editing = control -> true;
            TableColumn<String, Integer> qty = new TableColumn<>("Qty");
            qty.setCellValueFactory(row -> new SimpleObjectProperty<>());
            qty.setCellFactory(GuardedCells.integer());
            editCell(qty, editor -> {
                editor.appendText("99999999999");
                assertEquals("", editor.getText(), "a pasted number that does not fit is refused");
                for (int i = 0; i < 11; i++) {
                    editor.appendText("9");
                }
                assertEquals("999999999", editor.getText());
            });
        });
    }

    @Test
    void doubleCellLimitsDecimalsAndCommitsADouble() {
        Fx.run(() -> {
            InputGuard.editing = control -> true;
            SimpleObjectProperty<Double> weight = new SimpleObjectProperty<>(2.50);
            TableColumn<String, Double> column = new TableColumn<>("Weight");
            column.setCellValueFactory(row -> weight);
            column.setCellFactory(GuardedCells.decimalAsDouble(3));
            editCell(column, editor -> {
                assertNotNull(editor.getTextFormatter());
                assertEquals("2.5", editor.getText(), "shown without trailing zeros");

                editor.clear();
                for (char c : "7.1259x".toCharArray()) {
                    editor.appendText(String.valueOf(c));
                }
                assertEquals("7.125", editor.getText(), "at most three decimals, no letters");
                editor.fireEvent(new ActionEvent()); // Enter
            });
            assertEquals(7.125, weight.get());
        });
    }

    @Test
    void doubleCellTakesArabicDigitsAndCommitsAnEmptyEditAsNull() {
        Fx.run(() -> {
            InputGuard.editing = control -> true;
            SimpleObjectProperty<Double> weight = new SimpleObjectProperty<>(1.0);
            TableColumn<String, Double> column = new TableColumn<>("Weight");
            column.setCellValueFactory(row -> weight);
            column.setCellFactory(GuardedCells.decimalAsDouble(2));

            editCell(column, editor -> {
                editor.clear();
                for (char c : "٣٫٥".toCharArray()) {
                    editor.appendText(String.valueOf(c));
                }
                assertEquals("3.5", editor.getText());
                editor.fireEvent(new ActionEvent());
            });
            assertEquals(3.5, weight.get());

            editCell(column, editor -> {
                editor.clear();
                editor.fireEvent(new ActionEvent());
            });
            assertNull(weight.get(), "an emptied cell holds no value, not zero");
        });
    }

    @Test
    void doubleCellConverterShowsPlainNumbersAndReadsGroupedOnes() {
        Fx.run(() -> {
            TableColumn<String, Double> column = new TableColumn<>("Weight");
            @SuppressWarnings("unchecked")
            TextFieldTableCell<String, Double> cell =
                    (TextFieldTableCell<String, Double>) GuardedCells.<String>decimalAsDouble(2).call(column);
            StringConverter<Double> converter = cell.getConverter();

            assertEquals("1200", converter.toString(1200.0), "not 1.2E+3");
            assertEquals("0", converter.toString(0.0));
            assertEquals("0.25", converter.toString(0.25));
            assertEquals("", converter.toString(null));

            assertEquals(1250.5, converter.fromString("1,250.5"));
            assertEquals(-3.0, converter.fromString("-3"));
            assertNull(converter.fromString("  "));
            assertThrows(InputException.class, () -> converter.fromString("12kg"));
        });
    }

    // ---------------------------------------------------------------- date pickers

    @Test
    void datePickerRefusesLetters() {
        Fx.run(() -> {
            InputGuard.editing = control -> true;
            DatePicker picker = new DatePicker();
            picker.setConverter(converter("dd/MM/yyyy"));
            InputGuard.apply(picker);
            TextField editor = picker.getEditor();
            editor.appendText("15");
            editor.appendText("a");
            editor.appendText("/");
            editor.appendText("03/2026");
            editor.appendText("x");
            assertEquals("15/03/2026", editor.getText());
        });
    }

    @Test
    void datePickerWithDefaultConverterIsGuardedToo() {
        Fx.run(() -> {
            InputGuard.editing = control -> true;
            DatePicker picker = new DatePicker();
            InputGuard.apply(picker);
            TextField editor = picker.getEditor();
            editor.appendText("q");
            editor.appendText("1");
            assertEquals("1", editor.getText());
        });
    }

    @Test
    void dateFormatWithMonthNamesIsNotRestricted() {
        Fx.run(() -> {
            InputGuard.editing = control -> true;
            DatePicker picker = new DatePicker();
            picker.setConverter(converter("dd MMM yyyy"));
            InputGuard.apply(picker);
            picker.getEditor().appendText("15 Mar 2026");
            assertEquals("15 Mar 2026", picker.getEditor().getText());
        });
    }

    @Test
    void valueChosenByThePickerPassesTheGuard() {
        Fx.run(() -> {
            InputGuard.editing = control -> true;
            DatePicker picker = new DatePicker();
            picker.setConverter(converter("yyyy-MM-dd"));
            InputGuard.apply(picker);
            // What the picker's skin does after a date is clicked in the popup.
            picker.getEditor().setText(picker.getConverter().toString(LocalDate.of(2026, 3, 15)));
            assertEquals("2026-03-15", picker.getEditor().getText());
        });
    }

    @Test
    void textSetByTheProgramInAFocusedDatePickerIsKept() {
        Fx.run(() -> {
            InputGuard.editing = control -> true;
            DatePicker picker = new DatePicker();
            picker.setConverter(converter("dd/MM/yyyy"));
            InputGuard.apply(picker);
            picker.getEditor().setText("15 Mar 2026");
            assertEquals("15 Mar 2026", picker.getEditor().getText());
            picker.getEditor().appendText("x");
            assertEquals("15 Mar 2026", picker.getEditor().getText());
        });
    }

    @Test
    void impossibleDateIsFlaggedOnLeaving() {
        Fx.run(() -> {
            Picker picker = new Picker();
            picker.setConverter(converter("dd/MM/yyyy"));
            InputGuard.apply(picker);

            InputGuard.editing = control -> true;
            picker.focus(true);
            picker.getEditor().setText("99/99/9999");
            quietly(() -> picker.focus(false));
            assertTrue(picker.getPseudoClassStates().contains(Feedback.INVALID));
        });
    }

    /**
     * The case of a form: the picker already shows a date, and its skin ties the editor's focus to the
     * picker's. On leaving, JavaFX writes that date back into the editor before the guard looks, and
     * that must not be taken for what the user typed.
     */
    @Test
    void impossibleDateIsFlaggedWhenThePickerHadADate() {
        Fx.run(() -> {
            LocalDate lastGood = LocalDate.of(2026, 3, 15);
            Picker picker = new Picker();
            picker.setConverter(converter("dd/MM/yyyy"));
            picker.setValue(lastGood);
            new Scene(new VBox(picker)).getRoot().applyCss();
            InputGuard.apply(picker);

            picker.focus(true);
            assertTrue(picker.getEditor().isFocused(), "the skin gives the editor the picker's focus");
            picker.getEditor().setText("45/13/2026");
            quietly(() -> picker.focus(false));
            assertTrue(picker.getPseudoClassStates().contains(Feedback.INVALID));
            assertEquals(lastGood, picker.getValue());
        });
    }

    /**
     * Runs a focus change whose commit fails to parse the text. JavaFX 21 reports that failure to the
     * thread's handler; keep that expected noise out of the build log.
     */
    private static void quietly(Runnable action) {
        Thread fxThread = Thread.currentThread();
        Thread.UncaughtExceptionHandler handler = fxThread.getUncaughtExceptionHandler();
        fxThread.setUncaughtExceptionHandler((thread, error) -> { });
        try {
            action.run();
        } finally {
            fxThread.setUncaughtExceptionHandler(handler);
        }
    }

    @Test
    void realDateIsNotFlagged() {
        Fx.run(() -> {
            Picker picker = new Picker();
            picker.setConverter(converter("dd/MM/yyyy"));
            InputGuard.apply(picker);

            InputGuard.editing = control -> true;
            picker.focus(true);
            picker.getEditor().setText("15/03/2026");
            picker.focus(false);
            assertFalse(picker.getPseudoClassStates().contains(Feedback.INVALID));
        });
    }

    @Test
    void freeTextDatePickerIsNotGuarded() {
        Fx.run(() -> {
            DatePicker picker = new DatePicker();
            InputGuard.apply(picker);
            assertNotNull(picker.getEditor().getTextFormatter());
            InputGuard.freeText(picker);
            assertNull(picker.getEditor().getTextFormatter());
        });
    }
}
