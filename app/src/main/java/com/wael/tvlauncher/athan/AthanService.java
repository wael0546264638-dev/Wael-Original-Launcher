package com.wael.tvlauncher.athan;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;

import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;

public class AthanService extends Service {
    public static final String CHANNEL_ID = "athan_overlay_channel";
    public static final String ACTION_START = "com.wael.tvlauncher.athan.START";
    public static final String ACTION_STOP = "com.wael.tvlauncher.athan.STOP";
    public static final String EXTRA_PRAYER = "prayer";
    public static final String EXTRA_TIME = "time";
    public static final String EXTRA_CITY = "city";
    public static final String EXTRA_REMINDER_MIN = "reminder_min";
    public static final String EXTRA_SHORT = "short_mode";
    public static final String EXTRA_TEST = "test_mode";

    private static final long OVERLAY_MS = 20000L;

    private WindowManager windowManager;
    private View overlayView;
    private android.os.PowerManager.WakeLock wakeLock;
    private final java.util.List<android.animation.ObjectAnimator> barAnimators = new java.util.ArrayList<>();
    private Runnable autoHideRunnable;
    private Runnable shortStopRunnable;
    // When true, stopping the service also stops the adhan audio (user pressed OK/Back
    // or the notification's stop button). Auto-timeout only closes the overlay.
    private boolean stopAudioOnDestroy = false;
    private String currentPrayer = null;
    private boolean currentIsReminder = false;
    private boolean currentIsTest = false;
    public static Runnable onStopCallback = null;

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        try {
            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                wakeLock = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "wael:athan");
                wakeLock.setReferenceCounted(false);
            }
        } catch (Throwable t) { wakeLock = null; }
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopAudioOnDestroy = true;
            stopSelf();
            return START_NOT_STICKY;
        }
        String prayer = intent != null ? intent.getStringExtra(EXTRA_PRAYER) : null;
        String time = intent != null ? intent.getStringExtra(EXTRA_TIME) : null;
        String city = intent != null ? intent.getStringExtra(EXTRA_CITY) : null;
        int reminder = intent != null ? intent.getIntExtra(EXTRA_REMINDER_MIN, 0) : 0;
        boolean shortMode = intent != null && intent.getBooleanExtra(EXTRA_SHORT, false);
        currentPrayer = prayer;
        currentIsReminder = reminder > 0;
        currentIsTest = intent != null && intent.getBooleanExtra(EXTRA_TEST, false);
        startForeground(1, buildNotification(prayer));
        if (wakeLock != null && !wakeLock.isHeld()) {
            try { wakeLock.acquire(10 * 60 * 1000L); } catch (Throwable t) { }
        }
        if (canDrawOverlays()) {
            showOverlay(prayer, time, city, reminder);
        }
        // The adhan itself plays through the media stream, so do not lower the
        // volume here: ducking made the adhan quiet or inaudible.
        if (shortMode) {
            if (overlayView != null) {
                if (shortStopRunnable != null) {
                    overlayView.removeCallbacks(shortStopRunnable);
                }
                shortStopRunnable = () -> { stopAudioOnDestroy = false; stopSelf(); };
                overlayView.postDelayed(shortStopRunnable, 30000L);
            } else {
                stopAudioOnDestroy = false;
                stopSelf();
            }
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (wakeLock != null && wakeLock.isHeld()) {
            try { wakeLock.release(); } catch (Throwable t) { }
        }
        hideOverlay();
        if (stopAudioOnDestroy) {
            // Stop the adhan audio immediately with the visual notification.
            try {
                AdhanAudioService.stop(this);
            } catch (Throwable t) { }
            if (!currentIsReminder && !currentIsTest && currentPrayer != null) {
                try { AdhanGuard.INSTANCE.markDone(this, currentPrayer); } catch (Throwable t) { }
            }
            if (onStopCallback != null) {
                try { onStopCallback.run(); } catch (Throwable t) { }
            }
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "الأذان", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("إشعار الأذان");
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification(String prayer) {
        Intent stop = new Intent(this, AthanService.class);
        stop.setAction(ACTION_STOP);
        PendingIntent pi = PendingIntent.getService(this, 0, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String name = prayerArabic(prayer);
        String body = "حان الآن وقت صلاة " + name + " — حيّ على الصلاة";
        Notification.Builder b = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
         .setContentTitle("الأذان · " + name)
         .setContentText(body)
         .setTicker(body)
         .setColor(0xFFD4AF37)
         .setAutoCancel(false)
         .setOngoing(true)
         .setCategory(Notification.CATEGORY_ALARM)
         .setVisibility(Notification.VISIBILITY_PUBLIC)
         .setWhen(System.currentTimeMillis())
         .setShowWhen(true)
         .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف", pi);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            Notification.BigTextStyle style = new Notification.BigTextStyle();
            style.setBigContentTitle("الأذان · " + name);
            style.bigText(body);
            b.setStyle(style);
        }
        return b.build();
    }

    private boolean canDrawOverlays() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(this);
        }
        return true;
    }

    private static String prayerArabic(String prayer) {
        if (prayer == null || prayer.trim().isEmpty()) return "الأذان";
        switch (prayer.trim().toLowerCase()) {
            case "fajr": return "الفجر";
            case "sunrise": return "الشروق";
            case "dhuhr":
            case "zuhr": return "الظهر";
            case "asr": return "العصر";
            case "maghrib": return "المغرب";
            case "isha": return "العشاء";
            default: return prayer;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showOverlay(String prayer, String time, String city, int reminder) {
        if (overlayView != null) return;
        try {
            boolean isReminder = reminder > 0;
            int accentColor = com.wael.tvlauncher.shared.SettingsStore.INSTANCE.resolveAccentColor(this);
            String styleId = isReminder
                    ? OverlayDesignBuilder.getSelectedReminderStyle(this)
                    : OverlayDesignBuilder.getSelectedAdhanStyle(this);

            int type = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_SYSTEM_ALERT;
            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    type,
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                    PixelFormat.TRANSLUCENT);
            params.gravity = isReminder
                    ? OverlayDesignBuilder.windowGravityForReminder(styleId)
                    : OverlayDesignBuilder.windowGravityForAdhan(styleId);
            params.y = dp(isReminder
                    ? OverlayDesignBuilder.windowTopOffsetDpForReminder(styleId)
                    : OverlayDesignBuilder.windowTopOffsetDpForAdhan(styleId));
            if (isReminder && "side-card".equals(styleId)) {
                params.x = dp(24);
            }
            params.setTitle("AthanOverlay");

            barAnimators.clear();
            View card;
            if (isReminder) {
                String arabicName = OverlayDesignBuilder.prayerArabic(prayer);
                String meta = (!TextUtils.isEmpty(time) ? time : "")
                        + ((!TextUtils.isEmpty(time) && !TextUtils.isEmpty(city)) ? " · " : "")
                        + (!TextUtils.isEmpty(city) ? city : "");
                card = OverlayDesignBuilder.buildReminderCard(
                        this,
                        styleId,
                        "تذكير قبل الصلاة",
                        "تبقى " + reminder + " د على صلاة " + arabicName,
                        meta.isEmpty() ? null : meta,
                        accentColor);
            } else {
                card = OverlayDesignBuilder.buildAdhanCard(
                        this,
                        styleId,
                        prayer,
                        time,
                        city,
                        accentColor,
                        barAnimators);
            }

            card.setSoundEffectsEnabled(false);
            card.setClickable(!isReminder);
            card.setFocusable(true);
            card.setFocusableInTouchMode(true);
            if (!isReminder) {
                card.setOnClickListener(v -> { stopAudioOnDestroy = true; stopSelf(); });
            }
            card.setOnKeyListener((v, keyCode, event) -> {
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    if (isReminder && (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_ESCAPE)) {
                        stopAudioOnDestroy = false;
                        stopSelf();
                        return true;
                    }
                    if (!isReminder && (keyCode == KeyEvent.KEYCODE_ENTER ||
                            keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                            keyCode == KeyEvent.KEYCODE_BACK ||
                            keyCode == KeyEvent.KEYCODE_ESCAPE)) {
                        stopAudioOnDestroy = true;
                        stopSelf();
                        return true;
                    }
                }
                return false;
            });

            overlayView = card;
            windowManager.addView(overlayView, params);
            card.setAlpha(0f);
            card.animate().alpha(1f).setDuration(220).start();
            card.requestFocus();
            autoHideRunnable = () -> { stopAudioOnDestroy = false; stopSelf(); };
            card.postDelayed(autoHideRunnable, isReminder ? 9000L : OVERLAY_MS);
        } catch (Throwable t) {
            overlayView = null;
            stopAudioOnDestroy = false;
            stopSelf();
        }
    }

    private void hideOverlay() {
        for (android.animation.ObjectAnimator a : barAnimators) {
            try { a.cancel(); } catch (Throwable t) { }
        }
        barAnimators.clear();
        if (overlayView != null) {
            try {
                if (autoHideRunnable != null) overlayView.removeCallbacks(autoHideRunnable);
                if (shortStopRunnable != null) overlayView.removeCallbacks(shortStopRunnable);
                overlayView.animate().cancel();
                windowManager.removeView(overlayView);
            } catch (Throwable t) { }
            overlayView = null;
        }
        autoHideRunnable = null;
        shortStopRunnable = null;
    }
}
