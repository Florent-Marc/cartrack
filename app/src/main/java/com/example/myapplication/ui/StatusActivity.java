package com.example.myapplication.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.google.android.material.card.MaterialCardView;

public class StatusActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "cartrack_prefs";
    public static final String KEY_CONNECTION_MODE = "connection_mode"; // "online" ou "offline"

    private MaterialCardView cardOffline;
    private MaterialCardView cardOnline;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_status);

        cardOffline = findViewById(R.id.cardOffline);
        cardOnline = findViewById(R.id.cardOnline);

        // Sélection offline
        cardOffline.setOnClickListener(v -> {
            saveMode("offline");
            goToMain();
        });

        // Sélection online
        cardOnline.setOnClickListener(v -> {
            saveMode("online");
            goToMain();
        });
    }

    private void saveMode(String mode) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_CONNECTION_MODE, mode)
                .apply();
    }

    private void goToMain() {
        Intent intent = new Intent(StatusActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
