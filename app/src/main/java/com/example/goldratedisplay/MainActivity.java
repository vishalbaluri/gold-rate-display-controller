package com.example.goldratedisplay;

//Declares the app’s package.
//Imports standard Android classes and third-party libraries:
//android.* for UI, system services, storage, etc.
//okhttp3.* for HTTP requests.
//pl.droidsonroids.gif.GifImageView for showing animated GIFs.

import android.annotation.SuppressLint;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.RouteInfo;
import android.os.Bundle;

import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.net.InetAddress;

import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import pl.droidsonroids.gif.GifImageView;

// Main Class Declaration
//Inherits from AppCompatActivity, giving it lifecycle methods like onCreate.
public class MainActivity extends AppCompatActivity {

    // Variable Declarations
    //Declares UI elements and data storage keys.
    //
    //editTexts: for rows 1–20.
    //
    //editTextList21to40: for rows 21–40.
    GifImageView gifImageView;
    private TextView textViewStatus;
    private List<EditText> editTexts;
    private List<EditText> editTextList21to40;
    private final String esp32Ip = "192.168.4.1";
    private final String prefsKey = "ESP32_DATA";

    //Configures the HTTP client with 5-second timeouts.
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build();

    //Monitors Wi-Fi connectivity and updates UI when it changes.
    private final BroadcastReceiver wifiReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateWifiStatus();
        }
    };
    // Wi-Fi Status Update Method
    //Checks if the current network's gateway IP matches the ESP32.
    //Updates a status TextView accordingly
    @SuppressLint("SetTextI18n")
    private void updateWifiStatus() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (cm == null) return;

        android.net.Network network = cm.getActiveNetwork();
        if (network == null) {
            runOnUiThread(() -> textViewStatus.setText("Status: Device not connected"));
            return;
        }

        LinkProperties linkProperties = cm.getLinkProperties(network);
        boolean isConnectedToESP32 = false;
        if (linkProperties != null) {
            for (RouteInfo route : linkProperties.getRoutes()) {
                InetAddress gateway = route.getGateway();
                if (gateway != null && esp32Ip.equals(gateway.getHostAddress())) {
                    isConnectedToESP32 = true;
                    break;
                }
            }
        }

        final boolean finalConnected = isConnectedToESP32;
        runOnUiThread(() -> textViewStatus.setText(finalConnected ? "Status: Connected to Device" : "Status: Device not connected"));
    }

    // onCreate Method
    //Entry point when the app starts. Inside:
