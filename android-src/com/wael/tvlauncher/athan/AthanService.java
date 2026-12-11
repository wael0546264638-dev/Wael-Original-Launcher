package com.wael.tvlauncher.athan;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

public class AthanService extends Service {
    public static final String CHANNEL_ID = "athan_overlay_channel";
    public static final String ACTION_START = "com.wael.tvlauncher.athan.START";
    public static final String ACTION_STOP = "com.wael.tvlauncher.athan.STOP";
    public static final String EXTRA_PRAYER = "prayer";
    public static final String EXTRA_REMINDER_MIN = "reminder_min";
    public static final String EXTRA_SHORT = "short_mode";

    private WindowManager windowManager;
    private View overlayView;
    private AudioManager audioManager;
    private android.os.PowerManager.WakeLock wakeLock;
    private int savedVolume = -1;
    private int savedRingerMode = -1;

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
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
            stopSelf();
            return START_NOT_STICKY;
        }
        String prayer = intent != null ? intent.getStringExtra(EXTRA_PRAYER) : null;
        int reminder = intent != null ? intent.getIntExtra(EXTRA_REMINDER_MIN, 0) : 0;
        boolean shortMode = intent != null && intent.getBooleanExtra(EXTRA_SHORT, false);
        startForeground(1, buildNotification(prayer));
        if (wakeLock != null && !wakeLock.isHeld()) {
            try { wakeLock.acquire(10 * 60 * 1000L); } catch (Throwable t) { }
        }
        if (canDrawOverlays()) {
            showOverlay(prayer, reminder);
        }
        duckVolume();
        if (shortMode) {
            overlayView.postDelayed(this::stopSelf, 30000L);
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (wakeLock != null && wakeLock.isHeld()) {
            try { wakeLock.release(); } catch (Throwable t) { }
        }
        hideOverlay();
        restoreVolume();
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
        Notification.Builder b = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_dialog_info)
         .setContentTitle("الأذان")
         .setContentText(prayer != null ? prayer : "حان وقت الأذان")
         .setOngoing(true)
         .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف", pi);
        return b.build();
    }

    private boolean canDrawOverlays() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(this);
        }
        return true;
    }

    private void showOverlay(String prayer, int reminder) {
        if (overlayView != null) return;
        try {
            int type = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_SYSTEM_ALERT;
            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                    PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            params.y = 40;
            TextView tv = new TextView(this);
            tv.setText((prayer != null ? prayer : "الأذان") + " — حان وقت الصلاة");
            tv.setTextSize(20f);
            tv.setTextColor(0xFFFFFFFF);
            tv.setPadding(40, 20, 40, 20);
            tv.setBackgroundColor(0xCC000000);
            tv.setClickable(true);
            tv.setFocusable(true);
            tv.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { stopSelf(); }
            });
            tv.setOnKeyListener(new View.OnKeyListener() {
                @Override public boolean onKey(View v, int keyCode, android.view.KeyEvent event) {
                    if (event.getAction() == android.view.KeyEvent.ACTION_DOWN &&
                        (keyCode == android.view.KeyEvent.KEYCODE_ENTER ||
                         keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER)) {
                        stopSelf();
                        return true;
                    }
                    return false;
                }
            });
            overlayView = tv;
            windowManager.addView(overlayView, params);
            // auto-hide after 12s
            overlayView.postDelayed(this::hideOverlay, 12000L);
        } catch (Throwable t) {
            overlayView = null;
        }
    }

    private void hideOverlay() {
        if (overlayView != null) {
            try { windowManager.removeView(overlayView); } catch (Throwable t) { }
            overlayView = null;
        }
    }

    private void duckVolume() {
        try {
            savedVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
            savedRingerMode = audioManager.getRingerMode();
            int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, Math.max(1, max / 4), 0);
        } catch (Throwable t) { }
    }

    private void restoreVolume() {
        try {
            if (savedVolume >= 0) {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, savedVolume, 0);
            }
            if (savedRingerMode >= 0) {
                audioManager.setRingerMode(savedRingerMode);
            }
        } catch (Throwable t) { }
    }
}
