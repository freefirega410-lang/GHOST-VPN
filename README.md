# GHOST VPN

Android VPN client project. The project is being built in small, testable stages.

## Implemented in the repository

- GHOST VPN Android application shell with a dark/red interface.
- Preliminary share-link envelope validation for VLESS, VMess, Trojan and Shadowsocks.
- Local profile storage encrypted with AES-GCM using a non-exportable Android Keystore key.
- The profile UUID / password is not hard-coded into the repository.
- The Connect action remains disabled while the actual VPN data path is unfinished.

## Not implemented yet (do not treat as a working VPN)

- Calling libXray's share-link converter from Android and validating each imported node with the native parser.
- Creating the Android TUN interface and passing its file descriptor into libXray.
- Registering and testing Android socket protection and VPN-aware DNS with libXray.
- Starting/stopping Xray with reliable lifecycle handling.
- DNS, HTTP and real data-plane verification before showing Connected.
- SSH / SSH-SSL / Payload / HTTP proxy engine. These are separate technologies and are not provided by Xray-core.
- Live byte counters, download/upload rates and an ongoing notification with a disconnect action.
- End-to-end tests on a physical Android device.

## Build

Open the Actions tab and run GHOST VPN Android APK. Download the GHOST-VPN-debug artifact only after the workflow completes successfully.

A successful APK build proves only that the Android package compiled. It does not prove that the VPN tunnel works or carries internet traffic.

## Security notes

- Do not commit real VLESS UUIDs, passwords, private keys or subscription URLs.
- Imported profile text is stored encrypted locally by ProfileStore.
- Do not enable the Connect button until the native engine, TUN forwarding, socket protection and real traffic checks are complete.
