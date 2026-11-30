# GHOST VPN

A new Android VPN application project.

## Current status

- App branding corrected to **GHOST VPN**.
- GitHub Actions now builds the official Android AAR from [XTLS/libXray](https://github.com/XTLS/libXray) and includes it as an app dependency.
- Android VPN service is declared with foreground-service and notification permissions.
- The VLESS profile supplied for development is VLESS over WebSocket + TLS (port 443, path `/vls`, Host `pub.emarocgenz.store`, ALPN `http/1.1`, fingerprint `chrome`).
- The profile UUID is intentionally not stored in this public repository.
- **The VPN data path is not yet implemented.** The app must not report a successful connection or display fabricated traffic speeds until Xray's TUN file descriptor, socket protection, lifecycle, and traffic verification are connected.

## Build

Open the **Actions** tab and run **GHOST VPN Android APK**. Download the `GHOST-VPN-debug` artifact only after the workflow completes successfully. A successful APK build alone does not mean the VPN tunnel is operational.

## Remaining engineering work

1. Implement Xray share-link parsing and secure, private profile storage.
2. Connect Android `VpnService.Builder.establish()` TUN descriptor to libXray's `runXray` configuration and register socket protection.
3. Implement stop/restart lifecycle and verify DNS + HTTP traffic through the tunnel.
4. Add an ongoing notification with measured download/upload rates and total bytes, plus a disconnect action.
5. Test on a physical Android device before enabling the Connect button.