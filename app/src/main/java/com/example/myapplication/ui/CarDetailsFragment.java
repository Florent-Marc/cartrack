package com.example.myapplication.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.example.myapplication.data.HistoryEntry;
import com.example.myapplication.data.VehicleParts;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CarDetailsFragment extends Fragment {

    private static final String ARG_ID = "car_id";

    public static CarDetailsFragment newInstance(long id) {
        Bundle args = new Bundle();
        args.putLong(ARG_ID, id);
        CarDetailsFragment f = new CarDetailsFragment();
        f.setArguments(args);
        return f;
    }

    private CarViewModel carViewModel;
    private boolean deleting;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_car_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        carViewModel = new ViewModelProvider(requireActivity()).get(CarViewModel.class);

        MaterialToolbar bar = v.findViewById(R.id.topAppBar);
        bar.setNavigationOnClickListener(view ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );
        long id = getArguments() == null ? 0 : getArguments().getLong(ARG_ID);
        bar.setOnMenuItemClickListener(item -> {
            int action = item.getItemId();
            if (action == R.id.action_edit) {
                getParentFragmentManager().beginTransaction()
                        .setReorderingAllowed(true)
                        .replace(R.id.fragment_container, NewCarFragment.edit(id))
                        .addToBackStack(null)
                        .commit();
                return true;
            }
            if (action == R.id.action_delete && !deleting) {
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.delete_vehicle)
                        .setMessage(R.string.confirm_delete_vehicle)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.delete_vehicle, (dialog, which) -> {
                            deleting = true;
                            carViewModel.delete(id, result -> {
                                deleting = false;
                                if (!isAdded() || getView() != v) return;
                                if (result == CarViewModel.SAVED) {
                                    getParentFragmentManager().popBackStack();
                                } else {
                                    showWriteError(v, result);
                                }
                            });
                        }).show();
                return true;
            }
            return false;
        });

        TextView tvPlate = v.findViewById(R.id.tvPlate);
        TextView tvBrand = v.findViewById(R.id.tvBrand);
        TextView tvModel = v.findViewById(R.id.tvModel);
        TextView tvOwner = v.findViewById(R.id.tvOwner);
        TextView tvYear  = v.findViewById(R.id.tvYear);
        TextView tvTech  = v.findViewById(R.id.tvTech);
        TextView partsDetails = v.findViewById(R.id.vehiclePartsDetails);
        RecyclerView rv = v.findViewById(R.id.rvTimeline);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        bar.getMenu().setGroupEnabled(R.id.vehicle_actions, false);
        View addMaintenance = v.findViewById(R.id.btnAddHistory);
        addMaintenance.setEnabled(false);
        addMaintenance.setOnClickListener(button -> MaintenanceDialog.show(this, entry ->
                carViewModel.addMaintenance(id, entry, result -> showWriteError(v, result))));

        carViewModel.getCar(id).observe(getViewLifecycleOwner(), car -> {
            bar.getMenu().setGroupEnabled(R.id.vehicle_actions, car != null);
            addMaintenance.setEnabled(car != null);
            if (car == null) {
                if (!deleting) tvPlate.setText(R.string.vehicle_missing);
                return;
            }
            tvPlate.setText(car.getRegistration());
            tvBrand.setText(car.getBrand());
            tvModel.setText(car.getModel());
            tvYear.setText(car.getYear());
            String owner = car.getOwner();
            if (owner == null || owner.trim().isEmpty() || "/".equals(owner.trim())
                    || "-".equals(owner.trim())) {
                tvOwner.setText(R.string.unknown_owner);
            } else {
                tvOwner.setText(owner);
            }
            tvTech.setText(car.getTechnicalControl() == null ? "/" : car.getTechnicalControl());
            showParts(partsDetails, car.getParts());
            List<HistoryEntry> history = new ArrayList<>(car.getHistory());
            Collections.reverse(history);
            rv.setAdapter(new TimelineAdapter(history));
        });
    }

    private void showParts(TextView details, VehicleParts parts) {
        List<String> rows = new ArrayList<>();
        if (parts != null) {
            addPartRow(rows, R.string.vehicle_part_vin, parts.vin);
            addPartRow(rows, R.string.vehicle_part_trim, parts.trim);
            addPartRow(rows, R.string.vehicle_part_engine, parts.engine);
            addPartRow(rows, R.string.vehicle_part_enginecode, parts.engineCode);
            addPartRow(rows, R.string.vehicle_part_fuel, parts.fuel);
            addPartRow(rows, R.string.vehicle_part_transmission, parts.transmission);
            addPartRow(rows, R.string.vehicle_part_partreferences, parts.partReferences);
        }
        details.setText(rows.isEmpty() ? getString(R.string.vehicle_parts_empty) : TextUtils.join("\n", rows));
    }

    private void addPartRow(List<String> rows, int label, String value) {
        if (value != null && !value.isEmpty()) {
            rows.add(getString(R.string.vehicle_part_value, getString(label), value));
        }
    }

    private void showWriteError(View screen, int result) {
        if (result != CarViewModel.SAVED && isAdded() && getView() == screen) {
            Toast.makeText(requireContext(), result == CarViewModel.MISSING
                    ? R.string.vehicle_missing : R.string.database_write_error, Toast.LENGTH_SHORT).show();
        }
    }

    // --- Adapter de la timeline ---

    private static class TimelineAdapter extends RecyclerView.Adapter<TimelineViewHolder> {

        private final List<HistoryEntry> data;

        TimelineAdapter(List<HistoryEntry> data) {
            this.data = data;
        }

        @NonNull
        @Override
        public TimelineViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_timeline, parent, false);
            return new TimelineViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull TimelineViewHolder holder, int position) {
            HistoryEntry entry = data.get(position);
            holder.bind(entry, position == 0);
        }

        @Override
        public int getItemCount() {
            return data == null ? 0 : data.size();
        }
    }

    private static class TimelineViewHolder extends RecyclerView.ViewHolder {

        private final View marker;
        private final TextView tvDate;
        private final TextView tvTitle;
        private final TextView tvDesc;

        TimelineViewHolder(@NonNull View itemView) {
            super(itemView);
            marker = itemView.findViewById(R.id.marker);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDesc = itemView.findViewById(R.id.tvDesc);
        }

        void bind(HistoryEntry entry, boolean isFirst) {
            tvDate.setText(entry.getDate());
            tvTitle.setText(entry.getTitle());
            tvDesc.setText(entry.getSubtitle());

            // Exemple: agrandir le premier marker
            if (isFirst) {
                marker.setScaleX(1.2f);
                marker.setScaleY(1.2f);
            } else {
                marker.setScaleX(1.0f);
                marker.setScaleY(1.0f);
            }
        }
    }
}
