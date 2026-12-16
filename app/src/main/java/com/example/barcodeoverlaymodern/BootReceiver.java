package com.example.barcodeoverlaymodern;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }

        Context appContext = context.getApplicationContext();
        SharedPreferences prefs = appContext.getSharedPreferences("BarcodePrefs", Context.MODE_PRIVATE);
        boolean overlayEnabled = prefs.getBoolean("overlay_enabled", false);

        if (overlayEnabled && Settings.canDrawOverlays(appContext)) {
            appContext.startForegroundService(new Intent(appContext, OverlayService.class));
        }
    }
}
