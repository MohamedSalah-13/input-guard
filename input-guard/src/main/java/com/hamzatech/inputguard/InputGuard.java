package com.hamzatech.inputguard;

import java.lang.System.Logger.Level;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Cell;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Window;
import javafx.util.StringConverter;

/**
 * Keeps letters out of numeric and date fields across a whole JavaFX application.
 *
 * <p>Call {@link #install()} once in {@code Application.start()}. From then on the guard watches every
 * window, and protects a field the moment it receives the focus:
 * <ul>
 *   <li>every {@link DatePicker}, with no marker needed;</li>
 *   <li>every {@link TextField} carrying a style class from {@link Markers}, such as
 *       {@code integer} or {@code decimal-2};</li>
 *   <li>the editor of a table cell whose column carries such a style class.</li>
 * </ul>
 *
 * <p>Only what the user types or pastes is checked. Text set by the program is left alone, and a field
 * that already has its own {@link TextFormatter} is never touched.
 */
public final class InputGuard {

    private static final System.Logger LOG = System.getLogger(InputGuard.class.getName());

    private static final String KEY = "com.hamzatech.inputguard";
    private static final String KEY_SPEC = KEY + ".spec";
    private static final LocalDate SAMPLE_DATE = LocalDate.of(2001, 12, 23);
    private static final String DATE_SEPARATORS = "/-. ";
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    /**
     * A field without the focus is being changed by the program, whatever method it calls; with the
     * focus, see {@link #setByProgram}. Replaced in tests.
     */
    static Predicate<TextInputControl> editing = TextInputControl::isFocused;

    private static volatile GuardConfig config = new GuardConfig();
    private static boolean installed;

    private InputGuard() {
    }

    // ------------------------------------------------------------------ installation

    /** Guards every window of the application, present and future. Call once at startup. */
    public static void install() {
        install(new GuardConfig());
    }

    public static synchronized void install(GuardConfig guardConfig) {
        config = Objects.requireNonNull(guardConfig, "guardConfig");
        if (installed) {
            return;
        }
        installed = true;
        Runnable hook = () -> {
            Window.getWindows().addListener((ListChangeListener<Window>) change -> {
                while (change.next()) {
                    for (Window window : change.getAddedSubList()) {
                        watch(window);
                    }
                }
            });
            for (Window window : List.copyOf(Window.getWindows())) {
                watch(window);
            }
        };
        if (Platform.isFxApplicationThread()) {
            hook.run();
        } else {
            try {
                Platform.runLater(hook);
            } catch (IllegalStateException toolkitNotStarted) {
                hook.run(); // nothing else is running yet, so registering from this thread is safe
            }
        }
    }

    private static void watch(Window window) {
        if (window.getProperties().putIfAbsent(KEY, Boolean.TRUE) != null) {
            return;
        }
        window.sceneProperty().addListener((obs, old, scene) -> {
            if (scene != null) {
                watch(scene);
            }
        });
        if (window.getScene() != null) {
            watch(window.getScene());
        }
    }

    /** Guards one scene. Only needed when {@link #install()} is not used. */
    public static void watch(Scene scene) {
        if (scene.getProperties().putIfAbsent(KEY, Boolean.TRUE) != null) {
            return;
        }
        // A field cannot be typed into before it has the focus, so this is early enough, and it also
        // covers fields created later, such as table cell editors.
        scene.focusOwnerProperty().addListener((obs, old, owner) -> guard(owner));
        guard(scene.getFocusOwner());
    }

    static boolean isWatched(Scene scene) {
        return scene.getProperties().containsKey(KEY);
    }

    static GuardConfig config() {
        return config;
    }

    private static void guard(Node focusOwner) {
        try {
            if (focusOwner instanceof DatePicker picker) {
                apply(picker);
            } else if (focusOwner instanceof TextField field) {
                apply(field);
            }
        } catch (RuntimeException e) {
            // The guard must never break the screen it protects.
            LOG.log(Level.WARNING, "Input guard could not be applied to " + focusOwner, e);
        }
    }

    // ------------------------------------------------------------------ marking from code

    /** Digits only. For fields built in code; in FXML use {@code styleClass="integer"}. */
    public static <T extends TextField> T integer(T field) {
        return mark(field, Markers.INTEGER);
    }

    /** Digits with a decimal point. */
    public static <T extends TextField> T decimal(T field) {
        return mark(field, Markers.DECIMAL);
    }

    /** Digits with a decimal point and at most {@code scale} fraction digits. */
    public static <T extends TextField> T decimal(T field, int scale) {
        if (scale < 0 || scale > 99) {
            throw new IllegalArgumentException("scale must be between 0 and 99: " + scale);
        }
        return mark(field, Markers.DECIMAL + "-" + scale);
    }

