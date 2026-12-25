package com.example.myapplication.ui;

import android.os.Bundle;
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
import com.example.myapplication.data.VehicleParts;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class NewCarFragment extends Fragment {

    private static final String ARG_ID = "car_id";
    private long carId;
    private boolean saving;
    private boolean loaded;
    private CarViewModel carViewModel;

    static NewCarFragment edit(long id) {
        NewCarFragment fragment = new NewCarFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_ID, id);
        fragment.setArguments(args);
        return fragment;
    }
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

        carId = getArguments() == null ? 0 : getArguments().getLong(ARG_ID);
        loaded = carId == 0;

        // AppBar
        MaterialToolbar topAppBar = v.findViewById(R.id.topAppBar);
        topAppBar.setNavigationOnClickListener(ignored -> closeForm());
        topAppBar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_create) {
                createCar(v, etRegistration, ddBrand, etModel, ddYear);
                return true;
            }
            return false;
        });

        View addHistory = v.findViewById(R.id.btnAddHistory);
        addHistory.setOnClickListener(btn -> MaintenanceDialog.show(this, entry -> {
            historyEntries.add(entry);
            adapter.notifyItemInserted(historyEntries.size() - 1);
        }));
        if (carId != 0) {
            topAppBar.setTitle(R.string.edit_vehicle);
            topAppBar.getMenu().findItem(R.id.action_create).setTitle(R.string.save_vehicle);
            addHistory.setVisibility(View.GONE);
            rvHistory.setVisibility(View.GONE);
            carViewModel.getCar(carId).observe(getViewLifecycleOwner(), car -> {
                if (car == null) {
                    loaded = false;
                    topAppBar.getMenu().findItem(R.id.action_create).setEnabled(false);
                    Toast.makeText(requireContext(), R.string.vehicle_missing, Toast.LENGTH_SHORT).show();
                    return;
                }
                if (loaded) return;
                if (savedInstanceState == null) {
                    etRegistration.setText(car.getRegistration());
                    etModel.setText(car.getModel());
                    ddBrand.setText(car.getBrand(), false);
                    ddYear.setText(car.getYear(), false);
                    VehicleParts parts = car.getParts();
                    if (parts != null) {
                        ((EditText) v.findViewById(R.id.etVin)).setText(parts.vin);
                        ((EditText) v.findViewById(R.id.etTrim)).setText(parts.trim);
                        ((EditText) v.findViewById(R.id.etEngine)).setText(parts.engine);
                        ((EditText) v.findViewById(R.id.etEngineCode)).setText(parts.engineCode);
                        ((EditText) v.findViewById(R.id.etFuel)).setText(parts.fuel);
                        ((EditText) v.findViewById(R.id.etTransmission)).setText(parts.transmission);
                        ((EditText) v.findViewById(R.id.etPartReferences)).setText(parts.partReferences);
                    }
                }
                loaded = true;
            });
        }

        // Suggestions marque
        String[] brands = {"Audi", "BMW", "Mercedes", "Renault", "Peugeot", "Volkswagen"};
        ddBrand.setAdapter(new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                brands
        ));

        // Suggestions année
        List<String> years = new ArrayList<>();
        for (int y = Calendar.getInstance().get(Calendar.YEAR); y >= 1990; y--) years.add(String.valueOf(y));
        ddYear.setAdapter(new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                years
        ));
    }

    private void createCar(View form, TextInputEditText etRegistration,
                           MaterialAutoCompleteTextView ddBrand,
                           TextInputEditText etModel,
                           MaterialAutoCompleteTextView ddYear) {

        if (saving || !loaded) return;

        String plate = safeText(etRegistration);
        String brand = safeText(ddBrand);
        String model = safeText(etModel);
        String year = safeText(ddYear);

        if (plate.replaceAll("[\\s-]+", "").isEmpty()) {
            etRegistration.setError(getString(R.string.required_field));
            return;
        }
        if (brand.isEmpty() || model.isEmpty()) {
            Toast.makeText(requireContext(), R.string.complete_vehicle, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean unknownImportedYear = carId != 0 && (year.isEmpty() || "/".equals(year) || "-".equals(year));
        if (!unknownImportedYear && (!year.matches("[0-9]{4}") || Integer.parseInt(year) < 1886
                || Integer.parseInt(year) > Calendar.getInstance().get(Calendar.YEAR) + 1)) {
            ddYear.setError(getString(R.string.invalid_vehicle_year));
            return;
        }

        View screen = getView();
        saving = true;
        VehicleParts parts = new VehicleParts(
                optionalText(form.findViewById(R.id.etVin)),
                optionalText(form.findViewById(R.id.etTrim)),
                optionalText(form.findViewById(R.id.etEngine)),
                optionalText(form.findViewById(R.id.etEngineCode)),
                optionalText(form.findViewById(R.id.etFuel)),
                optionalText(form.findViewById(R.id.etTransmission)),
                optionalText(form.findViewById(R.id.etPartReferences)));
        carViewModel.saveCar(new Car(carId, plate, brand, model, year, null, null, historyEntries, parts), result -> {
            saving = false;
            if (getView() != screen || !isAdded()) return;
            if (result == CarViewModel.DUPLICATE) {
                etRegistration.setError(getString(R.string.duplicate_plate));
                return;
            }
            if (result != CarViewModel.SAVED) {
                Toast.makeText(requireContext(), result == CarViewModel.MISSING
                        ? R.string.vehicle_missing : R.string.database_write_error, Toast.LENGTH_SHORT).show();
                return;
            }
            closeForm();
        });
    }

    private void closeForm() {
        if (carId == 0) {
            BottomNavigationView navigation = requireActivity().findViewById(R.id.bottomNav);
            navigation.setSelectedItemId(R.id.nav_home);
        } else {
            getParentFragmentManager().popBackStack();
        }
    }

    private String optionalText(EditText field) {
        String value = safeText(field);
        return value.isEmpty() ? null : value;
    }

    private String safeText(EditText et) {
        return et.getText().toString().trim();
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
