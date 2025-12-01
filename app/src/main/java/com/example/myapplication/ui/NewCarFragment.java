package com.example.myapplication.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.CarViewModel;
import com.example.myapplication.R;
import com.example.myapplication.data.Car;
import com.example.myapplication.data.HistoryEntry;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class NewCarFragment extends Fragment {

    private CarViewModel carViewModel;
    private HistoryAdapter adapter;
    private final List<HistoryEntry> historyEntries = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_new_car, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        carViewModel = new ViewModelProvider(requireActivity()).get(CarViewModel.class);

        TextInputEditText etRegistration = v.findViewById(R.id.etRegistration);
        TextInputEditText etModel        = v.findViewById(R.id.etModel);
        MaterialAutoCompleteTextView ddBrand = v.findViewById(R.id.ddBrand);
        MaterialAutoCompleteTextView ddYear  = v.findViewById(R.id.ddYear);

        RecyclerView rvHistory = v.findViewById(R.id.rvHistory);
        rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new HistoryAdapter(historyEntries);
        rvHistory.setAdapter(adapter);

        // AppBar (bouton "Créer")
        MaterialToolbar topAppBar = v.findViewById(R.id.topAppBar);
        topAppBar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_create) {
                createCar(etRegistration, ddBrand, etModel, ddYear);
                return true;
            }
            return false;
        });

        // Bouton "+" pour ajouter une entrée d'historique
        v.findViewById(R.id.btnAddHistory).setOnClickListener(btn -> showAddHistoryDialog());

        // Suggestions marque
        String[] brands = {"Audi", "BMW", "Mercedes", "Renault", "Peugeot", "Volkswagen"};
        ddBrand.setAdapter(new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                brands
        ));

        // Suggestions année (2025 -> 1990)
        List<String> years = new ArrayList<>();
        for (int y = 2025; y >= 1990; y--) years.add(String.valueOf(y));
        ddYear.setAdapter(new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                years
        ));
    }

    private void createCar(TextInputEditText etRegistration,
                           MaterialAutoCompleteTextView ddBrand,
                           TextInputEditText etModel,
                           MaterialAutoCompleteTextView ddYear) {

        String plate = safeText(etRegistration);
        String brand = safeText(ddBrand);
        String model = safeText(etModel);
        String year  = safeText(ddYear);

        if (plate.isEmpty() || brand.isEmpty() || model.isEmpty() || year.isEmpty()) {
            Toast.makeText(requireContext(), "Complète tous les champs", Toast.LENGTH_SHORT).show();
            return;
        }

        Car car = new Car(plate, brand, model, year, historyEntries);
        carViewModel.addCar(car);

        Toast.makeText(requireContext(), "Voiture ajoutée", Toast.LENGTH_SHORT).show();
        requireActivity().getSupportFragmentManager().popBackStack();
    }

    private String safeText(EditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    private void showAddHistoryDialog() {
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_add_history, null, false);

        EditText etTitle       = dialogView.findViewById(R.id.etTitle);
        EditText etDescription = dialogView.findViewById(R.id.etDescription);
        EditText etKm          = dialogView.findViewById(R.id.etKm);
        EditText etDate        = dialogView.findViewById(R.id.etDate);

        // Format JJ/MM/AAAA
        etDate.addTextChangedListener(new TextWatcher() {
            private String current = "";
            private final Calendar cal = Calendar.getInstance();

            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (!s.toString().equals(current)) {
                    String clean = s.toString().replaceAll("[^\\d]", "");
                    String cleanC = current.replaceAll("[^\\d]", "");

                    int cl = clean.length();
                    int sel = cl;
                    for (int i = 2; i <= cl && i < 6; i += 2) sel++;

                    if (clean.equals(cleanC)) sel--;

                    if (cl < 8) {
                        String ddmmyyyy = "JJMMAAAA";
                        clean = clean + ddmmyyyy.substring(cl);
                    } else {
                        int day = Integer.parseInt(clean.substring(0, 2));
                        int mon = Integer.parseInt(clean.substring(2, 4));
                        int year = Integer.parseInt(clean.substring(4, 8));

                        mon = Math.max(1, Math.min(12, mon));
                        cal.set(Calendar.MONTH, mon - 1);

                        year = Math.max(1900, Math.min(2100, year));
                        cal.set(Calendar.YEAR, year);

                        day = Math.min(day, cal.getActualMaximum(Calendar.DATE));
                        clean = String.format("%02d%02d%04d", day, mon, year);
                    }

                    clean = String.format("%s/%s/%s",
                            clean.substring(0, 2),
                            clean.substring(2, 4),
                            clean.substring(4, 8));

                    current = clean;
                    etDate.removeTextChangedListener(this);
                    etDate.setText(clean);
                    etDate.setSelection(Math.min(sel, clean.length()));
                    etDate.addTextChangedListener(this);
                }
            }
        });

        new AlertDialog.Builder(requireContext())
                .setTitle("Nouvelle entrée")
                .setView(dialogView)
                .setPositiveButton("Ajouter", (dialog, which) -> {
                    String title = safeText(etTitle);
                    String desc  = safeText(etDescription);
                    String km    = safeText(etKm);
                    String date  = safeText(etDate);

                    if (title.isEmpty()) {
                        Toast.makeText(requireContext(), "Titre obligatoire", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    historyEntries.add(new HistoryEntry(title, desc, km, date));
                    adapter.notifyItemInserted(historyEntries.size() - 1);
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    // --- Adapter interne pour la liste d'historique ---

    private static class HistoryAdapter extends RecyclerView.Adapter<HistoryViewHolder> {

        private final List<HistoryEntry> data;

        HistoryAdapter(List<HistoryEntry> data) {
            this.data = data;
        }

        @NonNull
        @Override
        public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_history_new_car, parent, false);
            return new HistoryViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
            HistoryEntry entry = data.get(position);
            holder.bind(entry);
        }

        @Override
        public int getItemCount() {
            return data.size();
        }
    }

    private static class HistoryViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvTitle;
        private final TextView tvSubtitle;
        private final TextView tvKm;
        private final TextView tvDate;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle    = itemView.findViewById(R.id.tvTitle);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
            tvKm       = itemView.findViewById(R.id.tvKm);
            tvDate     = itemView.findViewById(R.id.tvDate);
        }

        void bind(HistoryEntry entry) {
            tvTitle.setText(entry.getTitle());
            tvSubtitle.setText(entry.getSubtitle());
            tvKm.setText(entry.getKm());
            tvDate.setText(entry.getDate());
        }
    }

}
