package com.example.myapplication.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;

import com.example.myapplication.R;
import com.example.myapplication.update.UpdateViewModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {
    private static final String UPDATE_DIALOG = "app_update";
    private UpdateViewModel updateCheck;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // On garde top / left / right, mais PAS bottom
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });


        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment f;
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                f = new HomeFragment();
            } else if (id == R.id.nav_new) {
                f = new NewCarFragment();
            } else if (id == R.id.nav_profile) {
                f = new ProfileFragment();
            } else {
                return false;
            }

            getSupportFragmentManager().popBackStack(null,
                    androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, f)
                    .commit();

            return true;
        });

        // Fragment par défaut
        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }

        updateCheck = new ViewModelProvider(this).get(UpdateViewModel.class);
        updateCheck.getAvailableVersion().observe(this, version -> {
            if (getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) offerUpdate(version);
        });
    }

    @Override
    protected void onResumeFragments() {
        super.onResumeFragments();
        offerUpdate(updateCheck.getAvailableVersion().getValue());
    }

    private void offerUpdate(String version) {
        if (version == null || getSupportFragmentManager().isStateSaved()) return;
        if (getSupportFragmentManager().findFragmentByTag(UPDATE_DIALOG) == null) {
            UpdateDialog.forVersion(version).show(getSupportFragmentManager(), UPDATE_DIALOG);
        }
        updateCheck.markOffered();
    }
}
