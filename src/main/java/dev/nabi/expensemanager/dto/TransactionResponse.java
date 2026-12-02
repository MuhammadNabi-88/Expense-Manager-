package dev.nabi.expensemanager.dto;

import dev.nabi.expensemanager.model.Category;
import dev.nabi.expensemanager.model.Transaction;
import dev.nabi.expensemanager.model.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionResponse(
        Long id,
        String title,
        BigDecimal amount,
        TransactionType type,
        Category category,
        String categoryLabel,
        LocalDate date,
        String note
) {
    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(t.getId(), t.getTitle(), t.getAmount(), t.getType(),
                t.getCategory(), t.getCategory().getLabel(), t.getDate(), t.getNote());
    }
}
