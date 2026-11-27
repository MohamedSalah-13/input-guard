package com.hamzatech.inputguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.concurrent.atomic.AtomicBoolean;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The whole path with nothing replaced: {@code install()}, a real window with the real focus, and key
 * events going through the controls' own key handling. Skipped when the window cannot get the focus.
 */
class EndToEndTest {

    private Stage stage;
    private TextField name;
    private TextField qty;
    private TextField price;
    private DatePicker date;

    @AfterEach
    void close() {
        Fx.run(() -> {
            if (stage != null) {
                stage.hide();
            }
        });
    }

    private static void type(Node target, String text) {
        for (char c : text.toCharArray()) {
            String character = String.valueOf(c);
            target.fireEvent(new KeyEvent(KeyEvent.KEY_TYPED, character, "", KeyCode.UNDEFINED,
                    false, false, false, false));
        }
    }

    @Test
    void typingIntoGuardedFieldsOfARealWindow() throws InterruptedException {
        Fx.run(() -> {
            InputGuard.install();
            name = new TextField();
            qty = new TextField();
            qty.getStyleClass().add("integer");
            price = new TextField();
            price.getStyleClass().add("decimal-2");
            date = new DatePicker();
            date.setConverter(InputGuardFxTest.converter("dd/MM/yyyy"));
            stage = new Stage(StageStyle.UTILITY);
            stage.setOpacity(0);
            stage.setScene(new Scene(new VBox(name, qty, price, date), 200, 160));
            stage.show();
            stage.requestFocus();
        });

        AtomicBoolean focused = new AtomicBoolean();
        for (int i = 0; i < 30 && !focused.get(); i++) {
            Thread.sleep(100);
            Fx.run(() -> focused.set(stage.isFocused()));
        }
        assumeTrue(focused.get(), "the test window did not get the keyboard focus");

        Fx.run(() -> {
            name.requestFocus();
            type(name, "Ali 5");
            assertEquals("Ali 5", name.getText());
            assertNull(name.getTextFormatter());

            qty.requestFocus();
            assertTrue(qty.isFocused());
            type(qty, "1a2.b3");
            assertEquals("123", qty.getText());

            price.requestFocus();
            type(price, "9x9.5q07");
            assertEquals("99.50", price.getText());

            date.requestFocus();
            type(date, "1x5/0y3/2026");
            assertEquals("15/03/2026", date.getEditor().getText());

            // Leaving a half-typed number tidies it.
            price.requestFocus();
            price.clear();
            type(price, "7.");
            qty.requestFocus();
            assertEquals("7", price.getText());
        });
    }
}
