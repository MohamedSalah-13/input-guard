package com.hamzatech.inputguard;

import javafx.animation.PauseTransition;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.util.Duration;

/** Briefly marks a control with the {@code :guard-invalid} pseudo-class so the user sees a refusal. */
final class Feedback {

    static final PseudoClass INVALID = PseudoClass.getPseudoClass("guard-invalid");

    private static final String KEY = "com.hamzatech.inputguard.flash";
    private static String stylesheet;

    private Feedback() {
    }

    /** A character was refused. */
    static void rejected(Node control) {
        flash(control, Duration.millis(220));
    }

    /** What the user typed was dropped because it is not a valid value. */
    static void invalid(Node control) {
        flash(control, Duration.millis(1800));
    }

    private static void flash(Node control, Duration duration) {
        if (!InputGuard.config().feedback()) {
            return;
        }
        Scene scene = control.getScene();
        if (scene != null) {
            String css = stylesheet();
            if (css != null && !scene.getStylesheets().contains(css)) {
                scene.getStylesheets().add(css);
            }
        }
        if (control.getProperties().get(KEY) instanceof PauseTransition running) {
            running.stop();
        }
        control.pseudoClassStateChanged(INVALID, true);
        PauseTransition pause = new PauseTransition(duration);
        pause.setOnFinished(event -> {
            control.pseudoClassStateChanged(INVALID, false);
            control.getProperties().remove(KEY);
        });
        control.getProperties().put(KEY, pause);
        pause.play();
    }

    private static String stylesheet() {
        if (stylesheet == null) {
            var url = Feedback.class.getResource("input-guard.css");
            stylesheet = url == null ? null : url.toExternalForm();
        }
        return stylesheet;
    }
}