//
//Handles crashes via UncaughtExceptionHandler.
//
//Registers wifiReceiver.
//
//Initializes buttons and UI elements.
//
//Loads saved data from SharedPreferences.
//
//Handles visibility of rows 1–20 based on saved count.
//
//Sets up button listeners (Send, Clear, Save, Set, etc.).
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) ->
                Log.e("CRASH", "Uncaught exception in thread " + thread.getName(), throwable));

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        registerReceiver(wifiReceiver, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));

        Button buttonSend = findViewById(R.id.buttonSend);
        Button buttonClear = findViewById(R.id.buttonClear);
        textViewStatus = findViewById(R.id.textViewStatus);

        Button buttonWifi = findViewById(R.id.buttonWifi);
        buttonWifi.setOnClickListener(v -> startActivity(new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)));

        Button buttonSettings = findViewById(R.id.buttonSettings);
        buttonSettings.setOnClickListener(v -> showSettingsDialog());

        editTexts = new ArrayList<>();
        int[] editTextIds = { R.id.editText1, R.id.editText2, R.id.editText3, R.id.editText4, R.id.editText5,
                R.id.editText6, R.id.editText7, R.id.editText8, R.id.editText9, R.id.editText10,
                R.id.editText11, R.id.editText12, R.id.editText13, R.id.editText14, R.id.editText15};

        for (int id : editTextIds) {
            EditText editText = findViewById(id);
            editTexts.add(editText);
        }
        {
            for (int i = 0; i < editTexts.size(); i++) {
                EditText editText = editTexts.get(i);
                editText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(5)});
                editText.addTextChangedListener(new TextWatcher() {
                    @Override
                    public void afterTextChanged(Editable s) {
                        String text = s.toString();
                        if (text.length() == 5 && !text.contains(".")) {
                            Toast.makeText(MainActivity.this, "Enter valid values", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                    @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                });
            }
        }


        // === ROWS 21-40 ===
        editTextList21to40 = new ArrayList<>();
        int[] editTextIds21to40 = {
                R.id.editText21, R.id.editText22, R.id.editText23, R.id.editText24, R.id.editText25,
                R.id.editText26, R.id.editText27, R.id.editText28, R.id.editText29, R.id.editText30,
                R.id.editText31, R.id.editText32, R.id.editText33, R.id.editText34, R.id.editText35,
                R.id.editText36, R.id.editText37};

        for (int id : editTextIds21to40) {
            editTextList21to40.add(findViewById(id));
        }

        Button buttonSave = findViewById(R.id.buttonSave);
        buttonSave.setOnClickListener(v -> {
            SharedPreferences.Editor editor = getSharedPreferences("EDIT_TEXT_DATA", MODE_PRIVATE).edit();
            for (int i = 0; i < editTextList21to40.size(); i++) {
                String value = editTextList21to40.get(i).getText().toString().trim();
                editor.putString("text" + (21 + i), value);
            }
            editor.apply();
            Toast.makeText(this, "Data saved!", Toast.LENGTH_SHORT).show();
        });

// === RESTORE SAVED TEXTS ===
        SharedPreferences prefs = getSharedPreferences("EDIT_TEXT_DATA", MODE_PRIVATE);
        for (int i = 0; i < editTextList21to40.size(); i++) {
            String saved = prefs.getString("text" + (21 + i), "");
            editTextList21to40.get(i).setText(saved);
        }

        //Row Management
        //Lets users dynamically control how many of the 20 rows are visible.
        //
        //Saves the visibility setting in SharedPreferences.
        EditText inputNumber = findViewById(R.id.inputNumber);
        Button setButton = findViewById(R.id.setButton);

// Restore saved row count
        int savedCount = prefs.getInt("visible_row_count", 5); // default to 5
        inputNumber.setText(String.valueOf(savedCount));

// Show/hide rows according to saved count
        //Lets users dynamically control how many of the 15 rows are visible.
        //Saves the visibility setting in SharedPreferences.
        //Loop to hide/show rows depending on user input.
        for (int i = 1; i <= 15; i++) {
            @SuppressLint("DiscouragedApi")
            int rowId = getResources().getIdentifier("row" + i, "id", getPackageName());
            LinearLayout row = findViewById(rowId);
            if (row != null) {
                if (i <= savedCount) {
                    row.setVisibility(View.VISIBLE);
                    setChildrenEnabled(row, true);
                } else {
                    row.setVisibility(View.GONE);
                    setChildrenEnabled(row, false);
                }
            }
        }

// Set button logic
        setButton.setOnClickListener(v -> {
            String input = inputNumber.getText().toString().trim();
            if (input.isEmpty()) {
                Toast.makeText(this, "Please enter a number", Toast.LENGTH_SHORT).show();
                return;
            }

            int count;
            try {
                count = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Invalid number entered", Toast.LENGTH_SHORT).show();
                return;
            }

            if (count < 1 || count > 15) {
                Toast.makeText(this, "Please enter a number between 1 and 15", Toast.LENGTH_SHORT).show();
                return;
            }

            for (int i = 1; i <= 15; i++) {
                @SuppressLint("DiscouragedApi")
                int rowId = getResources().getIdentifier("row" + i, "id", getPackageName());
                LinearLayout row = findViewById(rowId);
                if (row != null) {
                    if (i <= count) {
                        row.setVisibility(View.VISIBLE);
                        setChildrenEnabled(row, true);
                    } else {
                        row.setVisibility(View.GONE);
                        setChildrenEnabled(row, false);
                    }
                }
            }

            // Save row count
            SharedPreferences.Editor editor = getSharedPreferences("EDIT_TEXT_DATA", MODE_PRIVATE).edit();
            editor.putInt("visible_row_count", count);
            editor.apply();

            Toast.makeText(this, count + " rows set visible", Toast.LENGTH_SHORT).show();
        });

// === Other Buttons ===
        gifImageView = findViewById(R.id.gifImageView);
        findViewById(R.id.buttonTest).setOnClickListener(v -> sendTestPattern());

        loadSavedData();
        setupSaveButtonWatcher();

        buttonSend.setOnClickListener(v -> sendDataToESP32());
        buttonClear.setOnClickListener(v -> clearDisplay());


    }

    //Enables/disables all child views (e.g., EditTexts) within a given row.
    private void setChildrenEnabled(ViewGroup layout, boolean enabled) {
        for (int i = 0; i < layout.getChildCount(); i++) {
            View child = layout.getChildAt(i);
            child.setEnabled(enabled);
        }
    }

    //Wifi Settings
    //Shows a dialog for the user to enter new SSID/password.
    private void showSettingsDialog() {
        EditText newSsidInput = new EditText(this);
        newSsidInput.setHint("Enter New SSID");

        EditText newPasswordInput = new EditText(this);
        newPasswordInput.setHint("Enter New Password");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);
        layout.addView(newSsidInput);
        layout.addView(newPasswordInput);

        new AlertDialog.Builder(this)
                .setTitle("New Wi-Fi Credentials")
                .setView(layout)
                .setMessage("Please enter new SSID and Password. Click OK to continue.")
                .setPositiveButton("OK", (dialog, which) -> {
                    String newSsid = newSsidInput.getText().toString().trim();
                    String newPassword = newPasswordInput.getText().toString().trim();

                    if (!newSsid.isEmpty() && !newPassword.isEmpty()) {
                        // Step: Show confirmation popup
                        showConfirmPopup(newSsid, newPassword);
                    } else {
                        Toast.makeText(this, "Please enter both SSID and Password", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Show a confirmation dialog before sending
    private void showConfirmPopup(String ssid, String password) {
        String message = "Do you want to update the following Wi-Fi credentials?\n\n"
                + "SSID: " + ssid + "\n"
                + "Password: " + password;

        new AlertDialog.Builder(this)
                .setTitle("Confirm Wi-Fi Update")
                .setMessage(message)
                .setPositiveButton("Confirm", (dialog, which) -> confirmWifiCredentials(ssid, password))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Send SSID and password to ESP32
    private void confirmWifiCredentials(String newssid, String newpassword) {
        String configUrl = "http://" + esp32Ip + "/setwifi?ssid=" + newssid + "&pass=" + newpassword;

        Request configRequest = new Request.Builder().url(configUrl).build();
        client.newCall(configRequest).enqueue(new BaseCallback() {
            @Override
            public void onSuccess(Response response) {
                runOnUiThread(() -> new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Success")
                        .setMessage("Wi-Fi credentials updated successfully.\n\nSSID: " + newssid + "\nPassword: " + newpassword)
                        .setPositiveButton("OK", null)
                        .show());

            }

            @Override
            public void onHttpError(Response response) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Error: " + response.code(), Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onFailureHandled(IOException e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }


    // Send Test Pattern
    //Sends a test command (/test) to the ESP32 and shows a toast.
    private void sendTestPattern() {
        String url = "http://" + esp32Ip + "/test";
        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new BaseCallback() {
            @Override
            public void onSuccess(Response response) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Test pattern sent!", Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onHttpError(Response response) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Test HTTP Error: " + response.code(), Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onFailureHandled(IOException e) {
                Log.e("HTTP", "Timeout or failure: " + e.getMessage(), e);
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Connection error: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    //Send Data to ESP32
    //Sends non-empty values from rows 1–20 to the ESP32 as query parameters.
    private void sendDataToESP32() {
        List<String> dataList = new ArrayList<>();
        String topValue = editTexts.get(0).getText().toString().trim();
        if (!topValue.isEmpty()) {
            dataList.add("top=" + topValue);
        }
        for (int i = 1; i < editTexts.size(); i++) {
            String value = editTexts.get(i).getText().toString().trim();
            if (!value.isEmpty()) {
                dataList.add("v" + i + "=" + value);
            }
        }
        if (dataList.isEmpty()) {
            Toast.makeText(this, "Enter at least one value", Toast.LENGTH_SHORT).show();
            return;
        }

        String url = "http://" + esp32Ip + "/update?" + String.join("&", dataList);
        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new BaseCallback() {
            @Override
            public void onSuccess(Response response) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Data sent and saved!", Toast.LENGTH_SHORT).show();
                    saveData();
                });
            }

            @Override
            public void onHttpError(Response response) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "HTTP Error: " + response.code(), Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onFailureHandled(IOException e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Failed to send: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }

    // Clear Display
    //Clears all EditTexts and instructs the ESP32 to clear its display (/clear).
    private void clearDisplay() {
        for (EditText et : editTexts) et.setText("");

        String url = "http://" + esp32Ip + "/clear";
        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new BaseCallback() {
            @Override
            public void onSuccess(Response response) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Display cleared, loading saved data...", Toast.LENGTH_LONG).show();
                    loadSavedData();
                });
            }

            @Override
            public void onHttpError(Response response) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Clear HTTP Error: " + response.code(), Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onFailureHandled(IOException e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Clear failed: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }


    private void setupSaveButtonWatcher() {
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {}
        };
        for (EditText editText : editTexts) {
            editText.addTextChangedListener(watcher);
        }
    }
    // Persistent Data Handling
    //save data
    private void saveData() {
        getSharedPreferences(prefsKey, MODE_PRIVATE).edit().clear().apply();
        for (int i = 0; i < editTexts.size(); i++) {
            String value = editTexts.get(i).getText().toString().trim();
            if (!value.isEmpty()) {
                getSharedPreferences(prefsKey, MODE_PRIVATE)
                        .edit().putString("v" + (i + 1), value).apply();
            }
        }
    }
    //load save data in textboxes
    private void loadSavedData() {
        for (int i = 0; i < editTexts.size(); i++) {
            String value = getSharedPreferences(prefsKey, MODE_PRIVATE)
                    .getString("v" + (i + 1), "");
            editTexts.get(i).setText(value);
        }
    }
    // Lifecycle Cleanup
    //Unregisters the Wi-Fi status listener when the activity is destroyed
    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(wifiReceiver);
    }

    //HTTP Callback Handling
    //Abstracts common OkHttp callback behavior:
    //onSuccess(): override to handle success.
    //onHttpError(): when server responds with error.
    //onFailureHandled(): when request fails to reach the server.
    public abstract static class BaseCallback implements Callback {
        @Override
        public void onFailure(@NonNull Call call, @NonNull IOException e) {
            Log.e("HTTP", "Request failed: " + e.getLocalizedMessage(), e);
            onFailureHandled(e);
        }

        @Override
        public void onResponse(@NonNull Call call, Response response) {
            if (!response.isSuccessful()) {
                onHttpError(response);
            } else {
                onSuccess(response);
            }
        }

        public abstract void onSuccess(Response response);
        public void onFailureHandled(IOException e) {}
        public void onHttpError(Response response) {}
    }
}
