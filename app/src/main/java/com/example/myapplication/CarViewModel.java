package com.example.myapplication;

import android.app.Application;
import android.database.sqlite.SQLiteException;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.myapplication.data.Car;
import com.example.myapplication.data.CarDatabase;
import com.example.myapplication.data.HistoryEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.Executor;
import java.util.function.IntSupplier;

public class CarViewModel extends AndroidViewModel {
    public static final int SAVED = 1;
    public static final int DUPLICATE = 0;
    public static final int MISSING = -1;
    public static final int ERROR = -2;

    public interface Completion {
        void accept(int result);
    }

    private static final Executor WRITES = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final CarDatabase.Cars dao;
    private final LiveData<List<Car>> cars;

    public CarViewModel(@NonNull Application application) {
        super(application);
        dao = CarDatabase.get(application).cars();
        cars = Transformations.map(dao.observeAll(), rows -> {
            List<Car> result = new ArrayList<>();
            for (CarDatabase.VehicleWithHistory row : rows) result.add(row.toCar());
            return result;
        });
    }

    public LiveData<List<Car>> getCars() {
        return cars;
    }

    public LiveData<Car> getCar(long id) {
        return Transformations.map(dao.observe(id), row -> row == null ? null : row.toCar());
    }

    public void saveCar(Car car, Completion completion) {
        CarDatabase.Vehicle vehicle = new CarDatabase.Vehicle();
        vehicle.id = car.getId();
        vehicle.registration = car.getRegistration();
        vehicle.plateKey = vehicle.registration.toUpperCase(Locale.ROOT).replaceAll("[\\s-]+", "");
        vehicle.brand = car.getBrand();
        vehicle.model = car.getModel();
        vehicle.year = car.getYear();
        write(() -> dao.save(vehicle, car.getHistory()), completion);
    }

    public void addMaintenance(long id, HistoryEntry entry, Completion completion) {
        write(() -> dao.addMaintenance(id, entry) ? SAVED : MISSING, completion);
    }

    public void delete(long id, Completion completion) {
        write(() -> dao.delete(id) == 1 ? SAVED : MISSING, completion);
    }

    private void write(IntSupplier operation, Completion completion) {
        WRITES.execute(() -> {
            int result;
            try {
                result = operation.getAsInt();
            } catch (SQLiteException exception) {
                android.util.Log.e("CarTrack", "Database write failed", exception);
                result = ERROR;
            }
            int outcome = result;
            main.post(() -> completion.accept(outcome));
        });
    }
}
