package com.wael.tvlauncher.setup;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/**
 * Foreground Service hosting PhonePair so users can submit the 6-digit Wireless ADB
 * pairing code from a phone browser without timing out while switching TV settings screens.
 */
public class PairService extends Service {

    public static final String ACTION_START = "com.wael.tvlauncher.PAIR_START";
    public static final String ACTION_STOP = "com.wael.tvlauncher.PAIR_STOP";
    public static final String ACTION_PAIR_RECEIVED = "com.wael.tvlauncher.PAIR_RECEIVED";
    public static final String EXTRA_CODE = "code";
    public static final String EXTRA_PORT = "port";
    public static final String EXTRA_HOST = "host";

    private static final String CHANNEL_ID = "mihwar_pair";
    private static final int NOTIF_ID = 4103;

    private PhonePair server;
    private static volatile String activeUrl = "";

    public static String getActiveUrl() {
        return activeUrl;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopServer();
            stopSelf();
            return START_NOT_STICKY;
        }
        startForegroundCompat();
        ensureServer();
        return START_NOT_STICKY;
    }

    private void ensureServer() {
        if (server != null) return;
        try {
            server = new PhonePair(0, (code, pairPort, host) -> {
                Intent b = new Intent(ACTION_PAIR_RECEIVED);
                b.setPackage(getPackageName());
                b.putExtra(EXTRA_CODE, code);
                b.putExtra(EXTRA_PORT, pairPort);
                b.putExtra(EXTRA_HOST, host);
                sendBroadcast(b);
            });
            server.start();
            activeUrl = "http://" + QrCode.localWifiIpv4(this) + ":" + server.getPort() + "/";
        } catch (Exception ignored) {
            activeUrl = "";
        }
    }

    private void stopServer() {
        activeUrl = "";
        if (server != null) {
            server.stop();
            server = null;
        }
    }

    private void startForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(new NotificationChannel(
                        CHANNEL_ID, "الربط اللاسلكي", NotificationManager.IMPORTANCE_LOW));
            }
            Notification n = new Notification.Builder(this, CHANNEL_ID)
                    .setContentTitle("معالج ربط مِحور TV")
                    .setContentText("جاهز لاستقبال رمز الإقران من الهاتف")
                    .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                    .build();
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
                } else {
                    startForeground(NOTIF_ID, n);
                }
            } catch (Throwable ignored) {
                try {
                    startForeground(NOTIF_ID, n);
                } catch (Throwable ignored2) {
                }
            }
        }
    }

    @Override
    public void onDestroy() {
        stopServer();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
