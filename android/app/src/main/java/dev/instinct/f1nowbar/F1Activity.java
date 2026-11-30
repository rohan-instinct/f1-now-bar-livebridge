package dev.instinct.f1nowbar;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

/** Front screen of the F1 fork: the two permissions LiveBridge needs, the F1 replay controls, and a way into LiveBridge's own settings. */
public class F1Activity extends Activity {
    private static final String[] RACE_NAMES = {
            "Offline demo (about 2.5 min at 1x, no internet)",
            "Brazil 2024 (VSC, safety car, red flag)",
            "Australia 2024 (yellows, VSC, safety car)",
            "Monaco 2024 (red flag, yellows)",
            "USA 2024 (yellows, safety car)"};
    private static final String[] RACE_SRC = {"demo", "race:9636", "race:9488", "race:9523", "race:9617"};
    private static final String[] SPEED_NAMES = {"1x", "10x", "30x", "60x", "120x"};
    private static final double[] SPEEDS = {1, 10, 30, 60, 120};
    private static final int REQ_NOTIFICATIONS = 1;

    private Spinner race, speed;
    private TextView notifStatus, listenerStatus;

    private boolean notificationsGranted() {
        return Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean listenerEnabled() {
        String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return flat != null && flat.contains(getPackageName() + "/");
    }

    private void openListenerSettings() {
        try {
            ComponentName cn = new ComponentName(getPackageName(),
                    "com.appsfolder.livebridge.liveupdate.LiveUpdateNotificationListenerService");
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, cn.flattenToString()));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 48, 32, 32);
        sv.addView(root);
        setContentView(sv);

        add(root, text("F1 Now Bar (LiveBridge)", 22));
        add(root, text("Replays a finished race from OpenF1's free historical data. LiveBridge, built into this app, turns it into a Live Update for the Now Bar. No developer settings: it only needs the two permissions below.", 14));

        notifStatus = text("", 14);
        add(root, notifStatus);
        Button allow = button("1. Allow notifications");
        allow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
            }
        });
        add(root, allow);

        listenerStatus = text("", 14);
        add(root, listenerStatus);
        Button listener = button("2. Allow notification access");
        listener.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openListenerSettings(); }
        });
        add(root, listener);
        add(root, text("On the notification access screen, switch this app on. If the switch is greyed out, open the app info page, tap the three dots and choose \"Allow restricted settings\", then try again.", 12));

        add(root, text("Race replay", 18));
        race = new Spinner(this);
        race.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, RACE_NAMES));
        add(root, race);
        speed = new Spinner(this);
        speed.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, SPEED_NAMES));
        speed.setSelection(2);
        add(root, speed);

        Button start = button("Start replay");
        start.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!notificationsGranted() && Build.VERSION.SDK_INT >= 33) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
                    return;
                }
                startForegroundService(new Intent(F1Activity.this, ReplayService.class).setAction(ReplayService.ACTION_START)
                        .putExtra(ReplayService.EXTRA_SOURCE, RACE_SRC[race.getSelectedItemPosition()])
                        .putExtra(ReplayService.EXTRA_SPEED, SPEEDS[speed.getSelectedItemPosition()]));
            }
        });
        add(root, start);
        Button stop = button("Stop and remove notification");
        stop.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startService(new Intent(F1Activity.this, ReplayService.class).setAction(ReplayService.ACTION_STOP));
            }
        });
        add(root, stop);

        add(root, text("Manual colour test (works without internet)", 16));
        for (final FlagState f : FlagState.values()) {
            Button fb = button(f.label);
            fb.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { force(f.name()); }
            });
            add(root, fb);
        }
        Button clear = button("Back to replay / clear manual flag");
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { force(""); }
        });
        add(root, clear);

        Button lb = button("Open LiveBridge settings");
        lb.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(F1Activity.this, com.appsfolder.livebridge.MainActivity.class));
            }
        });
        add(root, lb);
        add(root, text("Based on LiveBridge by appsfolder (GPL-3.0-or-later), https://github.com/appsfolder/livebridge . Race data: OpenF1 (unofficial, free historical tier). Not affiliated with Formula 1.", 12));
    }

    @Override protected void onResume() {
        super.onResume();
        notifStatus.setText(notificationsGranted() ? "Notifications: allowed" : "Notifications: NOT allowed yet");
        listenerStatus.setText(listenerEnabled() ? "Notification access: on" : "Notification access: OFF (needed to convert the F1 update)");
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        onResume();
    }

    private void force(String flag) {
        startForegroundService(new Intent(this, ReplayService.class).setAction(ReplayService.ACTION_FORCE)
                .putExtra(ReplayService.EXTRA_FLAG, flag));
    }

    private TextView text(String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setPadding(0, sp > 15 ? 24 : 8, 0, 8);
        return t;
    }

    private Button button(String s) {
        Button x = new Button(this);
        x.setText(s);
        x.setAllCaps(false);
        return x;
    }

    private void add(LinearLayout l, View v) { l.addView(v); }
}
