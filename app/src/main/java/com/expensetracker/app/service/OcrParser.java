package com.expensetracker.app.service;

import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OcrParser {
    private static final Pattern AMOUNT_PATTERN = Pattern.compile("(?:Rs\\.?|INR|₹)?\\s?(\\d+[\\.,]?\\d{0,2})");

    public ParsedExpense parseText(String rawText) {
        ParsedExpense parsedExpense = new ParsedExpense();
        parsedExpense.dateIso = LocalDate.now().toString();
        parsedExpense.notes = rawText;
        parsedExpense.category = inferCategory(rawText);

        Matcher matcher = AMOUNT_PATTERN.matcher(rawText);
        if (matcher.find()) {
            parsedExpense.amount = Double.parseDouble(matcher.group(1).replace(",", ""));
        } else {
            parsedExpense.amount = 0;
        }
        return parsedExpense;
    }

    private String inferCategory(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("swiggy") || lower.contains("zomato") || lower.contains("restaurant")) {
            return "Food";
        }
        if (lower.contains("uber") || lower.contains("ola") || lower.contains("metro")) {
            return "Transport";
        }
        if (lower.contains("electricity") || lower.contains("internet") || lower.contains("bill")) {
            return "Bills";
        }
        if (lower.contains("amazon") || lower.contains("flipkart") || lower.contains("shopping")) {
            return "Shopping";
        }
        return "Others";
    }

    public static class ParsedExpense {
        public double amount;
        public String category;
        public String dateIso;
        public String notes;
    }
}
