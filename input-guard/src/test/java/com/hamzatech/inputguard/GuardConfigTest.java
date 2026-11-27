package com.hamzatech.inputguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import javafx.scene.control.DatePicker;
import javafx.scene.control.TextInputControl;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Each switch of {@link GuardConfig}, through {@link InputGuard#install(GuardConfig)} as an application uses it. */
class GuardConfigTest {

    @AfterEach
    void restoreDefaults() {
        InputGuard.install(new GuardConfig());
        InputGuard.editing = TextInputControl::isFocused;
    }

    private static InputGuardFxTest.Field focusedIntegerField() {
        InputGuardFxTest.Field field = new InputGuardFxTest.Field();
        field.getStyleClass().add(Markers.INTEGER);
        InputGuard.apply(field);
        field.focus(true);
        return field;
    }

    @Test
    void defaultsSuitMostApplications() {
        GuardConfig config = new GuardConfig();
        assertTrue(config.feedback());
        assertTrue(config.guardDates());
        assertFalse(config.devWarnings(), "unless the JVM runs with -Dinputguard.dev=true");
    }

    @Test
    void devWarningsFollowTheSystemPropertyWhenTheConfigIsCreated() {
        String before = System.getProperty("inputguard.dev");
        try {
            System.setProperty("inputguard.dev", "true");
            assertTrue(new GuardConfig().devWarnings());
            assertFalse(new GuardConfig().devWarnings(false).devWarnings(), "the switch still wins");
        } finally {
            if (before == null) {
                System.clearProperty("inputguard.dev");
            } else {
                System.setProperty("inputguard.dev", before);
            }
        }
    }

    @Test
    void feedbackOffRefusesWithoutTheFlash() {
        Fx.run(() -> {
            InputGuardFxTest.Field flashing = focusedIntegerField();
            flashing.appendText("a");
            assertTrue(flashing.getPseudoClassStates().contains(Feedback.INVALID), "on by default");

            InputGuard.install(new GuardConfig().feedback(false));
            InputGuardFxTest.Field quiet = focusedIntegerField();
            quiet.appendText("1");
            quiet.appendText("a");
            assertEquals("1", quiet.getText(), "the letter is still refused");
            assertFalse(quiet.getPseudoClassStates().contains(Feedback.INVALID));
        });
    }

    @Test
    void feedbackOffLeavesAnImpossibleDateUnflagged() {
        Fx.run(() -> {
            InputGuard.install(new GuardConfig().feedback(false));
            InputGuardFxTest.Picker picker = new InputGuardFxTest.Picker();
            picker.setConverter(InputGuardFxTest.converter("dd/MM/yyyy"));
            InputGuard.apply(picker);

            InputGuard.editing = control -> true;
            picker.focus(true);
            picker.getEditor().setText("99/99/9999");
            quietly(() -> picker.focus(false));
            assertFalse(picker.getPseudoClassStates().contains(Feedback.INVALID));
        });
    }

    @Test
    void guardDatesOffLeavesDatePickersAlone() {
        Fx.run(() -> {
            DatePicker guarded = new DatePicker();
            InputGuard.apply(guarded);
            assertNotNull(guarded.getEditor().getTextFormatter(), "on by default");

            InputGuard.install(new GuardConfig().guardDates(false));
            DatePicker fresh = new DatePicker();
            InputGuard.apply(fresh);
            assertNull(fresh.getEditor().getTextFormatter());
            fresh.getEditor().appendText("abc");
            assertEquals("abc", fresh.getEditor().getText());

            // A picker guarded earlier is released the next time the guard looks at it.
            InputGuard.apply(guarded);
            assertNull(guarded.getEditor().getTextFormatter());
        });
    }

    @Test
    void guardDatesOffStillGuardsNumberFields() {
        Fx.run(() -> {
            InputGuard.install(new GuardConfig().guardDates(false));
            InputGuardFxTest.Field field = focusedIntegerField();
            field.appendText("1a2");
            field.appendText("3");
            assertEquals("3", field.getText());
        });
    }

    @Test
    void devWarningsLogAnUnmarkedFieldThatLooksNumericOnce() {
        List<String> warnings = captureWarnings();
        try {
            Fx.run(() -> {
                assertTrue(NameHints.looksNumeric("txtConfigTestAmount"));
                InputGuardFxTest.Field off = new InputGuardFxTest.Field();
                off.setId("txtConfigTestAmount");
                InputGuard.apply(off);
                assertEquals(List.of(), warnings, "off by default");

                InputGuard.install(new GuardConfig().devWarnings(true));
                InputGuardFxTest.Field on = new InputGuardFxTest.Field();
                on.setId("txtConfigTestAmount");
                InputGuard.apply(on);
                InputGuard.apply(on);
                assertEquals(1, warnings.size(), warnings.toString());
                assertTrue(warnings.get(0).contains("txtConfigTestAmount"), warnings.get(0));

                InputGuardFxTest.Field text = new InputGuardFxTest.Field();
                text.setId("txtConfigTestCustomerName");
                InputGuard.apply(text);
                InputGuardFxTest.Field marked = new InputGuardFxTest.Field();
                marked.setId("txtConfigTestMarkedTotal");
                marked.getStyleClass().add(Markers.DECIMAL);
                InputGuard.apply(marked);
                assertEquals(1, warnings.size(), "only unmarked fields whose name looks numeric: " + warnings);
            });
        } finally {
            releaseWarnings();
        }
    }

    // ---------------------------------------------------------------- helpers

    /** InputGuard logs through System.Logger, which goes to java.util.logging when nothing else is set up. */
    private static final Logger JUL = Logger.getLogger(InputGuard.class.getName());
    private Handler capture;

    private List<String> captureWarnings() {
        List<String> warnings = new CopyOnWriteArrayList<>();
        capture = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record.getLevel().intValue() >= Level.WARNING.intValue()) {
                    warnings.add(record.getMessage());
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        JUL.addHandler(capture);
        return warnings;
    }

    private void releaseWarnings() {
        JUL.removeHandler(capture);
    }

    /** See {@code InputGuardFxTest.quietly}: JavaFX 21 reports the failed commit to the thread's handler. */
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
}