    /** Also allows a leading minus sign. Combine with {@link #integer} or {@link #decimal}. */
    public static <T extends TextField> T signed(T field) {
        if (!field.getStyleClass().contains(Markers.SIGNED)) {
            field.getStyleClass().add(Markers.SIGNED);
        }
        apply(field);
        return field;
    }

    /**
     * At most {@code digits} digits before the decimal point; in FXML use {@code styleClass="max-digits-6"}.
     * Combine with {@link #integer} or {@link #decimal}. Without it a field stops at 18 digits.
     */
    public static <T extends TextField> T maxDigits(T field, int digits) {
        if (digits < 1 || digits > 99) {
            throw new IllegalArgumentException("digits must be between 1 and 99: " + digits);
        }
        field.getStyleClass().removeIf(name -> Markers.MAX_DIGITS_N.matcher(name).matches());
        field.getStyleClass().add(Markers.MAX_DIGITS + "-" + digits);
        apply(field);
        return field;
    }

    /** Opt-out: the field (or date picker) takes any text and the scanner stops asking about it. */
    public static <T extends Control> T freeText(T control) {
        control.getStyleClass().removeIf(Markers::isMarker);
        control.getStyleClass().add(Markers.FREE_TEXT);
        if (control instanceof DatePicker picker) {
            apply(picker);
        } else if (control instanceof TextField field) {
            apply(field);
        }
        return control;
    }

    private static <T extends TextField> T mark(T field, String marker) {
        field.getStyleClass().removeIf(Markers::isMarker);
        field.getStyleClass().add(marker);
        apply(field);
        return field;
    }

    // ------------------------------------------------------------------ numeric fields

    private static final class State {
        FieldSpec spec;
        NumberRule rule;
        TextFormatter<String> formatter;
        /** Date pickers: what the user last typed, until it has been checked. */
        String typed;
    }

    /** Reads the field's markers and attaches, replaces or removes the guard accordingly. */
    public static void apply(TextField field) {
        FieldSpec spec = resolve(field);
        State state = (State) field.getProperties().get(KEY);
        if (spec == null || spec.kind() == FieldSpec.Kind.FREE) {
            detach(field, state);
            if (spec == null) {
                warnIfSuspicious(field);
            }
            return;
        }
        if (state == null) {
            State created = new State();
            field.getProperties().put(KEY, created);
            field.focusedProperty().addListener((obs, was, focused) -> {
                if (!focused) {
                    tidy(field, created);
                }
            });
            state = created;
        }
        TextFormatter<?> current = field.getTextFormatter();
        if (current != null && current != state.formatter) {
            return; // the application formats this field itself
        }
        if (current == null || !spec.equals(state.spec)) {
            state.spec = spec;
            state.rule = spec.rule();
            state.formatter = new TextFormatter<>(numberFilter(state.rule));
            field.setTextFormatter(state.formatter);
        }
    }

    /** Used by {@link GuardedCells}: the spec comes from the cell, not from style classes. */
    static void apply(TextField field, FieldSpec spec) {
        field.getProperties().put(KEY_SPEC, spec);
        apply(field);
    }

    private static FieldSpec resolve(TextField field) {
        if (field.getProperties().get(KEY_SPEC) instanceof FieldSpec explicit) {
            return explicit;
        }
        FieldSpec own = FieldSpec.fromStyleClasses(field.getStyleClass());
        if (own != null) {
            return own;
        }
        // A cell editor takes its markers from the cell, which inherits the column's style classes.
        Parent parent = field.getParent();
        for (int depth = 0; parent != null && depth < 4; depth++, parent = parent.getParent()) {
            if (parent instanceof Cell<?> cell) {
                return FieldSpec.fromStyleClasses(cell.getStyleClass());
            }
        }
        return null;
    }

    private static void detach(TextField field, State state) {
        if (state != null && state.formatter != null) {
            if (field.getTextFormatter() == state.formatter) {
                field.setTextFormatter(null);
            }
            state.formatter = null;
            state.spec = null;
            state.rule = null;
        }
    }

    /**
     * True for text the program set with {@code setText} or a binding. JavaFX hands the filter such a
     * change as a replacement of the whole text that leaves the caret at 0, while typing and pasting
     * always leave the caret after what they inserted. The focus alone cannot tell the two apart: a form
     * that loads a record while the cursor is in one of its fields sets that field while it is focused.
     */
    private static boolean setByProgram(TextFormatter.Change change) {
        return !change.getText().isEmpty()
                && change.getRangeStart() == 0
                && change.getRangeEnd() == change.getControlText().length()
                && change.getAnchor() == 0
                && change.getCaretPosition() == 0;
    }

