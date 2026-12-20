package com.example.myapplication.ui;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.example.myapplication.R;

public class UpdateDialog extends DialogFragment {
    private static final String ARG_VERSION = "version";
    private static final String RELEASES = "https://github.com/Florent-Marc/cartrack/releases/tag/";

    static UpdateDialog forVersion(String version) {
        Bundle args = new Bundle();
        args.putString(ARG_VERSION, version);
        UpdateDialog dialog = new UpdateDialog();
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        String version = requireArguments().getString(ARG_VERSION);
        return new AlertDialog.Builder(requireContext())
                .setTitle(R.string.update_available)
                .setMessage(getString(R.string.update_message, version))
                .setNegativeButton(R.string.update_later, null)
                .setPositiveButton(R.string.update_open_release, (dialog, which) -> {
                    Intent browser = new Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES + Uri.encode(version)));
                    try {
                        startActivity(browser);
                    } catch (ActivityNotFoundException exception) {
                        Toast.makeText(requireContext(), R.string.update_no_browser, Toast.LENGTH_SHORT).show();
                    }
                })
                .create();
    }
}
