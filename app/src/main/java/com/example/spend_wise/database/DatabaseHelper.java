
package com.example.spend_wise.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;
import android.util.Log;

import com.example.spend_wise.models.Budget;
import com.example.spend_wise.models.Expense;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "DatabaseHelper";
    private static final String DATABASE_NAME = "SpendWise.db";
    private static final int DATABASE_VERSION = 2;

    // PBKDF2 settings. The iteration count is stored inside each hash,
    // so it can be raised later without breaking existing accounts.
    private static final int PBKDF2_ITERATIONS = 120000;
    private static final int LEGACY_ITERATIONS = 10000;
    private static final int HASH_BITS = 256;
    private static final String HASH_PREFIX = "pbkdf2";

    // Users table
    private static final String TABLE_USERS = "Users";
    private static final String COL_USER_ID = "user_id";
    private static final String COL_NAME = "name";
    private static final String COL_EMAIL = "email";
    private static final String COL_PASSWORD_HASH = "password_hash";

    // Expenses table
    private static final String TABLE_EXPENSES = "Expenses";
    private static final String COL_EXPENSE_ID = "expense_id";
    private static final String COL_TITLE = "title";
    private static final String COL_AMOUNT = "amount";
    private static final String COL_CATEGORY = "category";
    private static final String COL_DATE = "date";
    private static final String COL_DESCRIPTION = "description";

    // Budgets table
    private static final String TABLE_BUDGETS = "Budgets";
    private static final String COL_BUDGET_ID = "budget_id";
    private static final String COL_MONTH = "month";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        String createUsersTable =
                "CREATE TABLE " + TABLE_USERS + " (" +
                        COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_NAME + " TEXT NOT NULL, " +
                        COL_EMAIL + " TEXT NOT NULL UNIQUE, " +
                        COL_PASSWORD_HASH + " TEXT NOT NULL)";

        db.execSQL(createUsersTable);

        String createExpensesTable =
                "CREATE TABLE " + TABLE_EXPENSES + " (" +
                        COL_EXPENSE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_USER_ID + " INTEGER NOT NULL, " +
                        COL_TITLE + " TEXT NOT NULL, " +
                        COL_AMOUNT + " REAL NOT NULL, " +
                        COL_CATEGORY + " TEXT NOT NULL, " +
                        COL_DATE + " TEXT NOT NULL, " +
                        COL_DESCRIPTION + " TEXT, " +
                        "FOREIGN KEY (" + COL_USER_ID + ") REFERENCES " +
                        TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE)";

        db.execSQL(createExpensesTable);

        String createBudgetsTable =
                "CREATE TABLE " + TABLE_BUDGETS + " (" +
                        COL_BUDGET_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_USER_ID + " INTEGER NOT NULL, " +
                        COL_CATEGORY + " TEXT NOT NULL, " +
                        COL_AMOUNT + " REAL NOT NULL, " +
                        COL_MONTH + " TEXT NOT NULL, " +
                        "UNIQUE (" + COL_USER_ID + ", " +
                        COL_CATEGORY + ", " + COL_MONTH + "), " +
                        "FOREIGN KEY (" + COL_USER_ID + ") REFERENCES " +
                        TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE)";

        db.execSQL(createBudgetsTable);

        // Indexes improve filtering and monthly calculations.
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_expenses_user_date " +
                "ON Expenses(user_id, date)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_expenses_user_category " +
                "ON Expenses(user_id, category)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_budgets_user_month " +
                "ON Budgets(user_id, month)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Never drop tables: user data must survive upgrades.
        // Each step only adds things, guarded by oldVersion.
        if (oldVersion < 2) {
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_expenses_user_date " +
                    "ON Expenses(user_id, date)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_expenses_user_category " +
                    "ON Expenses(user_id, category)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_budgets_user_month " +
                    "ON Budgets(user_id, month)");
        }
        // Future versions: add "if (oldVersion < 3) { ALTER TABLE ... }" here.
    }

    // =========================
    // USER / AUTHENTICATION
    // =========================

    public boolean registerUser(
            String name,
            String email,
            String password
    ) {
        if (name == null || email == null || password == null) {
            return false;
        }

        name = name.trim();
        email = email.trim().toLowerCase(Locale.ROOT);

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            return false;
        }

        String passwordHash = hashPassword(password);

        if (passwordHash == null) {
            return false;
        }

        try {
            SQLiteDatabase db = getWritableDatabase();

            ContentValues values = new ContentValues();
            values.put(COL_NAME, name);
            values.put(COL_EMAIL, email);
            values.put(COL_PASSWORD_HASH, passwordHash);

            // UNIQUE(email) makes a duplicate insert return -1.
            return db.insert(TABLE_USERS, null, values) != -1;
        } catch (SQLException e) {
            Log.e(TAG, "registerUser failed", e);
            return false;
        }
    }

    public boolean checkUser(
            String email,
            String password
    ) {
        if (email == null || password == null) {
            return false;
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_PASSWORD_HASH},
                COL_EMAIL + " = ?",
                new String[]{email},
                null,
                null,
                null
        );

        try {
            if (cursor.moveToFirst()) {
                String storedHash =
                        cursor.getString(cursor.getColumnIndexOrThrow(
                                COL_PASSWORD_HASH
                        ));

                return verifyPassword(password, storedHash);
            }

            return false;

        } finally {
            cursor.close();
        }
    }

    public String getUserNameByEmail(String email) {
        if (email == null) {
            return null;
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_NAME},
                COL_EMAIL + " = ?",
                new String[]{email},
                null,
                null,
                null
        );

        try {
            if (cursor.moveToFirst()) {
                return cursor.getString(
                        cursor.getColumnIndexOrThrow(COL_NAME)
                );
            }

            return null;

        } finally {
            cursor.close();
        }
    }

    public int getUserIdByEmail(String email) {
        if (email == null) {
            return -1;
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                COL_EMAIL + " = ?",
                new String[]{email},
                null,
                null,
                null
        );

        try {
            if (cursor.moveToFirst()) {
                return cursor.getInt(
                        cursor.getColumnIndexOrThrow(COL_USER_ID)
                );
            }

            return -1;

        } finally {
            cursor.close();
        }
    }

    // =========================
    // EXPENSE CRUD
    // =========================

    private boolean isValidExpense(Expense e) {
        return e != null
                && e.getUserId() > 0
                && e.getTitle() != null && !e.getTitle().trim().isEmpty()
                && e.getCategory() != null && !e.getCategory().trim().isEmpty()
                && e.getAmount() > 0
                && isValidDate(e.getDate());
    }

    // Expects yyyy-MM-dd.
    private boolean isValidDate(String d) {
        return d != null && d.matches("\\d{4}-\\d{2}-\\d{2}");
    }

    // Expects yyyy-MM.
    private boolean isValidMonth(String m) {
        return m != null && m.trim().matches("\\d{4}-\\d{2}");
    }

    // First day of the month after "yyyy-MM" (exclusive upper bound).
    private String nextMonthStart(String month) {
        int y = Integer.parseInt(month.substring(0, 4));
        int m = Integer.parseInt(month.substring(5, 7));
        if (m == 12) {
            y++;
            m = 1;
        } else {
            m++;
        }
        return String.format(Locale.ROOT, "%04d-%02d-01", y, m);
    }

    public boolean addExpense(Expense expense) {
        if (!isValidExpense(expense)) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_USER_ID, expense.getUserId());
        values.put(COL_TITLE, expense.getTitle());
        values.put(COL_AMOUNT, expense.getAmount());
        values.put(COL_CATEGORY, expense.getCategory());
        values.put(COL_DATE, expense.getDate());
        values.put(COL_DESCRIPTION, expense.getDescription());

        try {
            return db.insert(TABLE_EXPENSES, null, values) != -1;
        } catch (SQLException e) {
            Log.e(TAG, "addExpense failed", e);
            return false;
        }
    }

    public Cursor getExpensesByUser(int userId) {
        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                TABLE_EXPENSES,
                null,
                COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                COL_DATE + " DESC"
        );
    }

    public boolean updateExpense(Expense expense) {
        if (!isValidExpense(expense)) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_TITLE, expense.getTitle());
        values.put(COL_AMOUNT, expense.getAmount());
        values.put(COL_CATEGORY, expense.getCategory());
        values.put(COL_DATE, expense.getDate());
        values.put(COL_DESCRIPTION, expense.getDescription());

        try {
            int result = db.update(
                    TABLE_EXPENSES,
                    values,
                    COL_EXPENSE_ID + " = ? AND " + COL_USER_ID + " = ?",
                    new String[]{
                            String.valueOf(expense.getExpenseId()),
                            String.valueOf(expense.getUserId())
                    }
            );
            return result > 0;
        } catch (SQLException e) {
            Log.e(TAG, "updateExpense failed", e);
            return false;
        }
    }

    public boolean deleteExpense(int expenseId, int userId) {
        SQLiteDatabase db = getWritableDatabase();

        int result = db.delete(
                TABLE_EXPENSES,
                COL_EXPENSE_ID + " = ? AND " + COL_USER_ID + " = ?",
                new String[]{
                        String.valueOf(expenseId),
                        String.valueOf(userId)
                }
        );

        return result > 0;
    }

    // =========================
    // BUDGET CRUD
    // =========================

    private boolean isValidBudget(Budget b) {
        return b != null
                && b.getUserId() > 0
                && b.getCategory() != null && !b.getCategory().trim().isEmpty()
                && b.getAmount() >= 0
                && isValidMonth(b.getMonth());
    }

    public boolean addBudget(Budget budget) {
        if (!isValidBudget(budget)) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_USER_ID, budget.getUserId());
        values.put(COL_CATEGORY, budget.getCategory());
        values.put(COL_AMOUNT, budget.getAmount());
        values.put(COL_MONTH, budget.getMonth());

        try {
            // Returns false if this user already has a budget for the
            // same category and month (UNIQUE constraint).
            return db.insert(TABLE_BUDGETS, null, values) != -1;
        } catch (SQLException e) {
            Log.e(TAG, "addBudget failed", e);
            return false;
        }
    }

    public Cursor getBudgetsByUser(int userId) {
        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                TABLE_BUDGETS,
                null,
                COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                COL_MONTH + " DESC"
        );
    }

    public boolean updateBudget(Budget budget) {
        if (!isValidBudget(budget)) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COL_CATEGORY, budget.getCategory());
        values.put(COL_AMOUNT, budget.getAmount());
        values.put(COL_MONTH, budget.getMonth());

        try {
            int result = db.update(
                    TABLE_BUDGETS,
                    values,
                    COL_BUDGET_ID + " = ? AND " + COL_USER_ID + " = ?",
                    new String[]{
                            String.valueOf(budget.getBudgetId()),
                            String.valueOf(budget.getUserId())
                    }
            );
            return result > 0;
        } catch (SQLException e) {
            // e.g. UNIQUE(user, category, month) violated
            Log.e(TAG, "updateBudget failed", e);
            return false;
        }
    }

    // Insert the budget, or replace the amount if the user already has one
    // for this category and month. Runs in a single transaction.
    public boolean upsertBudget(Budget budget) {
        if (!isValidBudget(budget)) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COL_AMOUNT, budget.getAmount());

            int updated = db.update(
                    TABLE_BUDGETS,
                    values,
                    COL_USER_ID + " = ? AND " + COL_CATEGORY + " = ? AND " +
                            COL_MONTH + " = ?",
                    new String[]{
                            String.valueOf(budget.getUserId()),
                            budget.getCategory(),
                            budget.getMonth()
                    }
            );

            boolean ok = updated > 0;
            if (!ok) {
                values.put(COL_USER_ID, budget.getUserId());
                values.put(COL_CATEGORY, budget.getCategory());
                values.put(COL_MONTH, budget.getMonth());
                ok = db.insert(TABLE_BUDGETS, null, values) != -1;
            }

            if (ok) {
                db.setTransactionSuccessful();
            }
            return ok;
        } catch (SQLException e) {
            Log.e(TAG, "upsertBudget failed", e);
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public Cursor getBudgetsByUserAndMonth(int userId, String month) {
        SQLiteDatabase db = getReadableDatabase();
        return db.query(
                TABLE_BUDGETS,
                null,
                COL_USER_ID + " = ? AND " + COL_MONTH + " = ?",
                new String[]{String.valueOf(userId),
                        month == null ? "" : month.trim()},
                null,
                null,
                COL_CATEGORY + " ASC"
        );
    }

    public List<Budget> getBudgetListByUser(int userId) {
        List<Budget> list = new ArrayList<>();
        Cursor c = getBudgetsByUser(userId);
        try {
            while (c.moveToNext()) {
                list.add(new Budget(
                        c.getInt(c.getColumnIndexOrThrow(COL_BUDGET_ID)),
                        c.getInt(c.getColumnIndexOrThrow(COL_USER_ID)),
                        c.getString(c.getColumnIndexOrThrow(COL_CATEGORY)),
                        c.getDouble(c.getColumnIndexOrThrow(COL_AMOUNT)),
                        c.getString(c.getColumnIndexOrThrow(COL_MONTH))
                ));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public boolean deleteBudget(int budgetId, int userId) {
        SQLiteDatabase db = getWritableDatabase();

        int result = db.delete(
                TABLE_BUDGETS,
                COL_BUDGET_ID + " = ? AND " + COL_USER_ID + " = ?",
                new String[]{
                        String.valueOf(budgetId),
                        String.valueOf(userId)
                }
        );

        return result > 0;
    }

    // =========================
    // EXPENSE CALCULATIONS / FILTERS
    // =========================

    public double getTotalExpensesByUser(int userId) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(amount), 0) " +
                        "FROM Expenses WHERE user_id = ?",
                new String[]{String.valueOf(userId)}
        );

        try {
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0;
        } finally {
            cursor.close();
        }
    }

    // month format: yyyy-MM
    public double getMonthlyExpensesByUser(int userId, String month) {
        if (!isValidMonth(month)) {
            return 0;
        }
        month = month.trim();

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(amount), 0) FROM Expenses " +
                        "WHERE user_id = ? AND date >= ? AND date < ?",
                new String[]{
                        String.valueOf(userId),
                        month + "-01",
                        nextMonthStart(month)
                }
        );

        try {
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0;
        } finally {
            cursor.close();
        }
    }

    public Cursor getExpensesByCategory(int userId, String category) {
        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                TABLE_EXPENSES,
                null,
                COL_USER_ID + " = ? AND " + COL_CATEGORY + " = ?",
                new String[]{
                        String.valueOf(userId),
                        category == null ? "" : category
                },
                null,
                null,
                COL_DATE + " DESC"
        );
    }

    // Dates must use yyyy-MM-dd.
    public Cursor getExpensesByDateRange(
            int userId,
            String startDate,
            String endDate
    ) {
        SQLiteDatabase db = getReadableDatabase();

        if (startDate == null || endDate == null ||
                startDate.compareTo(endDate) > 0) {

            return db.query(
                    TABLE_EXPENSES,
                    null,
                    "1 = 0",
                    null,
                    null,
                    null,
                    COL_DATE + " DESC"
            );
        }

        return db.query(
                TABLE_EXPENSES,
                null,
                COL_USER_ID + " = ? AND " + COL_DATE + " >= ? AND " +
                        COL_DATE + " <= ?",
                new String[]{
                        String.valueOf(userId),
                        startDate,
                        endDate
                },
                null,
                null,
                COL_DATE + " DESC"
        );
    }

    // Combined filter. Any argument may be null/empty to skip that filter.
    // Dates use yyyy-MM-dd. Always restricted to this user.
    public Cursor getExpensesFiltered(
            int userId,
            String category,
            String startDate,
            String endDate
    ) {
        StringBuilder where = new StringBuilder(COL_USER_ID + " = ?");
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(userId));

        if (category != null && !category.trim().isEmpty()) {
            where.append(" AND ").append(COL_CATEGORY).append(" = ?");
            args.add(category.trim());
        }
        if (startDate != null && !startDate.trim().isEmpty()) {
            where.append(" AND ").append(COL_DATE).append(" >= ?");
            args.add(startDate.trim());
        }
        if (endDate != null && !endDate.trim().isEmpty()) {
            where.append(" AND ").append(COL_DATE).append(" <= ?");
            args.add(endDate.trim());
        }

        return getReadableDatabase().query(
                TABLE_EXPENSES,
                null,
                where.toString(),
                args.toArray(new String[0]),
                null,
                null,
                COL_DATE + " DESC"
        );
    }

    // Returns null if the expense does not exist or belongs to another user.
    public Expense getExpenseById(int expenseId, int userId) {
        Cursor c = getReadableDatabase().query(
                TABLE_EXPENSES,
                null,
                COL_EXPENSE_ID + " = ? AND " + COL_USER_ID + " = ?",
                new String[]{String.valueOf(expenseId),
                        String.valueOf(userId)},
                null,
                null,
                null
        );
        try {
            return c.moveToFirst() ? expenseFromCursor(c) : null;
        } finally {
            c.close();
        }
    }

    // Same as getExpensesByUser but returns objects (cursor closed for you).
    public List<Expense> getExpenseListByUser(int userId) {
        List<Expense> list = new ArrayList<>();
        Cursor c = getExpensesByUser(userId);
        try {
            while (c.moveToNext()) {
                list.add(expenseFromCursor(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    private Expense expenseFromCursor(Cursor c) {
        return new Expense(
                c.getInt(c.getColumnIndexOrThrow(COL_EXPENSE_ID)),
                c.getInt(c.getColumnIndexOrThrow(COL_USER_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_TITLE)),
                c.getDouble(c.getColumnIndexOrThrow(COL_AMOUNT)),
                c.getString(c.getColumnIndexOrThrow(COL_CATEGORY)),
                c.getString(c.getColumnIndexOrThrow(COL_DATE)),
                c.getString(c.getColumnIndexOrThrow(COL_DESCRIPTION))
        );
    }

    // Percentage of a category budget already spent (0 if no budget set).
    // Can exceed 100 when the budget is exceeded.
    public double getBudgetUsagePercent(
            int userId,
            String category,
            String month
    ) {
        double budget = getBudgetAmount(userId, category, month);
        if (budget <= 0) {
            return 0;
        }
        return getMonthlyExpensesByCategory(userId, category, month)
                / budget * 100.0;
    }

    // Total budget assigned to this user's categories for a month.
    public double getTotalBudgetByUserAndMonth(int userId, String month) {
        if (!isValidMonth(month)) {
            return 0;
        }

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(amount), 0) FROM Budgets " +
                        "WHERE user_id = ? AND month = ?",
                new String[]{
                        String.valueOf(userId),
                        month.trim()
                }
        );

        try {
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0;
        } finally {
            cursor.close();
        }
    }

    // Spending for one category during a month.
    public double getMonthlyExpensesByCategory(
            int userId,
            String category,
            String month
    ) {
        if (category == null || category.trim().isEmpty()
                || !isValidMonth(month)) {
            return 0;
        }
        month = month.trim();

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(amount), 0) FROM Expenses " +
                        "WHERE user_id = ? AND category = ? " +
                        "AND date >= ? AND date < ?",
                new String[]{
                        String.valueOf(userId),
                        category.trim(),
                        month + "-01",
                        nextMonthStart(month)
                }
        );

        try {
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0;
        } finally {
            cursor.close();
        }
    }

    // Remaining budget for one category in a month.
    // The result can be negative if the budget is exceeded.
    public double getRemainingBudget(
            int userId,
            String category,
            String month
    ) {
        double budget = getBudgetAmount(userId, category, month);
        double spent = getMonthlyExpensesByCategory(
                userId,
                category,
                month
        );

        return budget - spent;
    }

    public double getBudgetAmount(
            int userId,
            String category,
            String month
    ) {
        if (category == null || month == null) {
            return 0;
        }
        category = category.trim();
        month = month.trim();

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_BUDGETS,
                new String[]{COL_AMOUNT},
                COL_USER_ID + " = ? AND " + COL_CATEGORY + " = ? AND " +
                        COL_MONTH + " = ?",
                new String[]{
                        String.valueOf(userId),
                        category,
                        month
                },
                null,
                null,
                null
        );

        try {
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0;
        } finally {
            cursor.close();
        }
    }

    // Total monthly budget minus all expenses in that month.
    public double getRemainingMonthlyBudget(
            int userId,
            String month
    ) {
        return getTotalBudgetByUserAndMonth(userId, month)
                - getMonthlyExpensesByUser(userId, month);
    }

    // =========================
    // PASSWORD HASHING
    // =========================
    // Stored format: pbkdf2$<iterations>$<saltBase64>$<hashBase64>
    // Old format "<saltBase64>:<hashBase64>" (10000 iterations, SHA-256)
    // is still accepted so existing accounts keep working.

    private String hashPassword(String password) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);

            byte[] hash = generatePasswordHash(
                    password, salt, PBKDF2_ITERATIONS);

            return HASH_PREFIX + "$" + PBKDF2_ITERATIONS + "$"
                    + Base64.encodeToString(salt, Base64.NO_WRAP) + "$"
                    + Base64.encodeToString(hash, Base64.NO_WRAP);

        } catch (Exception e) {
            Log.e(TAG, "hashPassword failed", e);
            return null;
        }
    }

    private boolean verifyPassword(String password, String storedHash) {
        if (storedHash == null) {
            return false;
        }

        try {
            int iterations;
            String saltText;
            String hashText;

            if (storedHash.startsWith(HASH_PREFIX + "$")) {
                String[] p = storedHash.split("\\$");
                if (p.length != 4) {
                    return false;
                }
                iterations = Integer.parseInt(p[1]);
                saltText = p[2];
                hashText = p[3];
            } else {
                String[] p = storedHash.split(":");
                if (p.length != 2) {
                    return false;
                }
                iterations = LEGACY_ITERATIONS;
                saltText = p[0];
                hashText = p[1];
            }

            byte[] salt = Base64.decode(saltText, Base64.NO_WRAP);
            byte[] expected = Base64.decode(hashText, Base64.NO_WRAP);
            byte[] actual = generatePasswordHash(password, salt, iterations);

            return MessageDigest.isEqual(expected, actual);

        } catch (Exception e) {
            return false;
        }
    }

    private byte[] generatePasswordHash(
            String password,
            byte[] salt,
            int iterations
    ) throws Exception {

        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(), salt, iterations, HASH_BITS);

        SecretKeyFactory factory;
        try {
            // Available from API 26.
            factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        } catch (java.security.NoSuchAlgorithmException e) {
            // API 24-25 fallback (minSdk is 24).
            factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
        }

        return factory.generateSecret(spec).getEncoded();
    }
}
