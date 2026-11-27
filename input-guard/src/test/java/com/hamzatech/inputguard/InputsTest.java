package com.hamzatech.inputguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import javafx.scene.control.TextField;

import org.junit.jupiter.api.Test;

class InputsTest {

    @Test
    void blankReadsAsNull() {
        assertNull(Inputs.parseDecimalOrNull(null));
        assertNull(Inputs.parseDecimalOrNull(""));
        assertNull(Inputs.parseDecimalOrNull("   "));
        assertNull(Inputs.parseDecimalOrNull("-"));
        assertNull(Inputs.parseLongOrNull(""));
    }

    @Test
    void parsesPlainGroupedAndArabicNumbers() {
        assertEquals(new BigDecimal("1250.50"), Inputs.parseDecimalOrNull("1250.50"));
        assertEquals(new BigDecimal("1250.50"), Inputs.parseDecimalOrNull(" 1,250.50 "));
        assertEquals(new BigDecimal("12.5"), Inputs.parseDecimalOrNull("\u0661\u0662\u066B\u0665"));
        assertEquals(new BigDecimal("-3"), Inputs.parseDecimalOrNull("-3"));
        assertEquals(new BigDecimal("12.5"), Inputs.parseDecimalOrNull("12,5"));
        assertEquals(12L, Inputs.parseLongOrNull("12.00"));
    }

    @Test
    void garbageIsAnErrorNotZero() {
        assertThrows(IllegalArgumentException.class, () -> Inputs.parseDecimalOrNull("12abc"));
        assertThrows(IllegalArgumentException.class, () -> Inputs.parseDecimalOrNull("1.250,50"));
        assertThrows(IllegalArgumentException.class, () -> Inputs.parseDecimalOrNull("1e5"));
        assertThrows(IllegalArgumentException.class, () -> Inputs.parseLongOrNull("12.5"));
    }

    @Test
    void aWholeNumberTooLongForALongIsCalledTooLarge() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Inputs.parseLongOrNull("9".repeat(25)));
        assertTrue(e.getMessage().contains("too large"), e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> Inputs.parseLongOrNull("12.5"));
        assertTrue(e.getMessage().contains("not a whole number"), e.getMessage());
    }

    @Test
    void emptyFieldReadsAsZero() {
        Fx.run(() -> {
            TextField field = new TextField();
            assertEquals(BigDecimal.ZERO, Inputs.decimal(field));
            assertNull(Inputs.decimalOrNull(field));
            assertEquals(0, Inputs.integer(field));
            assertNull(Inputs.integerOrNull(field));
            assertEquals(0L, Inputs.longValue(field));

            field.setText("42");
            assertEquals(42, Inputs.integer(field));
            assertEquals(new BigDecimal("42"), Inputs.decimal(field));
        });
    }

    @Test
    void errorNamesTheField() {
        Fx.run(() -> {
            TextField field = new TextField("abc");
            field.setId("txtPrice");
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Inputs.decimal(field));
            assertTrue(e.getMessage().contains("txtPrice"), e.getMessage());
        });
    }

    @Test
    void parsingTextGivesTheReasonAndTheTextButNoField() {
        InputException e = assertThrows(InputException.class, () -> Inputs.parseDecimalOrNull("12abc"));
        assertEquals(InputException.Reason.NOT_A_NUMBER, e.reason());
        assertEquals("12abc", e.text());
        assertNull(e.field());

        e = assertThrows(InputException.class, () -> Inputs.parseLongOrNull("١٢٫٥"));
        assertEquals(InputException.Reason.NOT_A_WHOLE_NUMBER, e.reason());
        assertEquals("١٢٫٥", e.text(), "the text as the user wrote it, not cleaned");

        e = assertThrows(InputException.class, () -> Inputs.parseLongOrNull("9".repeat(25)));
        assertEquals(InputException.Reason.TOO_LARGE, e.reason());
    }

    @Test
    void readingAFieldGivesTheFieldSoTheAppCanSayWhyAndFocusIt() {
        Fx.run(() -> {
            TextField price = new TextField("abc");
            price.setId("txtPrice");
            InputException e = assertThrows(InputException.class, () -> Inputs.decimal(price));
            assertSame(price, e.field());
            assertEquals(InputException.Reason.NOT_A_NUMBER, e.reason());
            assertEquals("abc", e.text());
            assertEquals("field 'txtPrice': not a number: \"abc\"", e.getMessage(), "the message is unchanged");
            assertInstanceOf(IllegalArgumentException.class, e, "code catching the old type keeps working");

            TextField qty = new TextField("12.5");
            e = assertThrows(InputException.class, () -> Inputs.integer(qty));
            assertSame(qty, e.field());
            assertEquals(InputException.Reason.NOT_A_WHOLE_NUMBER, e.reason());
            assertEquals("text field: not a whole number: \"12.5\"", e.getMessage());

            // Fits a long but not an int: the int check has its own path.
            qty.setText("99999999999");
            e = assertThrows(InputException.class, () -> Inputs.integerOrNull(qty));
            assertSame(qty, e.field());
            assertEquals(InputException.Reason.TOO_LARGE, e.reason());
            assertEquals("99999999999", e.text());
            assertEquals(99_999_999_999L, Inputs.longValue(qty));

            qty.setText("9".repeat(25));
            e = assertThrows(InputException.class, () -> Inputs.longOrNull(qty));
            assertSame(qty, e.field());
            assertEquals(InputException.Reason.TOO_LARGE, e.reason());
        });
    }

    @Test
    void nameHints() {
        assertTrue(NameHints.looksNumeric("txtTotalAmount"));
        assertTrue(NameHints.looksNumeric("txtQty"));
        assertTrue(NameHints.looksNumeric("txtVATRate"));
        assertTrue(NameHints.looksNumeric("unit_price"));
        assertFalse(NameHints.looksNumeric("txtAccountName"));
        assertFalse(NameHints.looksNumeric("txtPriceListName"));
        assertFalse(NameHints.looksNumeric("txtCustomer"));
        assertFalse(NameHints.looksNumeric("txtDiscountReason"));
    }
}
