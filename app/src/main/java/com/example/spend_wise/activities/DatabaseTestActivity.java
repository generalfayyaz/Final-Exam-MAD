
package com.example.spend_wise.activities;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

import com.example.spend_wise.database.DatabaseHelper;
import com.example.spend_wise.models.Expense;
import com.example.spend_wise.models.Budget;

public class DatabaseTestActivity extends Activity {

    private DatabaseHelper databaseHelper;
    private TextView textView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        textView = new TextView(this);
        textView.setPadding(40, 40, 40, 40);
        textView.setTextSize(18);

        setContentView(textView);

        databaseHelper = new DatabaseHelper(this);

        runDatabaseTest();
    }

    private void runDatabaseTest() {

        StringBuilder result = new StringBuilder();

        String testEmail = "test@spendwise.com";
        String testPassword = "password123";

        // Register test user if not already registered
        boolean registered = databaseHelper.registerUser(
                "Test User",
                testEmail,
                testPassword
        );

        result.append("Register: ")
                .append(registered ? "Success" : "Already exists or failed")
                .append("\n\n");

        // Check login
        boolean login = databaseHelper.checkUser(
                testEmail,
                testPassword
        );

        result.append("Login: ")
                .append(login ? "Success" : "Failed")
                .append("\n\n");

        // Get user ID
        int userId = databaseHelper.getUserIdByEmail(testEmail);

        result.append("User ID: ")
                .append(userId)
                .append("\n\n");

        if (userId == -1) {
            result.append("Cannot test Expense and Budget because user was not found.");
            textView.setText(result.toString());
            return;
        }

        // Test Expense
        Expense expense = new Expense(
                0,
                userId,
                "Database Test Expense",
                25000,
                "Food",
                "2026-11-26",
                "Test expense"
        );

        boolean expenseAdded = databaseHelper.addExpense(expense);

        result.append("Add Expense: ")
                .append(expenseAdded ? "Success" : "Failed")
                .append("\n\n");

        // Test Budget
        Budget budget = new Budget(
                0,
                userId,
                "Food",
                1000000,
                "2026-11"
        );

        boolean budgetAdded = databaseHelper.addBudget(budget);

        result.append("Add Budget: ")
                .append(budgetAdded ? "Success" : "Failed")
                .append("\n\n");

        result.append("Database test completed.");

        textView.setText(result.toString());
    }
}
