package com.example.spend_wise.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.spend_wise.models.Expense;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DatabaseExpenseRepository extends SQLiteOpenHelper implements ExpenseRepository {

    private static final String DATABASE_NAME = "spend_wise.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_EXPENSES = "expenses";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_TITLE = "title";
    private static final String COLUMN_AMOUNT = "amount";
    private static final String COLUMN_CATEGORY = "category";
    private static final String COLUMN_DATE = "date";
    private static final String COLUMN_DESCRIPTION = "description";

    private static final String PREFS_NAME = "spend_wise_prefs";
    private static final String KEY_BUDGET = "monthly_budget";

    private final SharedPreferences prefs;

    public DatabaseExpenseRepository(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_EXPENSES + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_TITLE + " TEXT NOT NULL, "
                + COLUMN_AMOUNT + " REAL NOT NULL, "
                + COLUMN_CATEGORY + " TEXT NOT NULL, "
                + COLUMN_DATE + " TEXT NOT NULL, "
                + COLUMN_DESCRIPTION + " TEXT"
                + ")";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EXPENSES);
        onCreate(db);
    }

    @Override
    public boolean isConnected() {
        return true;
    }

    @Override
    public List<Expense> getAllExpenses() {
        List<Expense> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_EXPENSES, null, null, null, null, null, COLUMN_DATE + " DESC, " + COLUMN_ID + " DESC");
        if (cursor != null) {
            while (cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
                String title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE));
                double amount = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_AMOUNT));
                String category = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY));
                String date = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE));
                String description = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION));
                list.add(new Expense(id, title, amount, category, date, description));
            }
            cursor.close();
        }
        return list;
    }

    @Override
    public Expense getExpenseById(long id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_EXPENSES, null, COLUMN_ID + "=?", new String[]{String.valueOf(id)}, null, null, null);
        Expense expense = null;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                String title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE));
                double amount = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_AMOUNT));
                String category = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY));
                String date = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE));
                String description = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION));
                expense = new Expense(id, title, amount, category, date, description);
            }
            cursor.close();
        }
        return expense;
    }

    @Override
    public boolean addExpense(Expense expense) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, expense.getTitle());
        values.put(COLUMN_AMOUNT, expense.getAmount());
        values.put(COLUMN_CATEGORY, expense.getCategory());
        values.put(COLUMN_DATE, expense.getDate());
        values.put(COLUMN_DESCRIPTION, expense.getDescription());

        long result = db.insert(TABLE_EXPENSES, null, values);
        if (result != -1) {
            expense.setId(result);
            return true;
        }
        return false;
    }

    @Override
    public boolean updateExpense(Expense expense) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, expense.getTitle());
        values.put(COLUMN_AMOUNT, expense.getAmount());
        values.put(COLUMN_CATEGORY, expense.getCategory());
        values.put(COLUMN_DATE, expense.getDate());
        values.put(COLUMN_DESCRIPTION, expense.getDescription());

        int rows = db.update(TABLE_EXPENSES, values, COLUMN_ID + "=?", new String[]{String.valueOf(expense.getId())});
        return rows > 0;
    }

    @Override
    public boolean deleteExpense(long id) {
        SQLiteDatabase db = getWritableDatabase();
        int rows = db.delete(TABLE_EXPENSES, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    @Override
    public double getMonthlyExpenseTotal(int year, int month) {
        String monthPrefix = String.format(Locale.US, "%04d-%02d", year, month);
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT SUM(" + COLUMN_AMOUNT + ") FROM " + TABLE_EXPENSES + " WHERE " + COLUMN_DATE + " LIKE ?",
                new String[]{monthPrefix + "%"}
        );
        double total = 0;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                total = cursor.getDouble(0);
            }
            cursor.close();
        }
        return total;
    }

    @Override
    public double getMonthlyBudget() {
        return prefs.getFloat(KEY_BUDGET, 0f);
    }

    @Override
    public boolean setMonthlyBudget(double amount) {
        return prefs.edit().putFloat(KEY_BUDGET, (float) amount).commit();
    }
}
