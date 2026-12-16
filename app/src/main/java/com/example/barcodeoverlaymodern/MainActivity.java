package com.example.barcodeoverlaymodern;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "BarcodePrefs";
    private static final String KEY_PASSWORD = "admin_password";
    private static final String KEY_BARCODE = "barcode_value";
    private static final String KEY_ENABLED = "overlay_enabled";

    private Button btnPermission;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        final SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        btnPermission = findViewById(R.id.btnPermission);
        final EditText etPassword = findViewById(R.id.etPassword);
        final EditText etBarcodeValue = findViewById(R.id.etBarcodeValue);
        final EditText etNewPassword = findViewById(R.id.etNewPassword);
        Button btnSaveStart = findViewById(R.id.btnSaveStart);
        Button btnStop = findViewById(R.id.btnStop);

        etBarcodeValue.setText(prefs.getString(KEY_BARCODE, "1234567890"));

        btnPermission.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())
                );
                startActivity(intent);
            }
        });

        btnSaveStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!Settings.canDrawOverlays(MainActivity.this)) {
                    Toast.makeText(MainActivity.this, "Attiva prima il permesso 'Mostra sopra altre app'", Toast.LENGTH_LONG).show();
                    return;
                }

                String savedPass = prefs.getString(KEY_PASSWORD, "1234");
                String enteredPass = etPassword.getText().toString();

                if (!savedPass.equals(enteredPass)) {
                    Toast.makeText(MainActivity.this, "Password errata", Toast.LENGTH_SHORT).show();
                    return;
                }

                String newCode = etBarcodeValue.getText().toString().trim();
                if (newCode.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Inserisci un codice valido", Toast.LENGTH_SHORT).show();
                    return;
                }

                SharedPreferences.Editor editor = prefs.edit();
                editor.putString(KEY_BARCODE, newCode);
                editor.putBoolean(KEY_ENABLED, true);

                String newPass = etNewPassword.getText().toString().trim();
                if (!newPass.isEmpty()) {
                    editor.putString(KEY_PASSWORD, newPass);
                    etNewPassword.setText("");
                }
                editor.apply();

                etPassword.setText("");
                startForegroundService(new Intent(MainActivity.this, OverlayService.class));
                Toast.makeText(MainActivity.this, "Codice aggiornato e avviato", Toast.LENGTH_SHORT).show();
            }
        });

        btnStop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String savedPass = prefs.getString(KEY_PASSWORD, "1234");
                String enteredPass = etPassword.getText().toString();

                if (!savedPass.equals(enteredPass)) {
                    Toast.makeText(MainActivity.this, "Password errata", Toast.LENGTH_SHORT).show();
                    return;
                }

                prefs.edit().putBoolean(KEY_ENABLED, false).apply();

                etPassword.setText("");
                stopService(new Intent(MainActivity.this, OverlayService.class));
                Toast.makeText(MainActivity.this, "Overlay nascosto", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Settings.canDrawOverlays(this)) {
            btnPermission.setText("Permesso 'Mostra sopra altre app' ATTIVO");
            btnPermission.setEnabled(false);
        } else {
            btnPermission.setText("1. Concedi Permesso 'Mostra sopra altre app'");
            btnPermission.setEnabled(true);
        }
    }
}
