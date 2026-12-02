package dev.nabi.expensemanager.config;

import dev.nabi.expensemanager.model.Category;
import dev.nabi.expensemanager.model.Transaction;
import dev.nabi.expensemanager.model.TransactionType;
import dev.nabi.expensemanager.repository.TransactionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Fills an empty database with six months of realistic sample data so the dashboard is never blank. */
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private final TransactionRepository repository;

    public DemoDataSeeder(TransactionRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        Random random = new Random(7);
        YearMonth now = YearMonth.now();
        List<Transaction> batch = new ArrayList<>();

        for (int i = 5; i >= 0; i--) {
            YearMonth m = now.minusMonths(i);

            add(batch, m, 1, "Salary", 3850, TransactionType.INCOME, Category.SALARY, "Monthly net salary");
            if (i % 2 == 0) {
                add(batch, m, 16, "Freelance website project", 450 + random.nextInt(500),
                        TransactionType.INCOME, Category.FREELANCE, null);
            }
            if (i == 3) {
                add(batch, m, 20, "ETF dividend payout", 96.40, TransactionType.INCOME, Category.INVESTMENT, null);
            }

            add(batch, m, 2, "Rent", 1050, TransactionType.EXPENSE, Category.HOUSING, null);
            add(batch, m, 5, "Electricity and internet", 89.90, TransactionType.EXPENSE, Category.HOUSING, null);
            add(batch, m, 3, "Monthly transit pass", 58, TransactionType.EXPENSE, Category.TRANSPORT, null);
            add(batch, m, 8, "Streaming subscriptions", 22.98, TransactionType.EXPENSE, Category.LEISURE, null);

            String[] shops = {"Rewe", "Lidl", "Edeka", "Aldi"};
            for (int week = 0; week < 4; week++) {
                add(batch, m, 4 + week * 7, shops[week], 32 + random.nextInt(48) + random.nextInt(100) / 100.0,
                        TransactionType.EXPENSE, Category.FOOD, "Groceries");
            }
            add(batch, m, 12, "Dinner with friends", 28 + random.nextInt(30),
                    TransactionType.EXPENSE, Category.FOOD, null);
            add(batch, m, 14, "Pharmacy", 9 + random.nextInt(25), TransactionType.EXPENSE, Category.HEALTH, null);
            add(batch, m, 19, "Clothing", 40 + random.nextInt(90), TransactionType.EXPENSE, Category.SHOPPING, null);
            add(batch, m, 22, "Cinema and drinks", 24 + random.nextInt(25),
                    TransactionType.EXPENSE, Category.LEISURE, null);
            if (i % 3 == 1) {
                add(batch, m, 10, "Online course", 49, TransactionType.EXPENSE, Category.EDUCATION, "Spring Boot course");
            }
        }
        repository.saveAll(batch);
    }

    private static void add(List<Transaction> batch, YearMonth month, int day, String title, double amount,
                            TransactionType type, Category category, String note) {
        LocalDate date = month.atDay(Math.min(day, month.lengthOfMonth()));
        if (date.isAfter(LocalDate.now())) {
            return;
        }
        Transaction t = new Transaction();
        t.setTitle(title);
        t.setAmount(BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP));
        t.setType(type);
        t.setCategory(category);
        t.setDate(date);
        t.setNote(note);
        batch.add(t);
    }
}
