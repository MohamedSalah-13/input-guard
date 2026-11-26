package com.hamzatech.inputguard;

import java.util.Locale;
import java.util.Set;

/** Guesses from a field id such as {@code txtTotalAmount} whether the field holds a number. */
public final class NameHints {

    private static final Set<String> NUMERIC = Set.of(
            "qty", "quantity", "price", "amount", "total", "subtotal", "count", "discount", "tax", "vat",
            "rate", "percent", "percentage", "balance", "cost", "paid", "salary", "weight", "height",
            "width", "length", "debit", "credit", "net", "gross", "stock", "fee", "fees", "sum",
            "days", "months", "hours", "years", "age", "limit", "min", "max", "copies", "margin",
            "profit", "deposit", "installments");

    /** Words that make the field text even when a numeric word is present, as in txtPriceListName. */
    private static final Set<String> TEXTUAL = Set.of(
            "name", "desc", "description", "note", "notes", "code", "search", "filter", "title", "label",
            "type", "method", "text", "address", "reason", "status", "comment", "comments", "category",
            "group", "words");

    private NameHints() {
    }

    public static boolean looksNumeric(String id) {
        if (id == null) {
            return false;
        }
        boolean numeric = false;
        for (String token : id.split("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])|[^A-Za-z]+")) {
            String word = token.toLowerCase(Locale.ROOT);
            if (TEXTUAL.contains(word)) {
                return false;
            }
            if (NUMERIC.contains(word)) {
                numeric = true;
            }
        }
        return numeric;
    }
}
