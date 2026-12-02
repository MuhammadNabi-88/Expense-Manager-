package dev.nabi.expensemanager.service;

import dev.nabi.expensemanager.dto.StatsResponse;
import dev.nabi.expensemanager.dto.StatsResponse.CategoryTotal;
import dev.nabi.expensemanager.dto.StatsResponse.MonthlyTotal;
import dev.nabi.expensemanager.model.Category;
import dev.nabi.expensemanager.model.Transaction;
import dev.nabi.expensemanager.model.TransactionType;
import dev.nabi.expensemanager.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@Transactional(readOnly = true)
public class StatsService {

    private static final int TREND_MONTHS = 6;

    private final TransactionRepository repository;

    public StatsService(TransactionRepository repository) {
        this.repository = repository;
    }

    public StatsResponse forMonth(YearMonth month) {
        List<Transaction> window = repository.findByDateBetween(
                month.minusMonths(TREND_MONTHS - 1L).atDay(1), month.atEndOfMonth());
        Map<YearMonth, List<Transaction>> byMonth = window.stream()
                .collect(Collectors.groupingBy(t -> YearMonth.from(t.getDate())));

        List<Transaction> current = byMonth.getOrDefault(month, List.of());
        BigDecimal income = total(current, TransactionType.INCOME);
        BigDecimal expense = total(current, TransactionType.EXPENSE);
        BigDecimal balance = income.subtract(expense);

        BigDecimal savingsRate = income.signum() > 0
                ? balance.multiply(BigDecimal.valueOf(100)).divide(income, 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(1);

        List<CategoryTotal> byCategory = current.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(Transaction::getCategory,
                        Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)))
                .entrySet().stream()
                .sorted(Map.Entry.<Category, BigDecimal>comparingByValue().reversed())
                .map(e -> new CategoryTotal(e.getKey().name(), e.getKey().getLabel(), e.getValue()))
                .toList();

        List<MonthlyTotal> trend = IntStream.range(0, TREND_MONTHS)
                .mapToObj(i -> month.minusMonths(TREND_MONTHS - 1L - i))
                .map(m -> {
                    List<Transaction> items = byMonth.getOrDefault(m, List.of());
                    return new MonthlyTotal(m.toString(),
                            total(items, TransactionType.INCOME), total(items, TransactionType.EXPENSE));
                })
                .toList();

        return new StatsResponse(month.toString(), income, expense, balance, savingsRate, byCategory, trend);
    }

    private static BigDecimal total(List<Transaction> items, TransactionType type) {
        return items.stream()
                .filter(t -> t.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
