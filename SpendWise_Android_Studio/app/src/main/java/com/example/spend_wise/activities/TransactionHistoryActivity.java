package com.example.spend_wise.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.spend_wise.R;
import com.example.spend_wise.adapters.ExpenseAdapter;
import com.example.spend_wise.data.ExpenseRepository;
import com.example.spend_wise.data.ExpenseRepositoryProvider;
import com.example.spend_wise.models.Expense;

import java.util.List;

public class TransactionHistoryActivity extends AppCompatActivity implements ExpenseAdapter.Listener {

    private RecyclerView recyclerView;
    private View tvEmpty;
    private ExpenseAdapter adapter;
    private ExpenseRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_history);

        repository = ExpenseRepositoryProvider.get(this);

        recyclerView = findViewById(R.id.recyclerExpenses);
        tvEmpty = findViewById(R.id.tvEmptyState);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        adapter = new ExpenseAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenses();
    }

    private void loadExpenses() {
        List<Expense> expenses = repository.getAllExpenses();
        adapter.setItems(expenses);
        boolean empty = expenses == null || expenses.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onEdit(Expense expense) {
        Intent intent = new Intent(this, AddExpenseActivity.class);
        intent.putExtra(AddExpenseActivity.EXTRA_EXPENSE_ID, expense.getId());
        startActivity(intent);
    }

    @Override
    public void onDelete(Expense expense) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_expense_title)
                .setMessage(getString(R.string.delete_expense_message, expense.getTitle()))
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    if (repository.deleteExpense(expense.getId())) {
                        loadExpenses();
                    } else {
                        Toast.makeText(this, R.string.expense_delete_failed, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
