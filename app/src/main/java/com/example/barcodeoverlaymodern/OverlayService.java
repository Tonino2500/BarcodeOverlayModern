package com.example.barcodeoverlaymodern;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class OverlayService extends Service {

    private static final String CHANNEL_ID = "barcode_overlay_channel";
    private WindowManager windowManager;
    private LinearLayout containerView;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startForegroundNotification();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForegroundNotification();
        if (Settings.canDrawOverlays(this)) {
            try {
                showOrUpdateOverlay();
            } catch (Exception ignored) {
            }
        }
        return START_STICKY;
    }

    private void startForegroundNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Barcode Overlay Attivo",
                    NotificationManager.IMPORTANCE_MIN
            );
            nm.createNotificationChannel(channel);
        }

        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("Barcode Overlay")
                .setContentText("Codice a barre attivo in primo piano")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, notification);
        }
    }

    private void showOrUpdateOverlay() {
        removeOverlay();

        SharedPreferences prefs = getSharedPreferences("BarcodePrefs", MODE_PRIVATE);
        String barcodeText = prefs.getString("barcode_value", "1234567890");

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (windowManager == null) {
            return;
        }

        DisplayMetrics metrics = getResources().getDisplayMetrics();

        // Altezza esatta di 5 mm in pixel dello schermo
        int heightPx = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_MM, 5f, metrics));
        if (heightPx < 4) {
            heightPx = 4;
        }

        int screenWidth = metrics.widthPixels;
        int leftPaddingPx = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_MM, 2f, metrics));
        int barcodeTargetWidth = (int) (screenWidth * 0.65f);

        containerView = new LinearLayout(this);
        containerView.setOrientation(LinearLayout.HORIZONTAL);
        containerView.setBackgroundColor(Color.WHITE);
        containerView.setGravity(Gravity.CENTER_VERTICAL);
        containerView.setPadding(leftPaddingPx, 0, leftPaddingPx, 0);

        // Testo in chiaro sulla sinistra
        TextView tvClearText = new TextView(this);
        tvClearText.setText(barcodeText);
        tvClearText.setTextColor(Color.BLACK);
        tvClearText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvClearText.setSingleLine(true);
        tvClearText.setEllipsize(TextUtils.TruncateAt.END);
        tvClearText.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);

        float textPx = Math.max(8f, heightPx * 0.65f);
        tvClearText.setTextSize(TypedValue.COMPLEX_UNIT_PX, textPx);

        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0,
                heightPx,
                1.0f
        );
        containerView.addView(tvClearText, textParams);

        // Codice a barre lineare accanto al testo
        ImageView imageView = new ImageView(this);
        Bitmap bmp = Code128Generator.encode(barcodeText, barcodeTargetWidth, heightPx);
        imageView.setImageBitmap(bmp);
        imageView.setScaleType(ImageView.ScaleType.FIT_END);

        LinearLayout.LayoutParams imgParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                heightPx
        );
        containerView.addView(imageView, imgParams);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                heightPx,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.OPAQUE
        );

        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.x = 0;
        params.y = 0;

        windowManager.addView(containerView, params);
    }

    private void removeOverlay() {
        if (windowManager != null && containerView != null) {
            try {
                windowManager.removeView(containerView);
            } catch (Exception ignored) {
            }
            containerView = null;
        }
    }

    @Override
    public void onDestroy() {
        removeOverlay();
        super.onDestroy();
    }
}
