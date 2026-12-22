package com.example.spend_wise.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.spend_wise.R;
import com.example.spend_wise.data.ExpenseRepository;
import com.example.spend_wise.data.ExpenseRepositoryProvider;
import com.example.spend_wise.models.Expense;

import java.util.Calendar;
import java.util.Locale;

public class AddExpenseActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE_ID = "expense_id";

    private EditText etTitle, etAmount, etDate, etDescription;
    private Spinner spCategory;
    private Button btnSave;
    private TextView tvScreenTitle;

    private ExpenseRepository repository;
    private long editingId = -1;
    private final Calendar calendar = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        repository = ExpenseRepositoryProvider.get(this);

        tvScreenTitle = findViewById(R.id.tvScreenTitle);
        etTitle = findViewById(R.id.etTitle);
        etAmount = findViewById(R.id.etAmount);
        etDate = findViewById(R.id.etDate);
        etDescription = findViewById(R.id.etDescription);
        spCategory = findViewById(R.id.spCategory);
        btnSave = findViewById(R.id.btnSave);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.expense_categories, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(adapter);

        etDate.setText(formatDate(calendar));
        etDate.setOnClickListener(v -> showDatePicker());

        editingId = getIntent().getLongExtra(EXTRA_EXPENSE_ID, -1);
        if (editingId != -1) {
            loadForEdit();
        }

        btnSave.setOnClickListener(v -> saveExpense());
    }

    private void loadForEdit() {
        Expense expense = repository.getExpenseById(editingId);
        if (expense == null) {
            editingId = -1;
            return;
        }
        tvScreenTitle.setText(R.string.edit_expense);
        btnSave.setText(R.string.save_changes);
        etTitle.setText(expense.getTitle());
        etAmount.setText(String.format(Locale.US, "%.2f", expense.getAmount()));
        etDate.setText(expense.getDate());
        etDescription.setText(expense.getDescription());

        String[] categories = getResources().getStringArray(R.array.expense_categories);
        for (int i = 0; i < categories.length; i++) {
            if (categories[i].equalsIgnoreCase(expense.getCategory())) {
                spCategory.setSelection(i);
                break;
            }
        }
    }

    private void showDatePicker() {
        new DatePickerDialog(this, (view, year, month, day) -> {
            calendar.set(year, month, day);
            etDate.setText(formatDate(calendar));
            etDate.setError(null);
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private static String formatDate(Calendar c) {
        return String.format(Locale.US, "%04d-%02d-%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    private void saveExpense() {
        String title = etTitle.getText().toString().trim();
        String amountText = etAmount.getText().toString().trim();
        String date = etDate.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        boolean valid = true;
        if (title.isEmpty()) {
            etTitle.setError(getString(R.string.error_title_required));
            valid = false;
        }

        double amount = 0;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            amount = 0;
        }
        if (amount <= 0) {
            etAmount.setError(getString(R.string.error_amount_invalid));
            valid = false;
        }

        if (date.isEmpty()) {
            etDate.setError(getString(R.string.error_date_required));
            valid = false;
        }

        if (spCategory.getSelectedItem() == null) {
            Toast.makeText(this, R.string.error_category_required, Toast.LENGTH_SHORT).show();
            valid = false;
        }

        if (!valid) return;

        String category = spCategory.getSelectedItem().toString();
        Expense expense = new Expense(editingId == -1 ? 0 : editingId, title, amount, category, date, description);

        boolean ok = editingId == -1 ? repository.addExpense(expense) : repository.updateExpense(expense);

        if (ok) {
            Toast.makeText(this, R.string.expense_saved, Toast.LENGTH_SHORT).show();
            finish();
        } else if (!repository.isConnected()) {
            Toast.makeText(this, R.string.database_not_connected, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, R.string.expense_save_failed, Toast.LENGTH_LONG).show();
        }
    }
}
