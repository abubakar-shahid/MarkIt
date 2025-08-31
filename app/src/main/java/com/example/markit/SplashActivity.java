package com.example.markit;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.markit.database.DatabaseHelper;
import com.example.markit.database.UserProfile;

public class SplashActivity extends AppCompatActivity {
    private static final String TAG = "SplashActivity";
    private DatabaseHelper databaseHelper;
    private static final int SPLASH_DELAY = 2000; // 2 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        databaseHelper = new DatabaseHelper(this);

        new Handler().postDelayed(() -> {
            try {
                Intent intent = new Intent(SplashActivity.this, DashboardActivity.class);
                startActivity(intent);
                finish();
            } catch (Exception e) {
                Log.e(TAG, "Error initializing app", e);
                String errorMessage = e.getMessage();
                if (errorMessage == null || errorMessage.isEmpty()) {
                    errorMessage = "Unknown error occurred";
                }
                Toast.makeText(SplashActivity.this, 
                    "Error initializing app: " + errorMessage, 
                    Toast.LENGTH_LONG).show();
            }
        }, SPLASH_DELAY);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (databaseHelper != null) {
            databaseHelper.close();
        }
    }
}
