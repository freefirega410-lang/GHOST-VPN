package com.gjost.vpn;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int VPN_PERMISSION_REQUEST = 4102;
    private static final int IMPORT_REQUEST = 4103;
    private static final int EXPORT_REQUEST = 4104;
    private static final int BG = Color.rgb(9, 10, 14);
    private static final int PANEL = Color.rgb(22, 24, 31);
    private static final int RED = Color.rgb(224, 35, 57);
    private static final int MUTED = Color.rgb(165, 170, 183);

    private EditText profileInput;
    private TextView feedback;
    private TextView status;
    private TextView serverSummary;
    private Button connectButton;
    private LinearLayout content;
    private String pendingProfile = "";
    private String currentPage = "HOME";
    private boolean receiverRegistered;

    private final BroadcastReceiver statusReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent != null) showState(intent.getStringExtra("state"), intent.getStringExtra("message"));
        }
    };

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams weighted() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private void styleButton(Button button, boolean primary) {
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTextColor(Color.WHITE);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                primary ? RED : Color.rgb(43, 46, 57)));
        button.setPadding(dp(12), dp(11), dp(12), dp(11));
    }

    private LinearLayout vertical() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(15), dp(16), dp(15));
        box.setBackgroundColor(PANEL);
        return box;
    }

    private void addGap(LinearLayout parent, int height) {
        View gap = new View(this);
        parent.addView(gap, new LinearLayout.LayoutParams(1, dp(height)));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(18), dp(16), dp(8));
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("GHOST", 25, RED, true);
        brand.setLetterSpacing(0.12f);
        header.addView(brand, weighted());
        TextView edition = text("VPN  •  BETA", 11, MUTED, true);
        header.addView(edition);
        root.addView(header, match());

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        addNav(nav, "HOME", "HOME");
        addNav(nav, "CONFIG", "CONFIG");
        addNav(nav, "TOOLS", "TOOLS");
        LinearLayout.LayoutParams navParams = match();
        navParams.topMargin = dp(15);
        root.addView(nav, navParams);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, dp(14), 0, dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Branded app signature only: visual footer; VPN engines and routing stay unchanged.
        LinearLayout signature = new LinearLayout(this);
        signature.setOrientation(LinearLayout.VERTICAL);
        signature.setGravity(Gravity.CENTER);
        signature.setPadding(dp(8), dp(8), dp(8), dp(5));
        TextView signatureBrand = text("GHOST VPN", 12, RED, true);
        signatureBrand.setGravity(Gravity.CENTER);
        signatureBrand.setLetterSpacing(0.18f);
        signature.addView(signatureBrand, match());
        TextView signatureLine = text("SECURE • PRIVATE • YOUR NETWORK, YOUR CONTROL", 8, MUTED, true);
        signatureLine.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams signatureLineParams = match();
        signatureLineParams.topMargin = dp(3);
        signature.addView(signatureLine, signatureLineParams);
        root.addView(signature, match());
        setContentView(root);

        restoreRuntimeState();
        showPage("HOME");
    }

    private void addNav(LinearLayout nav, String label, String page) {
        Button button = new Button(this);
        button.setText(label);
        styleButton(button, page.equals(currentPage));
        LinearLayout.LayoutParams params = weighted();
        params.setMargins(dp(3), 0, dp(3), 0);
        nav.addView(button, params);
        button.setOnClickListener(v -> showPage(page));
    }

    private void showPage(String page) {
        currentPage = page;
        content.removeAllViews();
        if ("HOME".equals(page)) buildHome();
        else if ("CONFIG".equals(page)) buildConfig();
        else buildTools();
    }

    private void buildHome() {
        TextView heading = text("VPN DASHBOARD", 13, MUTED, true);
        content.addView(heading, match());
        addGap(content, 12);

        LinearLayout statusCard = vertical();
        TextView logo = text("GHOST VPN", 24, Color.WHITE, true);
        logo.setGravity(Gravity.CENTER);
        statusCard.addView(logo, match());
        status = text("DISCONNECTED", 13, Color.rgb(255, 190, 90), true);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = match();
        statusParams.topMargin = dp(10);
        statusCard.addView(status, statusParams);
        connectButton = new Button(this);
        connectButton.setText("CONNECT");
        styleButton(connectButton, true);
        LinearLayout.LayoutParams connectParams = match();
        connectParams.topMargin = dp(20);
        statusCard.addView(connectButton, connectParams);
        connectButton.setOnClickListener(v -> toggleConnection());
        content.addView(statusCard, match());

        addGap(content, 14);
        LinearLayout serverCard = vertical();
        serverCard.addView(text("ACTIVE CONFIGURATION", 12, MUTED, true), match());
        serverSummary = text("No profile loaded", 15, Color.WHITE, true);
        LinearLayout.LayoutParams summaryParams = match();
        summaryParams.topMargin = dp(9);
        serverCard.addView(serverSummary, summaryParams);
        Button edit = new Button(this);
        edit.setText("Manage configuration");
        styleButton(edit, false);
        LinearLayout.LayoutParams editParams = match();
        editParams.topMargin = dp(12);
        serverCard.addView(edit, editParams);
        edit.setOnClickListener(v -> showPage("CONFIG"));
        content.addView(serverCard, match());
        refreshServerSummary();

        addGap(content, 14);
        content.addView(text("PROTOCOL ENGINES", 12, MUTED, true), match());
        addGap(content, 8);
        addProtocolCard("Xray protocols", "VLESS, VMess AEAD, Trojan, Shadowsocks, SOCKS, Hysteria2", true);
        addProtocolCard("SSH • SSH-SSL", "Requires a dedicated SSH transport engine — not enabled yet", false);
        addProtocolCard("HTTP Proxy • Custom Payload", "Requires a dedicated HTTP injection / payload engine — not enabled yet", false);
    }

    private void addProtocolCard(String name, String detail, boolean active) {
        LinearLayout card = vertical();
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(text(name, 14, Color.WHITE, true), weighted());
        TextView tag = text(active ? "ACTIVE" : "SOON", 10,
                active ? Color.rgb(110, 220, 150) : MUTED, true);
        row.addView(tag);
        card.addView(row, match());
        TextView description = text(detail, 11, MUTED, false);
        LinearLayout.LayoutParams p = match();
        p.topMargin = dp(6);
        card.addView(description, p);
        LinearLayout.LayoutParams outer = match();
        outer.topMargin = dp(7);
        content.addView(card, outer);
    }

    private void buildConfig() {
        content.addView(text("CONFIGURATION MANAGER", 13, MUTED, true), match());
        addGap(content, 10);
        LinearLayout card = vertical();
        card.addView(text("SERVER CONFIGURATION", 16, Color.WHITE, true), match());
        TextView hint = text("Import Xray share links or Xray JSON. Supported: VLESS, VMess AEAD, Trojan, Shadowsocks, SOCKS and Hysteria2. SSH / Payload need a separate engine.", 12, MUTED, false);
        LinearLayout.LayoutParams hintParams = match();
        hintParams.topMargin = dp(8);
        card.addView(hint, hintParams);

        profileInput = new EditText(this);
        profileInput.setHint("Paste a VLESS / VMess / Trojan / SS / Hysteria2 link or Xray JSON...");
        profileInput.setHintTextColor(Color.GRAY);
        profileInput.setTextColor(Color.WHITE);
        profileInput.setTextSize(12);
        profileInput.setGravity(Gravity.TOP | Gravity.START);
        profileInput.setMinLines(5);
        profileInput.setMaxLines(9);
        profileInput.setPadding(dp(12), dp(12), dp(12), dp(12));
        profileInput.setBackgroundTintList(android.content.res.ColorStateList.valueOf(RED));
        LinearLayout.LayoutParams inputParams = match();
        inputParams.topMargin = dp(14);
        card.addView(profileInput, inputParams);

        feedback = text("Xray share links and Xray JSON are parsed by libXray. SSH / SSL / Payload are not enabled yet.", 11, MUTED, false);
        LinearLayout.LayoutParams feedbackParams = match();
        feedbackParams.topMargin = dp(10);
        card.addView(feedback, feedbackParams);

        Button save = new Button(this);
        save.setText("Save profile");
        styleButton(save, true);
        LinearLayout.LayoutParams saveParams = match();
        saveParams.topMargin = dp(15);
        card.addView(save, saveParams);
        save.setOnClickListener(v -> saveProfile());

        LinearLayout actions = new LinearLayout(this);
        Button load = new Button(this);
        load.setText("Load saved");
        styleButton(load, false);
        actions.addView(load, weighted());
        Button paste = new Button(this);
        paste.setText("Paste");
        styleButton(paste, false);
        LinearLayout.LayoutParams pasteParams = weighted();
        pasteParams.leftMargin = dp(7);
        actions.addView(paste, pasteParams);
        LinearLayout.LayoutParams actionsParams = match();
        actionsParams.topMargin = dp(8);
        card.addView(actions, actionsParams);
        load.setOnClickListener(v -> loadSavedProfile());
        paste.setOnClickListener(v -> pasteClipboard());

        LinearLayout fileActions = new LinearLayout(this);
        Button importFile = new Button(this);
        importFile.setText("Import file");
        styleButton(importFile, false);
        fileActions.addView(importFile, weighted());
        Button exportFile = new Button(this);
        exportFile.setText("Export file");
        styleButton(exportFile, false);
        LinearLayout.LayoutParams exportParams = weighted();
        exportParams.leftMargin = dp(7);
        fileActions.addView(exportFile, exportParams);
        LinearLayout.LayoutParams fileParams = match();
        fileParams.topMargin = dp(8);
        card.addView(fileActions, fileParams);
        importFile.setOnClickListener(v -> openImport());
        exportFile.setOnClickListener(v -> openExport());

        content.addView(card, match());
        loadSavedIntoEditor();
    }

    private void buildTools() {
        content.addView(text("TOOLS", 13, MUTED, true), match());
        addGap(content, 10);
        LinearLayout card = vertical();
        card.addView(text("PROFILE FILES", 16, Color.WHITE, true), match());
        card.addView(text("Import and export VLESS configuration files from the CONFIG tab. Keep your UUID and subscription links private.", 12, MUTED, false), match());
        content.addView(card, match());
        addGap(content, 10);
        LinearLayout info = vertical();
        info.addView(text("ENGINE STATUS", 15, Color.WHITE, true), match());
        info.addView(text("Xray-core is integrated. SSH, SSL tunneling and custom Payload need a separate compatible engine and are not active in this version.", 12, MUTED, false), match());
        content.addView(info, match());
    }

    private void saveProfile() {
        try {
            String value = profileInput.getText().toString().trim();
            ProfileParser.parse(value);
            ProfileStore.save(this, value);
            feedback.setText("Profile saved securely on this device.");
            feedback.setTextColor(Color.rgb(110, 220, 150));
            refreshServerSummary();
            Toast.makeText(this, "Profile saved", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            setFeedback("Save failed: " + e.getMessage(), false);
        }
    }

    private void loadSavedIntoEditor() {
        if (profileInput == null) return;
        try {
            String saved = ProfileStore.load(this);
            if (!saved.isEmpty()) profileInput.setText(saved);
        } catch (Exception ignored) { }
        refreshServerSummary();
    }

    private void loadSavedProfile() {
        try {
            String saved = ProfileStore.load(this);
            if (saved.isEmpty()) {
                setFeedback("No saved profile found.", false);
                return;
            }
            ProfileParser.parse(saved);
            profileInput.setText(saved);
            setFeedback("Saved profile loaded.", true);
            refreshServerSummary();
        } catch (Exception e) {
            setFeedback("Could not load profile. It may have been cleared after reinstall.", false);
        }
    }

    private void pasteClipboard() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null || !clipboard.hasPrimaryClip()) {
            setFeedback("Clipboard is empty.", false);
            return;
        }
        ClipData clip = clipboard.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) return;
        CharSequence value = clip.getItemAt(0).coerceToText(this);
        if (value != null) profileInput.setText(value.toString());
    }

    private void openImport() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, IMPORT_REQUEST);
    }

    private void openExport() {
        String value = profileInput.getText().toString().trim();
        try {
            ProfileParser.parse(value);
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TITLE, "ghost-vpn-vless.txt");
            pendingProfile = value;
            startActivityForResult(intent, EXPORT_REQUEST);
        } catch (Exception e) {
            setFeedback("Enter a valid valid profile before exporting.", false);
        }
    }

    private void refreshServerSummary() {
        if (serverSummary == null) return;
        try {
            String value = profileInput != null && profileInput.getText() != null
                    ? profileInput.getText().toString().trim() : ProfileStore.load(this);
            if (value.isEmpty()) {
                serverSummary.setText("No profile loaded");
                return;
            }
            ProfileParser.Result parsed = ProfileParser.parse(value);
            serverSummary.setText(parsed.protocol + " • " + parsed.label + " • " + parsed.host + ":" + parsed.port);
        } catch (Exception e) {
            serverSummary.setText("Profile needs attention");
        }
    }

    private void setFeedback(String message, boolean success) {
        if (feedback != null) {
            feedback.setText(message);
            feedback.setTextColor(success ? Color.rgb(110, 220, 150) : Color.rgb(255, 105, 115));
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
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
            String value = profileInput != null ? profileInput.getText().toString().trim() : "";
            if (value.isEmpty()) value = ProfileStore.load(this);
            ProfileParser.parse(value);
            ProfileStore.save(this, value);
            pendingProfile = value;
            Intent permission = VpnService.prepare(this);
            if (permission != null) startActivityForResult(permission, VPN_PERMISSION_REQUEST);
            else startVpnService(value);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot connect: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_PERMISSION_REQUEST) {
            if (resultCode == RESULT_OK) startVpnService(pendingProfile);
            else showState("DISCONNECTED", "VPN permission was not granted");
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == IMPORT_REQUEST) {
            try (InputStream input = getContentResolver().openInputStream(uri);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                StringBuilder value = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) value.append(line).append('\n');
                profileInput.setText(value.toString().trim());
                setFeedback("File imported. Save the profile to keep it on this device.", true);
            } catch (Exception e) {
                setFeedback("Could not read the selected file.", false);
            }
        } else if (requestCode == EXPORT_REQUEST) {
            try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                if (output == null) throw new IllegalStateException("File could not be opened");
                output.write(pendingProfile.getBytes(StandardCharsets.UTF_8));
                setFeedback("Profile exported.", true);
            } catch (Exception e) {
                setFeedback("Could not export the profile.", false);
            }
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
        if (status != null) {
            status.setText((state == null ? "UNKNOWN" : state) + " • " + (message == null ? "" : message));
            status.setTextColor("CONNECTED".equals(state) ? Color.rgb(100, 220, 140)
                    : ("ERROR".equals(state) ? Color.rgb(255, 100, 110) : Color.rgb(255, 185, 80)));
        }
        if (connectButton != null) {
            connectButton.setText(("CONNECTED".equals(state) || "CONNECTING".equals(state))
                    ? "DISCONNECT" : "CONNECT");
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter(GhostVpnService.ACTION_STATUS);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(statusReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(statusReceiver, filter);
            receiverRegistered = true;
        }
        restoreRuntimeState();
    }

    @Override protected void onPause() {
        if (receiverRegistered) {
            unregisterReceiver(statusReceiver);
            receiverRegistered = false;
        }
        super.onPause();
    }
}
