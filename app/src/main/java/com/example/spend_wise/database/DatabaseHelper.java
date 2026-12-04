package com.example.spend_wise.database;

import android.content.Context;

public class DatabaseHelper {

    public DatabaseHelper(Context context) {
    }

    public boolean registerUser(
            String name,
            String email,
            String password
    ) {
        return false;
    }

    public boolean checkUser(
            String email,
            String password
    ) {
        return false;
    }

    public String getUserNameByEmail(
            String email
    ) {
        return "";
    }
}
