package com.hamzatech.inputguard;

import java.math.BigDecimal;

import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.Callback;
import javafx.util.StringConverter;

/**
 * Editable table cells whose editor only accepts numbers.
 *
 * <pre>{@code
 * colQty.setCellFactory(GuardedCells.integer());
 * colPrice.setCellFactory(GuardedCells.decimal(2));
 * }</pre>
 *
 * <p>A column that keeps its own cell factory can be guarded instead by giving the column a marker
 * style class ({@code integer}, {@code decimal-2}, ...), provided {@link InputGuard#install()} is in use.
 */
public final class GuardedCells {

    /** Any nine digits fit in an {@code Integer}; a tenth could overflow it. */
    private static final int INTEGER_DIGITS = 9;

    private GuardedCells() {
    }

    /** Whole numbers of up to nine digits, so that the value always fits an {@code Integer} column. */
    public static <S> Callback<TableColumn<S, Integer>, TableCell<S, Integer>> integer() {
        return custom(FieldSpec.integer(false, INTEGER_DIGITS), new StringConverter<>() {
            @Override
            public String toString(Integer value) {
                return value == null ? "" : value.toString();
            }

            @Override
            public Integer fromString(String text) {
                Long value = Inputs.parseLongOrNull(text);
                return value == null ? null : Math.toIntExact(value);
            }
        });
    }

    /** Decimal numbers with at most {@code scale} fraction digits, for a {@code BigDecimal} column. */
    public static <S> Callback<TableColumn<S, BigDecimal>, TableCell<S, BigDecimal>> decimal(int scale) {
        return custom(FieldSpec.decimal(scale, false, NumberRule.DEFAULT_MAX_DIGITS), new StringConverter<>() {
            @Override
            public String toString(BigDecimal value) {
                return value == null ? "" : value.toPlainString();
            }

            @Override
            public BigDecimal fromString(String text) {
                return Inputs.parseDecimalOrNull(text);
            }
        });
    }

    /** Decimal numbers with at most {@code scale} fraction digits, for a {@code Double} column. */
    public static <S> Callback<TableColumn<S, Double>, TableCell<S, Double>> decimalAsDouble(int scale) {
        return custom(FieldSpec.decimal(scale, false, NumberRule.DEFAULT_MAX_DIGITS), new StringConverter<>() {
            @Override
            public String toString(Double value) {
                return value == null ? "" : BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
            }

            @Override
            public Double fromString(String text) {
                BigDecimal value = Inputs.parseDecimalOrNull(text);
                return value == null ? null : value.doubleValue();
            }
        });
    }

    /**
     * Any column type, with the application's own converter.
     *
     * @param marker a style class from {@link Markers}, for example {@code "decimal-3"} or {@code "integer"};
     *               several are separated by commas, as in {@code "integer, max-digits-6"}
     */
    public static <S, T> Callback<TableColumn<S, T>, TableCell<S, T>> of(String marker, StringConverter<T> converter) {
        FieldSpec spec = FieldSpec.fromStyleClasses(java.util.List.of(marker));
        if (spec == null || spec.kind() == FieldSpec.Kind.FREE) {
            throw new IllegalArgumentException("not a numeric marker: " + marker);
        }
        return custom(spec, converter);
    }

    private static <S, T> Callback<TableColumn<S, T>, TableCell<S, T>> custom(FieldSpec spec, StringConverter<T> converter) {
        return column -> new TextFieldTableCell<>(converter) {
            @Override
            public void startEdit() {
                super.startEdit();
                if (isEditing() && getGraphic() instanceof TextField editor) {
                    InputGuard.apply(editor, spec);
                }
            }
        };
    }
}
