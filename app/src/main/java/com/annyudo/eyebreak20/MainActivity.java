
package com.annyudo.eyebreak20;

import android.app.Activity;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView status;

    @Override
    public void onCreate(Bundle saved) {
        super.onCreate(saved);
        render();
    }

    private boolean hasUsageAccess() {
        AppOpsManager appOps =
                (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                getPackageName()
        );
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    private void render() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(36, 48, 36, 36);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setBackgroundColor(0xFFF4F7FB);

        TextView title = new TextView(this);
        title.setText("EyeBreak20");
        title.setTextSize(30);
        title.setTextColor(0xFF17365D);
        title.setGravity(Gravity.CENTER);
        page.addView(title, matchWrap());

        TextView intro = new TextView(this);
        intro.setText("Protect your eyes with the 20-20-20 rule. After 20 minutes of active phone use, EyeBreak20 displays a 20-second full-screen break reminder.");
        intro.setTextSize(16);
        intro.setTextColor(0xFF263238);
        intro.setPadding(0, 24, 0, 24);
        page.addView(intro, matchWrap());

        Button usage = new Button(this);
        usage.setText("1. Grant Usage Access");
        usage.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        page.addView(usage, matchWrap());

        Button overlay = new Button(this);
        overlay.setText("2. Allow Display Over Other Apps");
        overlay.setOnClickListener(v -> {
            Intent i = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            );
            startActivity(i);
        });
        page.addView(overlay, matchWrap());

        Button start = new Button(this);
        start.setText("3. Start EyeBreak20");
        start.setOnClickListener(v -> startMonitoring());
        page.addView(start, matchWrap());

        Button stop = new Button(this);
        stop.setText("Stop Monitoring");
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, MonitorService.class));
            updateStatus();
        });
        page.addView(stop, matchWrap());

        status = new TextView(this);
        status.setTextSize(15);
        status.setTextColor(0xFF37474F);
        status.setPadding(0, 28, 0, 0);
        page.addView(status, matchWrap());

        setContentView(page);
        updateStatus();
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private void startMonitoring() {
        if (!hasUsageAccess()) {
            status.setText("Please grant Usage Access first.");
            startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
            return;
        }

        if (!Settings.canDrawOverlays(this)) {
            status.setText("Please allow Display Over Other Apps first.");
            startActivity(new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            ));
            return;
        }

        Intent service = new Intent(this, MonitorService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(service);
        } else {
            startService(service);
        }

        status.setText("Monitoring is running. You can leave this app; EyeBreak20 will monitor usage in the background.");
    }

    private void updateStatus() {
        if (status == null) return;

        status.setText(
                "Usage Access: " + (hasUsageAccess() ? "Granted" : "Not granted")
                + "\nOverlay permission: "
                + (Settings.canDrawOverlays(this) ? "Granted" : "Not granted")
                + "\nMonitoring runs only after you tap Start."
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (status != null) updateStatus();
    }
}
