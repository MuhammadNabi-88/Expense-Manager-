package dev.nabi.expensemanager.dto;

import dev.nabi.expensemanager.model.TransactionType;

public record CategoryInfo(String key, String label, TransactionType type) {
}