    private static UnaryOperator<TextFormatter.Change> numberFilter(NumberRule rule) {
        return change -> {
            // Deletions go to the rule too: removing the point can join more digits than the field allows.
            if (!change.isContentChange() || setByProgram(change)) {
                return change;
            }
            if (!(change.getControl() instanceof TextInputControl control) || !editing.test(control)) {
                return change;
            }
            String accepted = rule.filter(change.getControlText(), change.getRangeStart(),
                    change.getRangeEnd(), change.getText());
            if (accepted == null) {
                Feedback.rejected(control);
                return null;
            }
            if (!accepted.equals(change.getText())) {
                change.setText(accepted);
                int caret = change.getRangeStart() + accepted.length();
                change.selectRange(caret, caret);
            }
            return change;
        };
    }

    private static void tidy(TextField field, State state) {
        if (state.rule == null || field.getTextFormatter() != state.formatter || field.textProperty().isBound()) {
            return;
        }
        String text = field.getText();
        String tidy = state.rule.tidy(text);
        if (tidy != null && !tidy.equals(text)) {
            field.setText(tidy);
        }
    }

    private static void warnIfSuspicious(TextField field) {
        if (!config.devWarnings()) {
            return;
        }
        String id = field.getId();
        if (id != null && NameHints.looksNumeric(id) && WARNED.add(id)) {
            LOG.log(Level.WARNING, "TextField '" + id + "' looks numeric but has no input-guard marker."
                    + " Add styleClass \"integer\" or \"decimal\", or \"free-text\" if it really takes text.");
        }
    }

    // ------------------------------------------------------------------ date pickers

    /** Attaches the guard to a date picker, or removes it when the picker is marked {@code free-text}. */
    public static void apply(DatePicker picker) {
        TextField editor = picker.getEditor();
        State state = (State) editor.getProperties().get(KEY);
        if (!config.guardDates() || picker.getStyleClass().contains(Markers.FREE_TEXT)) {
            detach(editor, state);
            return;
        }
        if (state == null) {
            State created = new State();
            editor.getProperties().put(KEY, created);
            // The picker silently drops a typed text it cannot parse; these two hooks tell the user.
            picker.focusedProperty().addListener((obs, was, focused) -> {
                if (!focused) {
                    checkTypedDate(picker, created);
                }
            });
            picker.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.ENTER) {
                    checkTypedDate(picker, created);
                }
            });
            state = created;
        }
        TextFormatter<?> current = editor.getTextFormatter();
        if (current != null && current != state.formatter) {
            return;
        }
        if (current == null) {
            state.formatter = new TextFormatter<>(dateFilter(picker, state));
            editor.setTextFormatter(state.formatter);
        }
    }

    private static UnaryOperator<TextFormatter.Change> dateFilter(DatePicker picker, State state) {
        return change -> {
            if (!change.isContentChange()) {
                return change;
            }
            if (!(change.getControl() instanceof TextInputControl editor) || !editing.test(editor)) {
                return change;
            }
            String inserted = change.getText();
            if (!inserted.isEmpty() && !setByProgram(change)) {
                // What the picker itself writes shows which characters its date format needs.
                String sample = render(picker, SAMPLE_DATE);
                boolean formatHasWords = sample != null && sample.chars().anyMatch(Character::isLetter);
                if (!formatHasWords) {
                    for (int i = 0; i < inserted.length(); i++) {
                        char c = inserted.charAt(i);
                        boolean ok = Character.isDigit(c) || DATE_SEPARATORS.indexOf(c) >= 0
                                || (sample != null && sample.indexOf(c) >= 0)
                                || Character.getType(c) == Character.FORMAT;
                        if (!ok) {
                            Feedback.rejected(picker);
                            return null;
                        }
                    }
                }
            }
            // Only text that arrives while the picker has the focus is the user's. When the picker loses
            // the focus over a text it cannot read, JavaFX 23 puts the last good date back in the editor
            // (JavaFX 21 left the text alone) before the focus listener below checks what was typed; the
            // editor still looks focused then, but the picker no longer is. Recording that date would hide
            // the slip.
            if (picker.isFocused()) {
                state.typed = change.getControlNewText();
            }
            return change;
        };
    }

    private static void checkTypedDate(DatePicker picker, State state) {
        String typed = state.typed;
        state.typed = null;
        if (state.formatter == null || typed == null || typed.isBlank()) {
            return;
        }
        StringConverter<LocalDate> converter = picker.getConverter();
        if (converter == null) {
            return;
        }
        boolean valid;
        try {
            valid = converter.fromString(typed) != null;
        } catch (RuntimeException notADate) {
            valid = false;
        }
        if (!valid) {
            Feedback.invalid(picker);
        }
    }

    private static String render(DatePicker picker, LocalDate date) {
        StringConverter<LocalDate> converter = picker.getConverter();
        if (converter == null) {
            return null;
        }
        try {
            return converter.toString(date);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
