package com.hamzatech.inputguard;

/** Switches for {@link InputGuard#install(GuardConfig)}. The defaults suit most applications. */
public final class GuardConfig {

    private boolean feedback = true;
    private boolean guardDates = true;
    private boolean devWarnings = Boolean.getBoolean("inputguard.dev");

    /** Flash the field red when a character is refused or a typed date is not a real date. Default: on. */
    public GuardConfig feedback(boolean on) {
        this.feedback = on;
        return this;
    }

    /** Guard every {@code DatePicker} without any marker. Default: on. */
    public GuardConfig guardDates(boolean on) {
        this.guardDates = on;
        return this;
    }

    /**
     * Log a warning when an unmarked text field whose id looks numeric gets the focus.
     * Default: off, or on when the JVM runs with {@code -Dinputguard.dev=true}.
     */
    public GuardConfig devWarnings(boolean on) {
        this.devWarnings = on;
        return this;
    }

    public boolean feedback() {
        return feedback;
    }

    public boolean guardDates() {
        return guardDates;
    }

    public boolean devWarnings() {
        return devWarnings;
    }
}
