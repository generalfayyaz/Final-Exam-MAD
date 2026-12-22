package com.example.spend_wise.activities;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.spend_wise.R;
import com.example.spend_wise.data.ExpenseRepository;
import com.example.spend_wise.data.ExpenseRepositoryProvider;

import java.util.Calendar;
import java.util.Locale;

public class BudgetActivity extends AppCompatActivity {

    private EditText etBudget;
    private TextView tvSpent, tvRemaining, tvPercent, tvHint;
    private ProgressBar progressBudget;
    private ExpenseRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget);

        repository = ExpenseRepositoryProvider.get(this);

        etBudget = findViewById(R.id.etBudget);
        tvSpent = findViewById(R.id.tvSpent);
        tvRemaining = findViewById(R.id.tvRemaining);
        tvPercent = findViewById(R.id.tvPercent);
        tvHint = findViewById(R.id.tvBudgetHint);
        progressBudget = findViewById(R.id.progressBudget);
        Button btnSave = findViewById(R.id.btnSaveBudget);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveBudget());

        double current = repository.getMonthlyBudget();
        if (current > 0) {
            etBudget.setText(String.format(Locale.US, "%.2f", current));
        }
        refreshSummary();
    }

    private void saveBudget() {
        double amount;
        try {
            amount = Double.parseDouble(etBudget.getText().toString().trim());
        } catch (NumberFormatException e) {
            amount = -1;
        }
        if (amount < 0) {
            etBudget.setError(getString(R.string.error_budget_invalid));
            return;
        }
        if (repository.setMonthlyBudget(amount)) {
            Toast.makeText(this, R.string.budget_saved, Toast.LENGTH_SHORT).show();
            refreshSummary();
        } else if (!repository.isConnected()) {
            Toast.makeText(this, R.string.database_not_connected, Toast.LENGTH_LONG).show();
            refreshSummary(amount);
        } else {
            Toast.makeText(this, R.string.budget_save_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void refreshSummary() {
        refreshSummary(repository.getMonthlyBudget());
    }

    private void refreshSummary(double budget) {
        Calendar now = Calendar.getInstance();
        double spent = repository.getMonthlyExpenseTotal(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1);

        double remaining = budget - spent;
        int progress = 0;
        if (budget > 0) {
            progress = (int) Math.round(spent / budget * 100.0);
            progress = Math.max(0, Math.min(100, progress));
        }

        progressBudget.setProgress(progress);
        tvPercent.setText(getString(R.string.percent_used, progress));
        tvSpent.setText(getString(R.string.spent_format, money(spent)));

        if (budget <= 0) {
            tvHint.setText(R.string.set_budget_hint);
            tvRemaining.setText(getString(R.string.remaining_format, money(0)));
            tvRemaining.setTextColor(getColor(R.color.sw_text_primary));
        } else if (remaining < 0) {
            tvHint.setText(R.string.over_budget);
            tvRemaining.setText(getString(R.string.over_by_format, money(-remaining)));
            tvRemaining.setTextColor(Color.parseColor("#D64545"));
        } else {
            tvHint.setText("");
            tvRemaining.setText(getString(R.string.remaining_format, money(remaining)));
            tvRemaining.setTextColor(getColor(R.color.sw_primary));
        }
    }

    private String money(double value) {
        return getString(R.string.currency_format, String.format(Locale.US, "%,.2f", value));
    }
}
