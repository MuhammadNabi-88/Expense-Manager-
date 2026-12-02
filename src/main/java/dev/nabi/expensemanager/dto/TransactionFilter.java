package dev.nabi.expensemanager.dto;

import dev.nabi.expensemanager.model.Category;
import dev.nabi.expensemanager.model.TransactionType;

import java.time.LocalDate;

public record TransactionFilter(
        TransactionType type,
        Category category,
        String query,
        LocalDate from,
        LocalDate to
) {
}
