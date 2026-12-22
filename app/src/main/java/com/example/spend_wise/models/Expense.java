
package com.example.spend_wise.models;

public class Expense {

    private int expenseId;
    private int userId;
    private String title;
    private double amount;
    private String category;
    private String date;
    private String description;

    public Expense() {
    }

    // Compatibility constructor used by the added expense-management screens.
    public Expense(long id, String title, double amount, String category, String date, String description) {
        this.expenseId = (int) id;
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.description = description;
    }

    public int getId() { return expenseId; }
    public void setId(long id) { this.expenseId = (int) id; }

    public Expense(
            int expenseId,
            int userId,
            String title,
            double amount,
            String category,
            String date,
            String description
    ) {
        this.expenseId = expenseId;
        this.userId = userId;
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.description = description;
    }

    public int getExpenseId() {
        return expenseId;
    }

    public void setExpenseId(int expenseId) {
        this.expenseId = expenseId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
