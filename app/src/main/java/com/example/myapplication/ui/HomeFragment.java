package com.example.myapplication.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.myapplication.CarViewModel;
import com.example.myapplication.R;
import com.example.myapplication.data.Car;
import com.example.myapplication.data.HistoryEntry;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private TextInputEditText etSearch;
    private LinearLayout listContainer;
    private TextView resultsHeading;

    private final List<Car> allCars = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etSearch = view.findViewById(R.id.etSearch);
        listContainer = view.findViewById(R.id.listContainer);

        resultsHeading = view.findViewById(R.id.searchResultsHeading);
        CarViewModel carViewModel = new ViewModelProvider(requireActivity()).get(CarViewModel.class);

        // Observe la liste de voitures depuis le ViewModel
        carViewModel.getCars().observe(getViewLifecycleOwner(), cars -> {
            allCars.clear();
            if (cars != null) allCars.addAll(cars);
            applyFilter();
        });

        // Recherche en temps réel
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { applyFilter(); }
        });

        etSearch.setOnEditorActionListener((field, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) return false;
            hideKeyboard();
            return true;
        });
    }

    @Override
    public void onDestroyView() {
        etSearch = null;
        listContainer = null;
        resultsHeading = null;
        super.onDestroyView();
    }

    private void applyFilter() {
        String query = etSearch.getText() == null ? "" : etSearch.getText().toString();
        List<Car> matches = VehicleSearch.filter(allCars, query);
        if (query.trim().isEmpty()) {
            resultsHeading.setText(R.string.search_garage_heading);
        } else {
            int count = matches.size();
            resultsHeading.setText(getResources().getQuantityString(R.plurals.vehicle_search_results, count, count));
        }
        showCars(matches);
    }

    private void showCars(List<Car> cars) {
        if (listContainer == null) return;
        listContainer.removeAllViews();
        if (cars.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText(allCars.isEmpty() ? R.string.no_vehicles : R.string.no_matching_vehicle);
            empty.setTextColor(resultsHeading.getCurrentTextColor());
            listContainer.addView(empty);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (Car car : cars) {
            View card = inflater.inflate(R.layout.item_history_activity, listContainer, false);

            TextView tvPlate  = card.findViewById(R.id.tvPlate);
            TextView tvType   = card.findViewById(R.id.tvHistoryType);
            TextView tvDesc   = card.findViewById(R.id.tvHistoryDesc);
            TextView tvKm     = card.findViewById(R.id.tvHistoryKm);
            View historyContainer = card.findViewById(R.id.layoutHistoryContainer);

            tvPlate.setText(car.getRegistration());
            TextView summary = card.findViewById(R.id.tvVehicleSummary);
            String year = car.getYear();
            summary.setText(year != null && year.matches("[0-9]{4}") ? car.toString()
                    : getString(R.string.vehicle_card_name, car.getBrand(), car.getModel()));

            // Dernière entrée d'historique si dispo
            List<HistoryEntry> history = car.getHistory();
            if (history != null && !history.isEmpty()) {
                HistoryEntry last = history.get(history.size() - 1);
                historyContainer.setVisibility(View.VISIBLE);
                tvType.setText(last.getTitle());
                tvDesc.setText(last.getSubtitle());
                tvKm.setText(last.getKm());
            } else {
                historyContainer.setVisibility(View.GONE);
            }

            // Navigation vers les détails
            card.setOnClickListener(v -> {
                hideKeyboard();
                Fragment f = CarDetailsFragment.newInstance(car.getId());
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .setReorderingAllowed(true)
                        .replace(R.id.fragment_container, f)
                        .addToBackStack(null)
                        .commit();
            });

            listContainer.addView(card);
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) requireContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);

        View current = requireActivity().getCurrentFocus();
        if (current != null) {
            imm.hideSoftInputFromWindow(current.getWindowToken(), 0);
        }
    }

}
