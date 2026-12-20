package com.example.myapplication.ui;

import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;

import androidx.fragment.app.Fragment;

import com.example.myapplication.R;
import com.example.myapplication.data.HistoryEntry;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.function.Consumer;

final class MaintenanceDialog {
    private MaintenanceDialog() {}

    static void show(Fragment fragment, Consumer<HistoryEntry> onAdd) {
        View view = LayoutInflater.from(fragment.requireContext())
                .inflate(R.layout.dialog_add_history, null, false);
        EditText title = view.findViewById(R.id.etTitle);
        EditText description = view.findViewById(R.id.etDescription);
        EditText mileage = view.findViewById(R.id.etKm);
        EditText date = view.findViewById(R.id.etDate);

        AlertDialog dialog = new AlertDialog.Builder(fragment.requireContext())
                .setTitle(R.string.new_maintenance)
                .setView(view)
                .setPositiveButton(R.string.add_maintenance, null)
                .setNegativeButton(android.R.string.cancel, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            String name = title.getText().toString().trim();
            if (name.isEmpty()) {
                title.setError(fragment.getString(R.string.required_field));
                return;
            }
            int dateKey = parseDate(date.getText().toString().trim());
            if (dateKey == 0) {
                date.setError(fragment.getString(R.string.invalid_maintenance_date));
                return;
            }
            String distance = mileage.getText().toString().trim();
            Long kilometers = null;
            if (!distance.isEmpty()) {
                try {
                    kilometers = Long.valueOf(distance);
                    if (kilometers < 0) throw new NumberFormatException();
                } catch (NumberFormatException exception) {
                    mileage.setError(fragment.getString(R.string.invalid_mileage));
                    return;
                }
            }
            onAdd.accept(new HistoryEntry(name, description.getText().toString().trim(),
                    kilometers, dateKey));
            dialog.dismiss();
        });
        androidx.lifecycle.Lifecycle lifecycle = fragment.getViewLifecycleOwner().getLifecycle();
        androidx.lifecycle.DefaultLifecycleObserver observer = new androidx.lifecycle.DefaultLifecycleObserver() {
            @Override
            public void onDestroy(androidx.lifecycle.LifecycleOwner owner) {
                dialog.dismiss();
            }
        };
        dialog.setOnDismissListener(ignored -> lifecycle.removeObserver(observer));
        lifecycle.addObserver(observer);
    }

    static int parseDate(String value) {
        if (!value.matches("[0-9]{2}/[0-9]{2}/[0-9]{4}")) return 0;
        int day = Integer.parseInt(value.substring(0, 2));
        int month = Integer.parseInt(value.substring(3, 5));
        int year = Integer.parseInt(value.substring(6, 10));
        Calendar calendar = new GregorianCalendar();
        calendar.clear();
        calendar.setLenient(false);
        calendar.set(year, month - 1, day);
        try {
            calendar.getTimeInMillis();
            return year * 10000 + month * 100 + day;
        } catch (IllegalArgumentException exception) {
            return 0;
        }
    }
}
