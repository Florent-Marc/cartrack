package com.example.myapplication.update;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.myapplication.BuildConfig;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import javax.net.ssl.HttpsURLConnection;

public class UpdateViewModel extends ViewModel {
    private static final String LATEST_RELEASE =
            "https://api.github.com/repos/Florent-Marc/cartrack/releases/latest";
    private static final int MAX_RESPONSE_CHARS = 1_000_000;
    private final MutableLiveData<String> availableVersion = new MutableLiveData<>();

    public UpdateViewModel() {
        new Thread(() -> {
            String tag = checkForUpdate();
            if (tag != null) availableVersion.postValue(tag);
        }, "cartrack-update-check").start();
    }

    public LiveData<String> getAvailableVersion() {
        return availableVersion;
    }

    public void markOffered() {
        availableVersion.setValue(null);
    }

    private String checkForUpdate() {
        HttpsURLConnection connection = null;
        try {
            connection = (HttpsURLConnection) new URL(LATEST_RELEASE).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            if (connection.getResponseCode() != HttpsURLConnection.HTTP_OK) return null;

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder body = new StringBuilder();
                char[] buffer = new char[4096];
                int count;
                while ((count = reader.read(buffer)) != -1) {
                    if (body.length() + count > MAX_RESPONSE_CHARS) return null;
                    body.append(buffer, 0, count);
                }

                JSONObject release = new JSONObject(body.toString());
                String tag = release.optString("tag_name");
                if (!release.optBoolean("draft") && !release.optBoolean("prerelease")
                        && ReleaseVersion.isNewer(tag, BuildConfig.VERSION_NAME)
                        && hasApk(release.optJSONArray("assets"))) {
                    return tag;
                }
            }
        } catch (IOException | JSONException ignored) {
            // Le réseau et les mises à jour sont facultatifs.
        } finally {
            if (connection != null) connection.disconnect();
        }
        return null;
    }

    private boolean hasApk(JSONArray assets) {
        if (assets == null) return false;
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset != null && "uploaded".equals(asset.optString("state"))
                    && asset.optLong("size") > 0
                    && asset.optString("name").toLowerCase(Locale.ROOT).endsWith(".apk")) {
                return true;
            }
        }
        return false;
    }
}
