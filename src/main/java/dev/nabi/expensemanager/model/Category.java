package dev.nabi.expensemanager.model;

/**
 * Every category belongs to exactly one transaction type, which the service
 * layer uses to reject inconsistent input (e.g. "Salary" as an expense).
 */
public enum Category {
    SALARY("Salary", TransactionType.INCOME),
    FREELANCE("Freelance", TransactionType.INCOME),
    INVESTMENT("Investments", TransactionType.INCOME),
    OTHER_INCOME("Other income", TransactionType.INCOME),

    HOUSING("Housing", TransactionType.EXPENSE),
    FOOD("Food & groceries", TransactionType.EXPENSE),
    TRANSPORT("Transport", TransactionType.EXPENSE),
    SHOPPING("Shopping", TransactionType.EXPENSE),
    HEALTH("Health", TransactionType.EXPENSE),
    LEISURE("Leisure", TransactionType.EXPENSE),
    EDUCATION("Education", TransactionType.EXPENSE),
    OTHER_EXPENSE("Other expenses", TransactionType.EXPENSE);

    private final String label;
    private final TransactionType type;

    Category(String label, TransactionType type) {
        this.label = label;
        this.type = type;
    }

    public String getLabel() {
        return label;
    }

    public TransactionType getType() {
        return type;
    }
}
