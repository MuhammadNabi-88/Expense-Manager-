package dev.nabi.expensemanager.dto;

import java.math.BigDecimal;
import java.util.List;

public record StatsResponse(
        String month,
        BigDecimal income,
        BigDecimal expense,
        BigDecimal balance,
        BigDecimal savingsRate,
        List<CategoryTotal> expensesByCategory,
        List<MonthlyTotal> trend
) {
    public record CategoryTotal(String category, String label, BigDecimal total) {
    }

    public record MonthlyTotal(String month, BigDecimal income, BigDecimal expense) {
    }
}
