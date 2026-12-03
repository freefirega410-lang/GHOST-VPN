package com.gjost.vpn;

import android.net.Uri;
import org.json.JSONObject;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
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

    /**
     * For VLESS over WebSocket + TLS using an IP as the dial address, the
     * WebSocket Host is not automatically used as TLS SNI by libXray.
     * When SNI is omitted, libXray defaults it to the remote address. For
     * Cloudflare-style IP + Host profiles, explicitly use the WS Host as SNI.
     */
    public static String normalizeTlsSni(String raw) {
        if (raw == null) return null;
        String value = raw.trim();
        if (value.isEmpty() || value.startsWith("{")) return value;
        String[] lines = value.split("\\\\r\\\\n|\\\\n|\\\\r", -1);
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) result.append('\\n');
            String line = lines[i].trim();
            result.append(normalizeOneTlsSni(line));
        }
        return result.toString();
    }

    private static String normalizeOneTlsSni(String value) {
        if (!value.startsWith("vless://")) return value;
        try {
            URI uri = new URI(value);
            String serverHost = uri.getHost();
            if (serverHost == null || !isIpAddress(serverHost)) return value;
            String query = uri.getRawQuery();
            if (query == null) return value;
            String host = null;
            String security = null;
            String type = null;
            boolean hasSni = false;
            for (String item : query.split("&")) {
                int equals = item.indexOf('=');
                String key = decodeQuery(equals >= 0 ? item.substring(0, equals) : item);
                String val = decodeQuery(equals >= 0 ? item.substring(equals + 1) : "");
                if ("host".equalsIgnoreCase(key)) host = val;
                else if ("security".equalsIgnoreCase(key)) security = val;
                else if ("type".equalsIgnoreCase(key)) type = val;
                else if ("sni".equalsIgnoreCase(key)) hasSni = true;
            }
            if (!"tls".equalsIgnoreCase(security) || !"ws".equalsIgnoreCase(type)
                    || host == null || host.trim().isEmpty() || hasSni) return value;
            int fragmentAt = value.indexOf('#');
            String beforeFragment = fragmentAt >= 0 ? value.substring(0, fragmentAt) : value;
            String fragment = fragmentAt >= 0 ? value.substring(fragmentAt) : "";
            String separator = beforeFragment.indexOf('?') >= 0 ? "&" : "?";
            return beforeFragment + separator + "sni=" + URLEncoder.encode(host, "UTF-8") + fragment;
        } catch (Exception ignored) {
            return value;
        }
    }

    private static boolean isIpAddress(String host) {
        return host.indexOf(':') >= 0 || host.matches("[0-9]{1,3}(\\\\.[0-9]{1,3}){3}");
    }

    private static String decodeQuery(String value) {
        try { return URLDecoder.decode(value, "UTF-8"); }
        catch (Exception ignored) { return value; }
    }

    public static Result parse(String raw) {
        if (raw == null) throw new IllegalArgumentException("Paste a server profile first");
        String value = raw.trim();
        if (value.isEmpty() || value.length() > 65536)
            throw new IllegalArgumentException("The profile is empty or too large");

        // Accept a newline-separated list of share links (one node per line).
        // libXray will validate and convert the complete text at connection time.
        if (!value.startsWith("{") && (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0)) {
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
