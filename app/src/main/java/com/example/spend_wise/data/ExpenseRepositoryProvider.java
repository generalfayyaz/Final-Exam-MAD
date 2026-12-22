package com.example.spend_wise.data;

import android.content.Context;

/**
 * Integration point. Right now it returns a "not connected" placeholder that holds NO data
 * (no fake expenses). When Person 3's database is ready, change get() to return it, e.g.:
 *
 *   return new DatabaseExpenseRepository(new DatabaseHelper(context.getApplicationContext()));
 */
public final class ExpenseRepositoryProvider {

    private static ExpenseRepository instance;

    private ExpenseRepositoryProvider() { }

    public static synchronized ExpenseRepository get(Context context) {
        if (instance == null) {
            instance = new DatabaseExpenseRepository(context.getApplicationContext());
        }
        return instance;
    }
}
