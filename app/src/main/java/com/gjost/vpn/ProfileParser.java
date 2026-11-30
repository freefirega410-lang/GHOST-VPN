package com.gjost.vpn;

import android.net.Uri;
import org.json.JSONObject;
import java.net.URI;
import java.util.Locale;

/**
 * Lightweight profile envelope inspection. libXray's convertShareLinksToXrayJson
 * remains the authoritative validator for all Xray share links and JSON nodes.
 */
public final class ProfileParser {
    public static final class Result {
        public final String protocol;
        public final String label;
        public final String host;
        public final int port;
        Result(String protocol, String label, String host, int port) {
            this.protocol = protocol;
            this.label = label;
            this.host = host;
            this.port = port;
        }
    }

    private ProfileParser() {}

    public static Result parse(String raw) {
        if (raw == null) throw new IllegalArgumentException("Paste a server profile first");
        String value = raw.trim();
        if (value.isEmpty() || value.length() > 65536)
            throw new IllegalArgumentException("The profile is empty or too large");

        // Accept a newline-separated list of share links (one node per line).
        // libXray will validate and convert the complete text at connection time.
        if (!value.startsWith("{") && (value.indexOf('\\n') >= 0 || value.indexOf('\\r') >= 0)) {
            String[] lines = value.split("[\\r\\n]+");
            Result first = null;
            for (String line : lines) {
                if (line.trim().isEmpty()) continue;
                Result parsed = parse(line.trim());
                if (first == null) first = parsed;
            }
            if (first == null) throw new IllegalArgumentException("No server links were found");
            return first;
        }

        // libXray also accepts Xray JSON node documents.
        if (value.startsWith("{")) {
            try {
                JSONObject json = new JSONObject(value);
                if (!json.has("outbounds") || json.getJSONArray("outbounds").length() == 0)
                    throw new IllegalArgumentException("Xray JSON must contain at least one outbound");
                return new Result("XRAY JSON", "Imported Xray configuration", "Imported", 0);
            } catch (org.json.JSONException e) {
                throw new IllegalArgumentException("The Xray JSON profile is malformed");
            }
        }

        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme();
            if (scheme == null) throw new IllegalArgumentException("Unknown profile format");
            scheme = scheme.toLowerCase(Locale.ROOT);

            // Current libXray share-link parser supports these schemes.
            if (!(scheme.equals("vless") || scheme.equals("vmess") ||
                    scheme.equals("trojan") || scheme.equals("ss") ||
                    scheme.equals("socks") || scheme.equals("hysteria2") ||
                    scheme.equals("hy2"))) {
                throw new IllegalArgumentException(
                        "Supported Xray profiles: VLESS, VMess AEAD, Trojan, Shadowsocks, SOCKS and Hysteria2");
            }

            String host = uri.getHost();
            int port = uri.getPort();
            String fragment = uri.getFragment();
            String label = fragment == null || fragment.trim().isEmpty()
                    ? scheme.toUpperCase(Locale.ROOT) + " server"
                    : Uri.decode(fragment);

            // Shadowsocks supports both SIP002 and legacy base64 forms. Its full
            // structure is validated by libXray, so do not reject it here.
            if (scheme.equals("ss")) {
                return new Result("SHADOWSOCKS", label, host == null ? "Imported" : host, port);
            }

            if (host == null || host.trim().isEmpty() || port < 1 || port > 65535)
                throw new IllegalArgumentException("The server address or port is invalid");

            if (scheme.equals("vless") && (uri.getUserInfo() == null || uri.getUserInfo().isEmpty()))
                throw new IllegalArgumentException("The VLESS UUID is missing");
            if ((scheme.equals("trojan") || scheme.equals("hysteria2") || scheme.equals("hy2"))
                    && (uri.getUserInfo() == null || uri.getUserInfo().isEmpty()))
                throw new IllegalArgumentException("The server password is missing");
            if (scheme.equals("vmess") && (uri.getUserInfo() == null || uri.getUserInfo().isEmpty()))
                throw new IllegalArgumentException("Only VMess AEAD share links are supported; legacy VMess QR links are not supported");

            return new Result(scheme.toUpperCase(Locale.ROOT), label, host, port);
        } catch (java.net.URISyntaxException e) {
            throw new IllegalArgumentException("The share link is malformed");
        }
    }
}
