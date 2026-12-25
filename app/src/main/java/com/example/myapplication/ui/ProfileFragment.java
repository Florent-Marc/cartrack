package com.example.myapplication.ui;

import android.os.Bundle;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.myapplication.BuildConfig;
import com.example.myapplication.R;

public class ProfileFragment extends Fragment {
    private GarageBackupViewModel backup;
    private final ActivityResultLauncher<String> exportFile = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/json"), this::exportBackup);
    private final ActivityResultLauncher<String[]> importFile = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::importBackup);

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        backup = new ViewModelProvider(requireActivity()).get(GarageBackupViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TextView version = view.findViewById(R.id.profileAppVersion);
        version.setText(getString(R.string.profile_app_version, BuildConfig.VERSION_NAME));
        View export = view.findViewById(R.id.profileExport);
        View importAction = view.findViewById(R.id.profileImport);
        View logout = view.findViewById(R.id.profileLogout);
        TextView status = view.findViewById(R.id.profileBackupStatus);

        export.setOnClickListener(v -> exportFile.launch("cartrack-garage.json"));
        importAction.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                .setTitle(R.string.backup_import)
                .setMessage(R.string.backup_import_explanation)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.backup_choose_file, (dialog, which) ->
                        importFile.launch(new String[]{"*/*"}))
                .show());
        logout.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                .setTitle(R.string.profile_logout)
                .setMessage(R.string.profile_logout_explanation)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.profile_logout_confirm, (dialog, which) ->
                        requireActivity().finishAndRemoveTask())
                .show());

        backup.busy().observe(getViewLifecycleOwner(), busy -> {
            boolean enabled = !Boolean.TRUE.equals(busy);
            export.setEnabled(enabled);
            importAction.setEnabled(enabled);
            logout.setEnabled(enabled);
            if (!enabled) status.setText(R.string.backup_working);
        });
        backup.message().observe(getViewLifecycleOwner(), message -> {
            if (message != null) status.setText(message);
        });
    }

    private void exportBackup(Uri uri) {
        if (uri != null) {
            backup.clearMessage();
            backup.exportTo(uri);
        }
    }

    private void importBackup(Uri uri) {
        if (uri != null) {
            backup.clearMessage();
            backup.importFrom(uri);
        }
    }
}
