package com.example.spend_wise.utils;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import com.example.spend_wise.R;
import com.example.spend_wise.activities.AddExpenseActivity;
import com.example.spend_wise.activities.BudgetActivity;
import com.example.spend_wise.activities.TransactionHistoryActivity;
import com.example.spend_wise.data.ExpenseRepository;
import com.example.spend_wise.data.ExpenseRepositoryProvider;

import java.util.Calendar;
import java.util.Locale;

/**
 * Wires up include_dashboard_cards.xml without touching Person 1's login/session code.
 * In DashboardActivity (onCreate and onResume):
 *     DashboardUi.bind(this, () -> { ...your existing logout code... });
 */
public final class DashboardUi {

    private DashboardUi() { }

    public static void bind(Activity activity, Runnable onLogout) {
        ExpenseRepository repo = ExpenseRepositoryProvider.get(activity);
        Calendar now = Calendar.getInstance();

        double spent = repo.getMonthlyExpenseTotal(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1);
        double budget = repo.getMonthlyBudget();
        double remaining = Math.max(0, budget - spent);

        setText(activity, R.id.tvMonthlyExpense, money(activity, spent));
        setText(activity, R.id.tvMonthlyBudget, money(activity, budget));
        setText(activity, R.id.tvRemainingBudget, money(activity, remaining));

        open(activity, R.id.cardAddExpense, AddExpenseActivity.class);
        open(activity, R.id.cardHistory, TransactionHistoryActivity.class);
        open(activity, R.id.cardBudget, BudgetActivity.class);

        View logout = activity.findViewById(R.id.btnLogout);
        if (logout != null) logout.setOnClickListener(v -> onLogout.run());
    }

    private static void open(Activity activity, int viewId, Class<?> target) {
        View v = activity.findViewById(viewId);
        if (v != null) v.setOnClickListener(x -> activity.startActivity(new Intent(activity, target)));
    }

    private static void setText(Activity activity, int id, String text) {
        TextView tv = activity.findViewById(id);
        if (tv != null) tv.setText(text);
    }

    private static String money(Activity activity, double value) {
        return activity.getString(R.string.currency_format, String.format(Locale.US, "%,.2f", value));
    }
}
