package dev.nabi.expensemanager.dto;

import dev.nabi.expensemanager.model.Category;
import dev.nabi.expensemanager.model.TransactionType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionRequest(
        @NotBlank(message = "Enter a title")
        @Size(max = 120, message = "Keep the title under 120 characters")
        String title,

        @NotNull(message = "Enter an amount")
        @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
        @Digits(integer = 10, fraction = 2, message = "Use at most 2 decimal places")
        BigDecimal amount,

        @NotNull(message = "Choose income or expense")
        TransactionType type,

        @NotNull(message = "Choose a category")
        Category category,

        @NotNull(message = "Pick a date")
        LocalDate date,

        @Size(max = 255, message = "Keep the note under 255 characters")
        String note
) {
}
