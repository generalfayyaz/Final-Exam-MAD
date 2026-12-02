package com.example.spend_wise.activities;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.spend_wise.R;
import com.example.spend_wise.utils.DashboardUi;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        bindDashboard();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (findViewById(R.id.tvMonthlyExpense) != null) bindDashboard();
    }

    private void bindDashboard() {
        DashboardUi.bind(this, () ->
                Toast.makeText(this, "You are already on the dashboard.", Toast.LENGTH_SHORT).show()
        );
    }
}
