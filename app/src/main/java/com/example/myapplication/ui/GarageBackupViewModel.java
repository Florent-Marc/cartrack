package com.example.myapplication.ui;

import android.app.Application;
import android.database.sqlite.SQLiteException;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.R;
import com.example.myapplication.data.Car;
import com.example.myapplication.data.CarDatabase;
import com.example.myapplication.data.GarageBackup;

import org.json.JSONException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class GarageBackupViewModel extends AndroidViewModel {
    private static final Executor FILE_IO = Executors.newSingleThreadExecutor();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<String> message = new MutableLiveData<>();
    private final CarDatabase.Cars cars;

    public GarageBackupViewModel(@NonNull Application application) {
        super(application);
        cars = CarDatabase.get(application).cars();
    }

    LiveData<Boolean> busy() { return busy; }
    LiveData<String> message() { return message; }
    void clearMessage() { message.setValue(null); }

    void exportTo(Uri uri) {
        run(() -> {
            try (OutputStream output = getApplication().getContentResolver().openOutputStream(uri, "wt")) {
                if (output == null) throw new IOException("Unable to open backup output");
                GarageBackup.write(cars.snapshot(), output);
            }
            return getApplication().getString(R.string.backup_export_success);
        }, R.string.backup_export_failed);
    }

    void importFrom(Uri uri) {
        run(() -> {
            List<Car> incoming;
            try (InputStream input = getApplication().getContentResolver().openInputStream(uri)) {
                if (input == null) throw new IOException("Unable to open backup input");
                incoming = GarageBackup.read(input);
            } catch (JSONException exception) {
                return getApplication().getString(R.string.backup_invalid);
            }
            int added = cars.importCars(incoming);
            return getApplication().getString(R.string.backup_import_success, added, incoming.size() - added);
        }, R.string.backup_import_failed);
    }

    private interface FileOperation {
        String run() throws IOException, JSONException;
    }

    private void run(FileOperation operation, int failureMessage) {
        if (Boolean.TRUE.equals(busy.getValue())) return;
        busy.setValue(true);
        FILE_IO.execute(() -> {
            try {
                message.postValue(operation.run());
            } catch (IOException | JSONException | SQLiteException | SecurityException exception) {
                Log.w("CarTrack", "Garage backup operation failed", exception);
                message.postValue(getApplication().getString(failureMessage));
            } finally {
                busy.postValue(false);
            }
        });
    }
}
