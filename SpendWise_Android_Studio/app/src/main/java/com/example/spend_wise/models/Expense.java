package com.example.spend_wise.models;

/**
 * TEMPORARY model so the UI compiles on its own.
 * Person 3 owns Expense.java: when theirs is merged, delete this file and make sure
 * their class has these getters/setters (or adjust the UI calls).
 * Date format used by the UI: "yyyy-MM-dd".
 */
public class Expense {
    private long id;
    private String title;
    private double amount;
    private String category;
    private String date;
    private String description;

    public Expense() { }

    public Expense(long id, String title, double amount, String category, String date, String description) {
        this.id = id;
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.description = description;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
