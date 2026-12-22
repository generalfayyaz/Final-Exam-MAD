
package com.example.spend_wise.activities;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import com.example.spend_wise.R;
import com.example.spend_wise.utils.SessionManager;
import com.example.spend_wise.utils.DashboardUi;

public class DashboardActivity extends Activity {

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        sessionManager = new SessionManager(this);

        if (!sessionManager.isLoggedIn()) {
            openLogin();
            return;
        }

        TextView tvWelcome = findViewById(R.id.tvWelcome);
        Button btnLogout = findViewById(R.id.btnLogout);

        tvWelcome.setText("Welcome, " + sessionManager.getName() + "!");

        DashboardUi.bind(this, () -> {
            sessionManager.logout();
            openLogin();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sessionManager != null && sessionManager.isLoggedIn()
                && findViewById(R.id.tvMonthlyExpense) != null) {
            DashboardUi.bind(this, () -> {
                sessionManager.logout();
                openLogin();
            });
        }
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
