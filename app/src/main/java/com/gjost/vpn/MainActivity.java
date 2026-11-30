package com.gjost.vpn;

import android.app.Activity;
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

        TextView status = text("ENGINE SETUP IN PROGRESS", 14, Color.rgb(255, 185, 80));
        status.setGravity(Gravity.CENTER);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams statusParams = match();
        statusParams.topMargin = dp(28);
        statusParams.bottomMargin = dp(20);
        root.addView(status, statusParams);

        TextView section = text("SERVER CONFIGURATION", 15, Color.WHITE);
        section.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(section);

        EditText profile = new EditText(this);
        profile.setHint("Paste VLESS / VMess / Trojan / Shadowsocks link");
        profile.setHintTextColor(Color.GRAY);
        profile.setTextColor(Color.WHITE);
        profile.setTextSize(13);
        profile.setGravity(Gravity.TOP | Gravity.START);
        profile.setMinLines(4);
        profile.setMaxLines(8);
        profile.setPadding(dp(14), dp(12), dp(14), dp(12));
        profile.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(205, 35, 55)));
        LinearLayout.LayoutParams editParams = match();
        editParams.topMargin = dp(12);
        root.addView(profile, editParams);

        TextView feedback = text("No profile imported yet. Your profile is encrypted on this device when saved.", 13, Color.LTGRAY);
        LinearLayout.LayoutParams feedbackParams = match();
        feedbackParams.topMargin = dp(12);
        root.addView(feedback, feedbackParams);

        Button importButton = new Button(this);
        importButton.setText("Import and save profile");
        styleButton(importButton, true);
        LinearLayout.LayoutParams importParams = match();
        importParams.topMargin = dp(18);
        root.addView(importButton, importParams);

        Button exportButton = new Button(this);
        exportButton.setText("Load saved profile");
        styleButton(exportButton, false);
        LinearLayout.LayoutParams exportParams = match();
        exportParams.topMargin = dp(10);
        root.addView(exportButton, exportParams);

        Button connectButton = new Button(this);
        connectButton.setText("CONNECT — NOT READY");
        styleButton(connectButton, false);
        connectButton.setEnabled(false);
        connectButton.setAlpha(0.65f);
        LinearLayout.LayoutParams connectParams = match();
        connectParams.topMargin = dp(26);
        root.addView(connectButton, connectParams);

        TextView note = text("Connection is disabled until the Xray TUN bridge is implemented and tested. This app will not claim to be connected or show invented speeds.", 12, Color.LTGRAY);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams noteParams = match();
        noteParams.topMargin = dp(12);
        root.addView(note, noteParams);

        importButton.setOnClickListener(v -> {
            try {
                String value = profile.getText().toString().trim();
                ProfileParser.Result parsed = ProfileParser.parse(value);
                ProfileStore.save(this, value);
                feedback.setText("Saved securely: " + parsed.protocol + " • " + parsed.label
                        + (parsed.host.isEmpty() ? "" : "\n" + parsed.host + ":" + parsed.port));
                feedback.setTextColor(Color.rgb(130, 230, 160));
            } catch (Exception e) {
                feedback.setText("Import failed: " + e.getMessage());
                feedback.setTextColor(Color.rgb(255, 100, 110));
            }
        });

        exportButton.setOnClickListener(v -> {
            try {
                String saved = ProfileStore.load(this);
                if (saved.isEmpty()) {
                    feedback.setText("No saved profile found.");
                    feedback.setTextColor(Color.rgb(255, 185, 80));
                } else {
                    profile.setText(saved);
                    ProfileParser.Result parsed = ProfileParser.parse(saved);
                    feedback.setText("Loaded: " + parsed.protocol + " • " + parsed.label);
                    feedback.setTextColor(Color.rgb(130, 230, 160));
                }
            } catch (Exception e) {
                feedback.setText("Could not load profile. It may have been cleared after reinstalling or resetting device security.");
                feedback.setTextColor(Color.rgb(255, 100, 110));
            }
        });

        setContentView(scroll);
    }

    private LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
