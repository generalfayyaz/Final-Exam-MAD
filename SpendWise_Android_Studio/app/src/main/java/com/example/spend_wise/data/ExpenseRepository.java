package com.example.spend_wise.data;

import com.example.spend_wise.models.Expense;

import java.util.List;

/**
 * The ONLY thing the Person 2 screens know about storage.
 * Person 3's DatabaseHelper should implement this (or be wrapped by a small class that does),
 * then ExpenseRepositoryProvider.get() should return it. Month is 1-12.
 */
public interface ExpenseRepository {
    /** false while no real database is wired in. */
    boolean isConnected();

    List<Expense> getAllExpenses();

    Expense getExpenseById(long id);

    boolean addExpense(Expense expense);

    boolean updateExpense(Expense expense);

    boolean deleteExpense(long id);

    /** Sum of expense amounts whose date falls in the given month (dates stored as yyyy-MM-dd). */
    double getMonthlyExpenseTotal(int year, int month);

    /** 0 when no budget has been set. */
    double getMonthlyBudget();

    boolean setMonthlyBudget(double amount);
}
