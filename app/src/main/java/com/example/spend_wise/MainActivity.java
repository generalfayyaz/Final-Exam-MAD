
package com.example.spend_wise;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

import com.example.spend_wise.activities.DashboardActivity;
import com.example.spend_wise.activities.LoginActivity;
import com.example.spend_wise.utils.SessionManager;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager sessionManager = new SessionManager(this);

        Intent intent;

        if (sessionManager.isLoggedIn()) {
            intent = new Intent(this, DashboardActivity.class);
        } else {
            intent = new Intent(this, LoginActivity.class);
        }

        startActivity(intent);
        finish();
    }
}
