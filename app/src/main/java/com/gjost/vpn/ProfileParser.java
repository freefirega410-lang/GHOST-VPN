package com.gjost.vpn;

import android.net.Uri;
import java.net.URI;
import java.util.Locale;

/** Minimal, strict share-link envelope validation. The native Xray parser remains authoritative. */
public final class ProfileParser {
    public static final class Result {
        public final String protocol;
        public final String label;
        public final String host;
        public final int port;
        Result(String protocol, String label, String host, int port) {
            this.protocol = protocol; this.label = label; this.host = host; this.port = port;
        }
    }

    private ProfileParser() {}

    public static Result parse(String raw) {
        if (raw == null) throw new IllegalArgumentException("Paste a server link first");
        String value = raw.trim();
        if (value.isEmpty() || value.length() > 65536)
            throw new IllegalArgumentException("The profile is empty or too large");
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme();
            if (scheme == null) throw new IllegalArgumentException("Unknown profile format");
            scheme = scheme.toLowerCase(Locale.ROOT);
            if (!scheme.equals("vless") && !scheme.equals("vmess")
                    && !scheme.equals("trojan") && !scheme.equals("ss"))
                throw new IllegalArgumentException("Supported formats: VLESS, VMess, Trojan and Shadowsocks");
            String host = uri.getHost();
            int port = uri.getPort();
            if (scheme.equals("vmess")) {
                if (value.length() < 20) throw new IllegalArgumentException("Invalid VMess link");
                return new Result("VMess", "VMess server", "", -1);
            }
            if (host == null || host.trim().isEmpty() || port < 1 || port > 65535)
                throw new IllegalArgumentException("The server address or port is invalid");
            if ((scheme.equals("vless") || scheme.equals("trojan")) &&
                    (uri.getUserInfo() == null || uri.getUserInfo().isEmpty()))
                throw new IllegalArgumentException("The server credential is missing");
            String fragment = uri.getFragment();
            String label = fragment == null || fragment.trim().isEmpty()
                    ? scheme.toUpperCase(Locale.ROOT) + " server"
                    : Uri.decode(fragment);
            return new Result(scheme.toUpperCase(Locale.ROOT), label, host, port);
        } catch (java.net.URISyntaxException e) {
            throw new IllegalArgumentException("The share link is malformed");
        }
    }
}
