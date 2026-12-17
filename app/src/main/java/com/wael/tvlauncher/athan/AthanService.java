package com.wael.tvlauncher.athan;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import androidx.core.content.res.ResourcesCompat;
import com.wael.tvlauncher.R;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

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
    // When true, stopping the service also stops the adhan audio (user pressed OK/Back
    // or the notification's stop button). Auto-timeout only closes the overlay.
    private boolean stopAudioOnDestroy = false;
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
                overlayView.postDelayed(() -> { stopAudioOnDestroy = false; stopSelf(); }, 30000L);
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
            // Stop the web adhan audio (and any native adhan audio) as well.
            try {
                android.content.Intent stopAudio = new android.content.Intent(this, com.wael.tvlauncher.athan.AdhanAudioService.class);
                stopAudio.setAction("STOP");
                startService(stopAudio);
            } catch (Throwable t) { }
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
            params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            params.y = dp(48);
            params.setTitle("AthanOverlay");

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(dp(34), dp(22), dp(34), dp(18));
            card.setMinimumWidth(dp(340));
            card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            GradientDrawable bg = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[] { 0xFF16223A, 0xFF0A1120 });
            bg.setCornerRadius(dp(26));
            bg.setStroke(dp(3), 0xFFD4AF37);
            card.setBackground(bg);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                card.setElevation(dp(14));
            }

            TextView ornament = new TextView(this);
            ornament.setText("۞");
            ornament.setTextSize(22f);
            ornament.setTextColor(0xFFD4AF37);
            ornament.setGravity(Gravity.CENTER);
            card.addView(ornament);

            TextView label = new TextView(this);
            label.setText("حان الآن وقت الصلاة");
            label.setTextSize(14.5f);
            label.setTextColor(0xFFD4AF37);
            label.setLetterSpacing(0.06f);
            label.setGravity(Gravity.CENTER);
            card.addView(label);

            View divider = new View(this);
            LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(dp(54), dp(2));
            dividerParams.topMargin = dp(8);
            divider.setLayoutParams(dividerParams);
            divider.setBackgroundColor(0x66D4AF37);
            card.addView(divider);

            TextView name = new TextView(this);
            name.setText(prayerArabic(prayer));
            name.setTextSize(30f);
            name.setTextColor(0xFFFFFFFF);
            Typeface amiriQuran = null;
            try { amiriQuran = ResourcesCompat.getFont(this, R.font.amiri_quran_400); } catch (Throwable t) { amiriQuran = null; }
            name.setTypeface(amiriQuran != null ? amiriQuran : Typeface.create("sans-serif-medium", Typeface.BOLD));
            name.setGravity(Gravity.CENTER);
            name.setPadding(0, dp(4), 0, dp(2));
            card.addView(name);

            if (!TextUtils.isEmpty(time)) {
                TextView timeView = new TextView(this);
                timeView.setText(time);
                timeView.setTextSize(17f);
                timeView.setTextColor(0xFFE8EDF3);
                timeView.setGravity(Gravity.CENTER);
                card.addView(timeView);
            }
            if (!TextUtils.isEmpty(city)) {
                TextView cityView = new TextView(this);
                cityView.setText(city);
                cityView.setTextSize(13f);
                cityView.setTextColor(0xFF9FB0C3);
                cityView.setGravity(Gravity.CENTER);
                cityView.setPadding(0, dp(3), 0, 0);
                card.addView(cityView);
            }

            // Audio wave (simple animated bars)
            LinearLayout wave = new LinearLayout(this);
            wave.setOrientation(LinearLayout.HORIZONTAL);
            wave.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams waveParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            waveParams.topMargin = dp(10);
            wave.setLayoutParams(waveParams);
            int barCount = 9;
            View[] bars = new View[barCount];
            for (int i = 0; i < barCount; i++) {
                View bar = new View(this);
                LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(4), dp(18));
                bp.setMargins(dp(3), 0, dp(3), 0);
                bar.setLayoutParams(bp);
                GradientDrawable bd = new GradientDrawable();
                bd.setColor(0xFFD4AF37);
                bd.setCornerRadius(dp(2));
                bar.setBackground(bd);
                wave.addView(bar);
                bars[i] = bar;
            }
            card.addView(wave);
            // animate bars
            for (int i = 0; i < barCount; i++) {
                final View b = bars[i];
                android.animation.ObjectAnimator anim = android.animation.ObjectAnimator.ofFloat(b, "scaleY", 0.3f, 1.4f, 0.3f);
                anim.setDuration(900);
                anim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
                anim.setStartDelay(i * 90L);
                anim.start();
            }

            TextView hint = new TextView(this);
            hint.setText("OK للإغلاق");
            hint.setTextSize(11.5f);
            hint.setTextColor(0xFF0B1220);
            hint.setGravity(Gravity.CENTER);
            GradientDrawable pill = new GradientDrawable();
            pill.setColor(0xFFD4AF37);
            pill.setCornerRadius(dp(20));
            hint.setBackground(pill);
            hint.setPadding(dp(14), dp(5), dp(14), dp(5));
            LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            hintParams.topMargin = dp(14);
            hint.setLayoutParams(hintParams);
            card.addView(hint);

            card.setClickable(true);
            card.setFocusable(true);
            card.setFocusableInTouchMode(true);
            card.setOnClickListener(v -> { stopAudioOnDestroy = true; stopSelf(); });
            card.setOnKeyListener((v, keyCode, event) -> {
                if (event.getAction() == KeyEvent.ACTION_DOWN &&
                        (keyCode == KeyEvent.KEYCODE_ENTER ||
                         keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                         keyCode == KeyEvent.KEYCODE_BACK)) {
                    stopAudioOnDestroy = true;
                    stopSelf();
                    return true;
                }
                return false;
            });

            overlayView = card;
            windowManager.addView(overlayView, params);
            card.setAlpha(0f);
            card.animate().alpha(1f).setDuration(220).start();
            card.requestFocus();
            card.postDelayed(() -> { stopAudioOnDestroy = false; stopSelf(); }, OVERLAY_MS);
        } catch (Throwable t) {
            overlayView = null;
            stopAudioOnDestroy = false;
            stopSelf();
        }
    }

    private void hideOverlay() {
        if (overlayView != null) {
            try { windowManager.removeView(overlayView); } catch (Throwable t) { }
            overlayView = null;
        }
    }
}
