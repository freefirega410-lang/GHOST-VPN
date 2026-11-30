package com.gjost.vpn;

import android.app.Activity;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int VPN_PERMISSION_REQUEST = 4102;
    private EditText profileInput;
    private TextView feedback;
    private TextView status;
    private Button connectButton;
    private String pendingProfile = "";
    private boolean receiverRegistered;
    private final BroadcastReceiver statusReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            showState(intent.getStringExtra("state"), intent.getStringExtra("message"));
        }
    };

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private void styleButton(Button button, boolean primary) {
        button.setAllCaps(false);
        button.setTextSize(16);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                primary ? Color.rgb(205, 25, 48) : Color.rgb(48, 48, 58)));
        button.setPadding(dp(18), dp(12), dp(18), dp(12));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(10, 10, 14));
        getWindow().setNavigationBarColor(Color.rgb(10, 10, 14));

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(30), dp(22), dp(24));
        root.setBackgroundColor(Color.rgb(10, 10, 14));
        scroll.addView(root);

        TextView title = text("GHOST VPN", 30, Color.rgb(255, 48, 70));
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(0.10f);
        title.setGravity(Gravity.CENTER);
        root.addView(title, match());

        TextView tagline = text("PRIVATE CONNECTION  •  YOUR CONTROL", 11, Color.LTGRAY);
        tagline.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams taglineParams = match();
        taglineParams.topMargin = dp(8);
        root.addView(tagline, taglineParams);

        status = text("DISCONNECTED", 14, Color.rgb(255, 185, 80));
        status.setGravity(Gravity.CENTER);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams statusParams = match();
        statusParams.topMargin = dp(28);
        statusParams.bottomMargin = dp(20);
        root.addView(status, statusParams);

        TextView section = text("SERVER CONFIGURATION", 15, Color.WHITE);
        section.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(section);

        profileInput = new EditText(this);
        profileInput.setHint("Paste VLESS / VMess / Trojan / Shadowsocks link");
        profileInput.setHintTextColor(Color.GRAY);
        profileInput.setTextColor(Color.WHITE);
        profileInput.setTextSize(13);
        profileInput.setGravity(Gravity.TOP | Gravity.START);
        profileInput.setMinLines(4);
        profileInput.setMaxLines(8);
        profileInput.setPadding(dp(14), dp(12), dp(14), dp(12));
        profileInput.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(205, 35, 55)));
        LinearLayout.LayoutParams editParams = match();
        editParams.topMargin = dp(12);
        root.addView(profileInput, editParams);

        feedback = text("Import a server profile. Connection status is verified using a real HTTPS request.", 13, Color.LTGRAY);
        LinearLayout.LayoutParams feedbackParams = match();
        feedbackParams.topMargin = dp(12);
        root.addView(feedback, feedbackParams);

        Button importButton = new Button(this);
        importButton.setText("Import and save profile");
        styleButton(importButton, true);
        LinearLayout.LayoutParams importParams = match();
        importParams.topMargin = dp(18);
        root.addView(importButton, importParams);

        Button loadButton = new Button(this);
        loadButton.setText("Load saved profile");
        styleButton(loadButton, false);
        LinearLayout.LayoutParams loadParams = match();
        loadParams.topMargin = dp(10);
        root.addView(loadButton, loadParams);

        connectButton = new Button(this);
        connectButton.setText("CONNECT");
        styleButton(connectButton, true);
        LinearLayout.LayoutParams connectParams = match();
        connectParams.topMargin = dp(26);
        root.addView(connectButton, connectParams);

        importButton.setOnClickListener(v -> {
            try {
                String value = profileInput.getText().toString().trim();
                ProfileParser.Result parsed = ProfileParser.parse(value);
                ProfileStore.save(this, value);
                feedback.setText("Saved securely: " + parsed.protocol + " • " + parsed.label);
                feedback.setTextColor(Color.rgb(130, 230, 160));
            } catch (Exception e) {
                feedback.setText("Import failed: " + e.getMessage());
                feedback.setTextColor(Color.rgb(255, 100, 110));
            }
        });

        loadButton.setOnClickListener(v -> loadSavedProfile());
        connectButton.setOnClickListener(v -> toggleConnection());
        restoreRuntimeState();
        setContentView(scroll);
    }

    private void loadSavedProfile() {
        try {
            String saved = ProfileStore.load(this);
            if (saved.isEmpty()) {
                feedback.setText("No saved profile found.");
                feedback.setTextColor(Color.rgb(255, 185, 80));
            } else {
                profileInput.setText(saved);
                ProfileParser.Result parsed = ProfileParser.parse(saved);
                feedback.setText("Loaded: " + parsed.protocol + " • " + parsed.label);
                feedback.setTextColor(Color.rgb(130, 230, 160));
            }
        } catch (Exception e) {
            feedback.setText("Could not load saved profile. It may have been cleared after reinstall.");
            feedback.setTextColor(Color.rgb(255, 100, 110));
        }
    }

    private void toggleConnection() {
        String current = getSharedPreferences("ghost_runtime", MODE_PRIVATE).getString("state", "DISCONNECTED");
        if ("CONNECTED".equals(current) || "CONNECTING".equals(current)) {
            Intent stop = new Intent(this, GhostVpnService.class).setAction(GhostVpnService.ACTION_STOP);
            startService(stop);
            showState("DISCONNECTED", "Disconnecting…");
            return;
        }
        try {
            String value = profileInput.getText().toString().trim();
            if (value.isEmpty()) value = ProfileStore.load(this);
            ProfileParser.parse(value);
            ProfileStore.save(this, value);
            pendingProfile = value;
            Intent permission = VpnService.prepare(this);
            if (permission != null) startActivityForResult(permission, VPN_PERMISSION_REQUEST);
            else startVpnService(value);
        } catch (Exception e) {
            feedback.setText("Cannot connect: " + e.getMessage());
            feedback.setTextColor(Color.rgb(255, 100, 110));
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_PERMISSION_REQUEST) {
            if (resultCode == RESULT_OK) startVpnService(pendingProfile);
            else showState("DISCONNECTED", "VPN permission was not granted");
        }
    }

    private void startVpnService(String value) {
        Intent start = new Intent(this, GhostVpnService.class)
                .setAction(GhostVpnService.ACTION_START)
                .putExtra(GhostVpnService.EXTRA_PROFILE, value);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(start);
        else startService(start);
        showState("CONNECTING", "Requesting VPN connection…");
    }

    private void restoreRuntimeState() {
        String savedState = getSharedPreferences("ghost_runtime", MODE_PRIVATE).getString("state", "DISCONNECTED");
        String message = getSharedPreferences("ghost_runtime", MODE_PRIVATE).getString("message", "Disconnected");
        showState(savedState, message);
    }

    private void showState(String state, String message) {
        if (status == null) return;
        status.setText(state + " • " + message);
        status.setTextColor("CONNECTED".equals(state) ? Color.rgb(100, 220, 140)
                : ("ERROR".equals(state) ? Color.rgb(255, 100, 110) : Color.rgb(255, 185, 80)));
        if (connectButton != null) {
            connectButton.setText(("CONNECTED".equals(state) || "CONNECTING".equals(state))
                    ? "DISCONNECT" : "CONNECT");
        }
        if (feedback != null && ("ERROR".equals(state) || "CONNECTED".equals(state))) {
            feedback.setText(message);
            feedback.setTextColor("CONNECTED".equals(state) ? Color.rgb(130, 230, 160) : Color.rgb(255, 100, 110));
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (status != null) restoreRuntimeState();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter(GhostVpnService.ACTION_STATUS);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(statusReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(statusReceiver, filter);
            receiverRegistered = true;
        }
    }

    @Override protected void onPause() {
        if (receiverRegistered) {
            unregisterReceiver(statusReceiver);
            receiverRegistered = false;
        }
        super.onPause();
    }

    private LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
