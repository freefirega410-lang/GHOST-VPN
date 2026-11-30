# GJOST-VPN

A new Android VPN application project.

## Current status

- Android application shell and package structure created.
- GitHub Actions workflow added to build a debug APK.
- Android VPN service entry point declared.
- Xray and standalone SSH engines are **not integrated yet**.
- The connect action remains disabled until a real traffic-forwarding engine is implemented and tested. This avoids showing a false connected state or creating a tunnel that blocks internet access.

## Build

Open the **Actions** tab in GitHub and run **GJOST-VPN Android APK**. When the workflow succeeds, download the `GJOST-VPN-debug` artifact.

## Planned implementation

1. Integrate Xray and validate VLESS traffic routing.
2. Add independent SSH / SSH-over-TLS support.
3. Add import, secure configuration storage, DNS handling, traffic stats, and connection diagnostics.
4. Test on a physical Android device before enabling connection controls.
