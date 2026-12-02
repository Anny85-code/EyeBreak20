
package com.annyudo.eyebreak20;

import android.app.AppOpsManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MonitorService extends Service {
    private static final String CHANNEL = "eyebreak_monitor";
    private static final long INTERVAL_MS = 5000L;
    private static final long USE_LIMIT_MS = 20L * 60L * 1000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long activeMs = 0;
    private boolean breakShowing = false;
    private long breakStartedAt = 0;

    private WindowManager windowManager;
    private android.view.View overlayView;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!breakShowing && isPhoneInUse()) {
                activeMs += INTERVAL_MS;
                if (activeMs >= USE_LIMIT_MS) {
                    showBreakOverlay();
                }
            }
            handler.postDelayed(this, INTERVAL_MS);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();

        Notification notification = new Notification.Builder(this, CHANNEL)
                .setContentTitle("EyeBreak20 is active")
                .setContentText("Monitoring active phone use for your next eye break.")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setOngoing(true)
                .build();

        startForeground(20, notification);

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        handler.postDelayed(tick, INTERVAL_MS);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL,
                    "EyeBreak20 monitoring",
                    NotificationManager.IMPORTANCE_LOW
            );

            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE))
                    .createNotificationChannel(channel);
        }
    }

    private boolean isPhoneInUse() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm == null || !pm.isInteractive()) return false;

        AppOpsManager ops =
                (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);

        int mode = ops.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                getPackageName()
        );

        if (mode != AppOpsManager.MODE_ALLOWED) return false;

        UsageStatsManager usm =
                (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);

        long now = System.currentTimeMillis();
        UsageEvents events = usm.queryEvents(now - 60000, now);
        UsageEvents.Event event = new UsageEvents.Event();

        long latest = 0;
        boolean foreground = false;

        while (events != null && events.hasNextEvent()) {
            events.getNextEvent(event);
            int type = event.getEventType();

            if (type == UsageEvents.Event.ACTIVITY_RESUMED
                    || type == UsageEvents.Event.ACTIVITY_PAUSED
                    || type == UsageEvents.Event.MOVE_TO_FOREGROUND
                    || type == UsageEvents.Event.MOVE_TO_BACKGROUND) {

                if (event.getTimeStamp() >= latest) {
                    latest = event.getTimeStamp();

                    boolean resumed =
                            type == UsageEvents.Event.ACTIVITY_RESUMED
                            || type == UsageEvents.Event.MOVE_TO_FOREGROUND;

                    foreground = resumed
                            && !getPackageName().equals(event.getPackageName());
                }
            }
        }

        return foreground;
    }

    private void showBreakOverlay() {
        if (breakShowing || !Settings.canDrawOverlays(this)) return;

        breakShowing = true;
        breakStartedAt = System.currentTimeMillis();
        activeMs = 0;

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(44, 44, 44, 44);
        panel.setBackgroundColor(0xFF102A43);

        TextView heading = new TextView(this);
        heading.setText("Time to rest your eyes");
        heading.setTextColor(0xFFFFFFFF);
        heading.setTextSize(28);
        heading.setGravity(Gravity.CENTER);
        panel.addView(heading);

        TextView message = new TextView(this);
        message.setText("Look at something 20 feet away. Let your eyes relax.");
        message.setTextColor(0xFFE0F2FE);
        message.setTextSize(18);
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, 24, 0, 24);
        panel.addView(message);

        TextView counter = new TextView(this);
        counter.setTextColor(0xFFFFFFFF);
        counter.setTextSize(54);
        counter.setGravity(Gravity.CENTER);
        panel.addView(counter);

        Button done = new Button(this);
        done.setText("Finish break");
        done.setEnabled(false);
        panel.addView(done);

        overlayView = panel;

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.CENTER;

        try {
            windowManager.addView(panel, params);
        } catch (Exception e) {
            breakShowing = false;
            overlayView = null;
            return;
        }

        Runnable countdown = new Runnable() {
            @Override
            public void run() {
                if (!breakShowing || counter.getWindowToken() == null) return;

                long elapsed =
                        (System.currentTimeMillis() - breakStartedAt) / 1000L;

                long remaining = Math.max(0, 20 - elapsed);
                counter.setText(String.valueOf(remaining));

                if (remaining == 0) {
                    done.setEnabled(true);
                    message.setText("Great! Your eyes have had a 20-second rest.");
                    done.setOnClickListener(v -> dismissBreak());
                } else {
                    handler.postDelayed(this, 250);
                }
            }
        };

        handler.post(countdown);
    }

    private void dismissBreak() {
        if (overlayView != null) {
            try {
                windowManager.removeView(overlayView);
            } catch (Exception ignored) {
            }
            overlayView = null;
        }

        breakShowing = false;
        activeMs = 0;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);

        if (overlayView != null) {
            try {
                windowManager.removeView(overlayView);
            } catch (Exception ignored) {
            }
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
