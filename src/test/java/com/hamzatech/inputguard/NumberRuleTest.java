package com.hamzatech.inputguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class NumberRuleTest {

    private static String type(NumberRule rule, String old, String inserted) {
        return rule.filter(old, old.length(), old.length(), inserted);
    }

    @Test
    void integerAcceptsDigitsOnly() {
        NumberRule rule = NumberRule.integer(false);
        assertEquals("7", type(rule, "12", "7"));
        assertNull(type(rule, "12", "a"));
        assertNull(type(rule, "12", "."));
        assertNull(type(rule, "", "-"));
    }

    @Test
    void signedAllowsOneLeadingMinus() {
        NumberRule rule = NumberRule.integer(true);
        assertEquals("-", type(rule, "", "-"));
        assertNull(type(rule, "-5", "-"));
        assertNull(type(rule, "5", "-"));
    }

    @Test
    void decimalHonoursScale() {
        NumberRule rule = NumberRule.decimal(2, false);
        assertEquals(".", type(rule, "12", "."));
        assertEquals("4", type(rule, "12.3", "4"));
        assertNull(type(rule, "12.34", "5"));
        assertNull(type(rule, "12.3", "."));
    }

    @Test
    void decimalWithoutScaleTakesAnyFraction() {
        NumberRule rule = NumberRule.decimal(-1, false);
        assertEquals("9", type(rule, "0.123456", "9"));
    }

    @Test
    void digitsStopAtTheLimit() {
        NumberRule rule = NumberRule.integer(true, 3);
        assertEquals("3", type(rule, "-12", "3"));
        assertNull(type(rule, "-123", "4"));
        assertNull(type(rule, "", "1234"));
        // A full field takes no digit in the middle, but a digit can still replace another.
        assertNull(rule.filter("123", 0, 0, "9"));
        assertEquals("9", rule.filter("123", 0, 1, "9"));
    }

    @Test
    void decimalLimitCountsOnlyTheDigitsBeforeThePoint() {
        NumberRule rule = NumberRule.decimal(2, false, 3);
        assertEquals(".", type(rule, "123", "."));
        assertEquals("5", type(rule, "123.4", "5"));
        assertNull(type(rule, "123", "4"));
        assertNull(rule.filter("123.45", 0, 0, "9"));
        assertNull(type(rule, "", "1,234.5"));
        assertEquals("0.5", rule.tidy(".5"));
    }

    @Test
    void deletingThePointCannotJoinTooManyDigits() {
        NumberRule rule = NumberRule.decimal(2, false, 3);
        assertNull(rule.filter("123.45", 3, 4, ""));
        assertEquals("", rule.filter("12.3", 2, 3, ""));
        assertEquals("", rule.filter("123.45", 5, 6, ""));
        // Text that already breaks the rule, as the program may set it, can always be shortened.
        assertEquals("", rule.filter("12345", 4, 5, ""));
        assertEquals("", rule.filter("1,250.00", 1, 2, ""));
    }

    @Test
    void withoutALimitEighteenDigitsFitAndNoMore() {
        String eighteen = "9".repeat(18);
        NumberRule rule = NumberRule.integer(false);
        assertEquals("9", type(rule, eighteen.substring(1), "9"));
        assertNull(type(rule, eighteen, "9"));
        assertNull(type(NumberRule.decimal(2, true), "-" + eighteen, "9"));
    }

    @Test
    void arabicDigitsBecomeAscii() {
        assertEquals("5", type(NumberRule.integer(false), "", "\u0665"));
        assertEquals(".", type(NumberRule.decimal(2, false), "1", "\u066B"));
    }

    @Test
    void pastedNumberIsCleaned() {
        NumberRule rule = NumberRule.decimal(2, false);
        assertEquals("1250.50", type(rule, "", "1,250.50"));
        assertEquals("1250", type(rule, "", " 1250 "));
        assertEquals("123", type(rule, "", "\u0661\u0662\u0663"));
    }

    @Test
    void pastedTextThatIsNotANumberIsRefused() {
        NumberRule rule = NumberRule.decimal(2, false);
        assertNull(type(rule, "", "abc"));
        assertNull(type(rule, "", "12abc"));
        // A point and a comma that do not form a thousands group: no guessing.
        assertNull(type(rule, "", "1.250,50"));
        assertNull(type(rule, "", "1,2,3"));
    }

    @Test
    void loneCommaIsADecimalComma() {
        NumberRule rule = NumberRule.decimal(2, false);
        assertEquals(".", type(rule, "12", ","));
        assertEquals("12.5", type(rule, "", "12,5"));
        assertNull(type(NumberRule.integer(false), "12", ","));
    }

    @Test
    void editingInTheMiddleIsChecked() {
        NumberRule rule = NumberRule.decimal(2, false);
        // "1.25" with a digit inserted before the point stays valid.
        assertEquals("9", rule.filter("1.25", 1, 1, "9"));
        // Replacing the point with a letter is not.
        assertNull(rule.filter("1.25", 1, 2, "x"));
    }

    @Test
    void textSetByTheProgramDoesNotTrapTheUser() {
        NumberRule rule = NumberRule.decimal(2, false);
        // "1,250.00" was shown by the application; digits still go in, letters still do not.
        assertEquals("5", type(rule, "1,250.00", "5"));
        assertNull(type(rule, "1,250.00", "x"));
    }

    @Test
    void tidyFinishesHalfTypedNumbers() {
        NumberRule rule = NumberRule.decimal(2, true);
        assertEquals("12", rule.tidy("12."));
        assertEquals("0.5", rule.tidy(".5"));
        assertEquals("-0.5", rule.tidy("-.5"));
        assertEquals("", rule.tidy("-"));
        assertEquals("", rule.tidy("."));
        assertEquals("12.50", rule.tidy("12.50"));
        assertEquals("1,250.00", rule.tidy("1,250.00"));
    }
}
