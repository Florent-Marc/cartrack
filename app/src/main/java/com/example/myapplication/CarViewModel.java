package com.example.myapplication;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.myapplication.data.Car;
import com.example.myapplication.data.HistoryEntry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CarViewModel extends ViewModel {

    private final MutableLiveData<List<Car>> cars = new MutableLiveData<>(new ArrayList<>());

    public CarViewModel() {
        // Données de démo
        List<Car> initial = new ArrayList<>();

        initial.add(new Car(
                "2-EGS-149",
                "Audi",
                "A3 Sportback",
                "2023",
                Arrays.asList(
                        new HistoryEntry("Livraison", "Véhicule neuf", "15 km", "12/04/2023"),
                        new HistoryEntry("Entretien", "Vidange + filtre", "18 500 km", "18/02/2024")
                )
        ));

        initial.add(new Car(
                "1-ABC-123",
                "BMW",
                "X5 xDrive30d",
                "2020",
                Arrays.asList(
                        new HistoryEntry("Livraison", "Véhicule neuf", "20 km", "08/05/2020"),
                        new HistoryEntry("Grand entretien", "Liquide frein + filtres", "60 500 km", "15/01/2024")
                )
        ));

        initial.add(new Car(
                "9-ZZZ-777",
                "Renault",
                "Clio IV TCe 90",
                "2018",
                Arrays.asList(
                        new HistoryEntry("Livraison", "Véhicule neuf", "12 km", "19/02/2018"),
                        new HistoryEntry("Courroie", "Courroie d'accessoire", "55 700 km", "30/09/2022")
                )
        ));

        cars.setValue(initial);
    }

    public LiveData<List<Car>> getCars() {
        return cars;
    }

    public void addCar(Car car) {
        List<Car> current = cars.getValue();
        if (current == null) current = new ArrayList<>();
        else current = new ArrayList<>(current);

        current.add(car);
        cars.setValue(current);
    }

    public Car findByPlate(String plate) {
        List<Car> current = cars.getValue();
        if (current == null) return null;

        for (Car c : current) {
            if (c.getRegistration().equalsIgnoreCase(plate)) {
                return c;
            }
        }
        return null;
    }
}
