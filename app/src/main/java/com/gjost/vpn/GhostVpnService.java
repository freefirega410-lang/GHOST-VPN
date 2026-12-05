package com.gjost.vpn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import libXray.DialerController;
import libXray.LibXray;

/**
 * Android VPN service. A profile is reported connected only after Xray starts
 * and a real HTTPS request succeeds through the established VPN interface.
 */
public class GhostVpnService extends VpnService {
    public static final String ACTION_START = "com.gjost.vpn.START";
    public static final String ACTION_STOP = "com.gjost.vpn.STOP";
    public static final String ACTION_STATUS = "com.gjost.vpn.STATUS";
    public static final String EXTRA_PROFILE = "profile";
    private static final String TAG = "GhostVpnService";
    private static final String CHANNEL_ID = "ghost_vpn";
    private static final int NOTIFICATION_ID = 4101;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile ParcelFileDescriptor tun;
    private volatile boolean stopping;
    private volatile boolean coreStarted;
    private volatile boolean dnsInstalled;
    private volatile String currentStatus = "Disconnected";
    private volatile DialerController dialerController;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopTunnel();
            return START_NOT_STICKY;
        }
        if (intent == null || !ACTION_START.equals(intent.getAction())) return START_NOT_STICKY;

        String profile = intent.getStringExtra(EXTRA_PROFILE);
        if (profile == null || profile.trim().isEmpty()) {
            publish("ERROR", "No server profile was supplied");
            stopSelf();
            return START_NOT_STICKY;
        }

        stopping = false;
        startForeground(NOTIFICATION_ID, notification("Starting VPN…", false));
        worker.execute(() -> startTunnel(profile.trim()));
        return START_NOT_STICKY;
    }

    private void startTunnel(String profile) {
        try {
            publish("CONNECTING", "Preparing Android VPN interface");
            String normalizedProfile = ProfileParser.normalizeTlsSni(profile);
            ProfileParser.parse(normalizedProfile);

            dialerController = new DialerController() {
                // gomobile exposes Go's uintptr file descriptor as Java long.
                @Override public boolean protectFd(long fd) {
                    if (fd < 0 || fd > Integer.MAX_VALUE) return false;
                    return GhostVpnService.this.protect((int) fd);
                }
            };
            LibXray.registerDialerController(dialerController);

            Builder builder = new Builder()
                    .setSession("GHOST VPN")
                    .setMtu(1500)
                    .addAddress("10.77.0.2", 30)
                    .addRoute("0.0.0.0", 0)
                    .addDnsServer("1.1.1.1");
            if (Build.VERSION.SDK_INT >= 29) builder.setMetered(false);

            tun = builder.establish();
            if (tun == null) throw new IllegalStateException("Android did not grant a VPN interface");

            publish("CONNECTING", "Converting server profile");
            JSONObject converted = invoke("convertShareLinksToXrayJson",
                    new JSONObject().put("text", normalizedProfile));
            JSONArray outbounds = converted.getJSONObject("data").getJSONArray("outbounds");
            if (outbounds.length() == 0) throw new IllegalStateException("No valid Xray outbound was produced");

            JSONObject proxy = outbounds.getJSONObject(0);
            String proxyTag = proxy.optString("tag", "ghost-proxy");
            proxy.put("tag", proxyTag);
            // Route DNS through the selected proxy using Xray's current
            // transport-layer chaining field. outbound.proxySettings was
            // removed from newer Xray cores; dialerProxy is its replacement.
            JSONObject dnsOutbound = new JSONObject()
                    .put("tag", "ghost-dns")
                    .put("protocol", "dns")
                    .put("settings", new JSONObject()
                            // DNS outbound uses rewrite* fields; network/address/port
                            // are not recognized here and leave UDP DNS unchanged.
                            .put("rewriteNetwork", "tcp")
                            .put("rewriteAddress", "1.1.1.1")
                            .put("rewritePort", 53))
                    .put("streamSettings", new JSONObject()
                            .put("sockopt", new JSONObject()
                                    .put("dialerProxy", proxyTag)));
            outbounds.put(dnsOutbound);
            outbounds.put(new JSONObject()
                    .put("tag", "ghost-direct")
                    .put("protocol", "freedom")
                    .put("settings", new JSONObject()));

            JSONObject config = new JSONObject();
            config.put("log", new JSONObject().put("loglevel", "info"));
            config.put("env", new JSONObject().put("xray.tun.fd", Integer.toString(tun.getFd())));
            config.put("inbounds", new JSONArray()
                    .put(new JSONObject()
                            .put("tag", "ghost-tun")
                            .put("port", 0)
                            .put("protocol", "tun")
                            .put("settings", new JSONObject()
                                    .put("name", "ghost0")
                                    .put("mtu", 1500)
                                    .put("gateway", new JSONArray().put("10.77.0.1/30"))
                                    .put("dns", new JSONArray().put("1.1.1.1"))))
                    // Local SOCKS probe: the Android VPN app's own sockets are
                    // excluded from its VPN, so a direct HTTPS probe is misleading.
                    .put(new JSONObject()
                            .put("tag", "ghost-probe")
                            .put("listen", "127.0.0.1")
                            .put("port", 10808)
                            .put("protocol", "socks")
                            .put("settings", new JSONObject()
                                    .put("auth", "noauth")
                                    .put("udp", false))));
            config.put("outbounds", outbounds);
            config.put("dns", new JSONObject().put("servers",
                    new JSONArray().put("1.1.1.1").put("8.8.8.8")));
            config.put("routing", new JSONObject()
                    .put("domainStrategy", "IPIfNonMatch")
                    .put("rules", new JSONArray()
                            .put(new JSONObject()
                                    .put("type", "field")
                                    .put("inboundTag", new JSONArray().put("ghost-tun"))
                                    .put("network", "tcp,udp")
                                    .put("port", "53")
                                    .put("outboundTag", "ghost-dns"))
                            .put(new JSONObject()
                                    .put("type", "field")
                                    .put("inboundTag", new JSONArray().put("ghost-tun").put("ghost-probe"))
                                    .put("outboundTag", proxyTag))));
            config.put("stats", new JSONObject());
            config.put("policy", new JSONObject().put("levels", new JSONObject()
                    .put("0", new JSONObject()
                            .put("statsUserUplink", true)
                            .put("statsUserDownlink", true)))
                    .put("system", new JSONObject()
                            .put("statsInboundUplink", true)
                            .put("statsInboundDownlink", true)));

            publish("CONNECTING", "Starting Xray engine");
            LibXray.setDNS(dialerController, "1.1.1.1:53");
            dnsInstalled = true;
            JSONObject runPayload = new JSONObject()
                    .put("apiVersion", 3)
                    .put("method", "runXray")
                    .put("payload", new JSONObject().put("xrayJson", config.toString()));
            JSONObject runResponse = new JSONObject(LibXray.invoke(runPayload.toString()));
            if (!runResponse.optBoolean("success", false)) {
                throw new IllegalStateException(runResponse.optString("error", "Xray failed to start"));
            }
            coreStarted = true;

            boolean running = false;
            for (int i = 0; i < 30 && !stopping; i++) {
                JSONObject state = invoke("getXrayState", new JSONObject());
                if (state.optJSONObject("data") != null &&
                        state.getJSONObject("data").optBoolean("running", false)) {
                    running = true;
                    break;
                }
                Thread.sleep(300);
            }
            if (!running) throw new IllegalStateException("Xray did not enter the running state");

            if (stopping) return;

            publish("CONNECTING", "Xray is running; verifying traffic through VPN");
            try {
                verifyVpnTraffic();
            } catch (Exception probeError) {
                Log.w(TAG, "VPN traffic verification failed; tunnel remains available", probeError);
                if (stopping) return;
                String message = "Traffic test failed: " + safeMessage(probeError);
                publish("CONNECTING", message);
                updateNotification(message, true);
                return;
            }
            if (stopping) return;

            String connectedMessage = "VPN traffic verified • Xray active";
            publish("CONNECTED", connectedMessage);
            updateNotification(connectedMessage, true);
        } catch (Exception error) {
            Log.e(TAG, "VPN startup failed", error);
            publish("ERROR", safeMessage(error));
            stopTunnelInternal(false);
        }
    }

    private JSONObject invoke(String method, JSONObject payload) throws Exception {
        JSONObject request = new JSONObject()
                .put("apiVersion", 3)
                .put("method", method)
                .put("payload", payload);
        JSONObject response = new JSONObject(LibXray.invoke(request.toString()));
        if (!response.optBoolean("success", false)) {
            throw new IllegalStateException(response.optString("error", "Xray request failed"));
        }
        return response;
    }

    private void verifyVpnTraffic() throws Exception {
        // A single diagnostic endpoint can be slow or filtered on some networks.
        // Try independent HTTPS endpoints through the same local Xray SOCKS inbound.
        String[] endpoints = {
                "https://www.cloudflare.com/cdn-cgi/trace",
                "https://www.google.com/generate_204"
        };
        Exception lastError = null;
        for (String endpoint : endpoints) {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(endpoint);
                Proxy xrayProxy = new Proxy(Proxy.Type.SOCKS, new InetSocketAddress("127.0.0.1", 10808));
                connection = (HttpURLConnection) url.openConnection(xrayProxy);
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setInstanceFollowRedirects(false);
                connection.setUseCaches(false);
                connection.setRequestMethod("GET");
                connection.setRequestProperty("Cache-Control", "no-cache");
                connection.setRequestProperty("Connection", "close");
                int code = connection.getResponseCode();
                if (code == 204 || (code >= 200 && code < 300)) return;
                throw new IllegalStateException("VPN traffic test returned HTTP " + code
                        + " from " + url.getHost());
            } catch (Exception error) {
                lastError = error;
                Log.w(TAG, "Traffic probe failed for " + endpoint, error);
            } finally {
                if (connection != null) connection.disconnect();
            }
        }
        throw new IllegalStateException("Both VPN traffic checks failed: "
                + safeMessage(lastError == null ? new Exception("No response") : lastError), lastError);
    }

    private String safeMessage(Exception error) {
        String message = error.getMessage();
        if (message == null || message.trim().isEmpty()) return "VPN connection failed";
        return message.length() > 180 ? message.substring(0, 180) : message;
    }

    private void publish(String state, String message) {
        currentStatus = message;
        getSharedPreferences("ghost_runtime", MODE_PRIVATE).edit()
                .putString("state", state).putString("message", message).apply();
        Intent event = new Intent(ACTION_STATUS).setPackage(getPackageName())
                .putExtra("state", state).putExtra("message", message);
        sendBroadcast(event);
        if ("ERROR".equals(state)) updateNotification("Connection failed", false);
    }

    private Notification notification(String message, boolean connected) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID, "GHOST VPN connection", NotificationManager.IMPORTANCE_LOW));
        }
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(this, 0, open,
                Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                        : PendingIntent.FLAG_UPDATE_CURRENT);
        Intent stop = new Intent(this, GhostVpnService.class).setAction(ACTION_STOP);
        PendingIntent disconnect = PendingIntent.getService(this, 1, stop,
                Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                        : PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        builder.setSmallIcon(android.R.drawable.stat_sys_warning)
                .setContentTitle("GHOST VPN")
                .setContentText(message)
                .setContentIntent(content)
                .setOngoing(connected || "Starting VPN…".equals(message))
                .setOnlyAlertOnce(true);
        if (connected) builder.addAction(new Notification.Action.Builder(
                android.R.drawable.ic_menu_close_clear_cancel, "Disconnect", disconnect).build());
        return builder.build();
    }

    private void updateNotification(String message, boolean connected) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(NOTIFICATION_ID, notification(message, connected));
    }

    private void stopTunnel() {
        stopping = true;
        worker.execute(() -> stopTunnelInternal(true));
    }

    private void stopTunnelInternal(boolean reportDisconnected) {
        try {
            if (coreStarted) {
                JSONObject request = new JSONObject().put("apiVersion", 3)
                        .put("method", "stopXray").put("payload", new JSONObject());
                LibXray.invoke(request.toString());
                coreStarted = false;
            }
        } catch (Exception e) {
            Log.w(TAG, "Xray stop reported an error", e);
        }
        try {
            if (dnsInstalled) {
                LibXray.resetDNS();
                dnsInstalled = false;
            }
        } catch (Exception e) {
            Log.w(TAG, "DNS reset reported an error", e);
        }
        try {
            if (tun != null) {
                tun.close();
                tun = null;
            }
        } catch (Exception e) {
            Log.w(TAG, "TUN close failed", e);
        }
        if (reportDisconnected) publish("DISCONNECTED", "Disconnected");
        stopForeground(true);
        stopSelf();
    }

    @Override public void onDestroy() {
        stopping = true;
        if (coreStarted) {
            try {
                JSONObject request = new JSONObject().put("apiVersion", 3)
                        .put("method", "stopXray").put("payload", new JSONObject());
                LibXray.invoke(request.toString());
            } catch (Exception ignored) { }
        }
        if (dnsInstalled) {
            try { LibXray.resetDNS(); } catch (Exception ignored) { }
        }
        if (tun != null) {
            try { tun.close(); } catch (Exception ignored) { }
            tun = null;
        }
        worker.shutdownNow();
        super.onDestroy();
    }
}
