> **GHOST VPN fork notice:** This repository is a modified, open-source fork of [Hiddify](https://github.com/hiddify/hiddify-app). The Android launcher label has been changed to **GHOST VPN**, and a manual Android APK build workflow has been added at `.github/workflows/ghost-android.yml`. The underlying application and protocol engine remain based on upstream Hiddify/sing-box; protocol support is limited to what that upstream version implements. See [LICENSE.md](LICENSE.md) for the applicable license and additional conditions. This fork is not an official Hiddify release.

<div dir="ltr" align=center>

[**فارسی 🇮🇷**](README_fa.md) / [**Русский 🇷🇺**](README_ru.md) / [**简体中文 🇨🇳**](README_cn.md) / [**日本語 🇯🇵**](README_ja.md) / [**Português-BR 🇧🇷**](README_br.md)

</div>
<br>

<p align="center"><img src="https://raw.githubusercontent.com/hiddify/hiddify.com/main/docs/assets/hiddify-app-logo.svg" width=56% alt="Hiddify" /></p>
<br>

<div align="center">

[![GP-Installs](https://img.shields.io/endpoint?color=green&logo=google-play&logoColor=green&url=https%3A%2F%2Fplay.cuzi.workers.dev%2Fplay%3Fi%3Dapp.hiddify.com%26l%3DGoogle%2520Play%26m%3D%24shortinstalls&style=flat-square)](https://play.google.com/store/apps/details?id=app.hiddify.com) [![Downloads](https://img.shields.io/github/downloads/hiddify/hiddify-app/total?style=flat-square&logo=github)](https://github.com/hiddify/hiddify-app/releases/) [![Last Version](https://img.shields.io/github/release/hiddify/hiddify-app/all.svg?style=flat-square)](https://github.com/hiddify/hiddify-app/releases/) [![Last Release Date](https://img.shields.io/github/release-date/hiddify/hiddify-app.svg?style=flat-square)](https://github.com/hiddify/hiddify-app/releases/) [![commits](https://img.shields.io/github/commit-activity/m/hiddify/hiddify-app?style=flat-square)](https://github.com/hiddify/hiddify-app/commits/)
[![YouTube](https://img.shields.io/badge/YouTube-@hiddify-FF0000?style=flat-square&logo=youtube)](https://www.youtube.com/@hiddify) [![Telegram Channel](https://img.shields.io/endpoint?label=Channel&style=flat-square&url=https%3A%2F%2Ftg.sumanjay.workers.dev%2Fhiddify&color=blue)](https://telegram.dog/hiddify) [![Telegram Group](https://img.shields.io/endpoint?color=neon&label=Support%20Group&style=flat-square&url=https%3A%2F%2Ftg.sumanjay.workers.dev%2Fhiddify_board)](https://telegram.dog/hiddify_board/5)

</div>

## What is the Hiddify app?

The Hiddify app is a free, open-source and ad-free proxy and VPN client for **Android, iOS, Windows, macOS and Linux**. It is built on [sing-box](https://github.com/SagerNet/sing-box) and works with almost every protocol and subscription format, so you can use it with any proxy panel, including [Hiddify Manager](https://github.com/hiddify/Hiddify-Manager).

<div align=center>
<img width=90% alt="Hiddify app" src="docs/demo-en.webp">
</div>

## 🚀 Main features

- ✈️ **One app on every device:** Android (phones and Android TV), iOS, Windows, macOS and Linux.
- 🎁 **Free profiles:** connect without a server of your own with the built-in free WARP and Psiphon profiles.
- 🟡 **Many protocols:** VLESS, VMess, Trojan, Reality, Shadowsocks, Hysteria2, TUIC, WireGuard, SSH, AnyTLS and more, with the latest [Xray-core](https://github.com/XTLS/Xray-core) and sing-box features such as [VLESS encryption](https://github.com/hiddify/hiddify-sing-box/blob/v5/docs/hiddify/features/protocols/vless-encryption.en.md).
- 🔗 **Every subscription format:** sing-box, V2Ray (Base64 or plain links), Clash and Clash Meta, with automatic subscription updates.
- 🔍 **Automatic server choice:** the app tests every server and picks the fastest one; you can also choose a server yourself.
- 🛡 **Extra security and proxy unblocker** options for countries with strong filtering, with ready rules for Iran, China, Russia and other regions.
- 🔀 **VPN or proxy mode,** per-app routing on Android, and connection sharing with other devices on your network.
- 📊 **Profile details:** remaining days and data for each subscription.
- 🌍 **30 languages,** dark and light themes.
- 💻 **[HiddifyCli](https://hiddify.com/app/HiddifyCli-guide/)** for servers and computers without a desktop.
- ⭐ **Open source, secure and community driven,** available on the official stores.

## 🛍️ Get it on the stores

<a href="https://apps.apple.com/us/app/hiddify-proxy-vpn/id6596777532?platform=iphone"><img height=50px src="https://github.com/user-attachments/assets/a7c62126-07ce-4f18-8197-bbb672f6d8be" alt="App Store"></a>&nbsp;&nbsp;&nbsp;&nbsp;<a href="https://play.google.com/store/apps/details?id=app.hiddify.com"><img height=50px src="docs/google-play-badge.png" alt="Google Play"></a>&nbsp;&nbsp;&nbsp;&nbsp;<a href="https://apps.microsoft.com/detail/9ndgwm32bnxk" target="_blank"><img height=50px src="https://github.com/hiddify/hiddify-next/assets/125398461/620750bb-4459-41b5-9f86-ba82119345b8" alt="Microsoft Store"></a>

## 📥 Direct download

Files from the [latest release](https://github.com/hiddify/hiddify-app/releases/latest):

<div align=left>
<table>
    <thead align=left>
        <tr>
            <th>OS</th>
            <th>Download</th>
        </tr>
    </thead>
    <tbody align=left>
        <tr>
            <td>Android</td>
            <td>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-Android-universal.apk"><img src="https://img.shields.io/badge/APK-Universal-044d29.svg?logo=android"></a><br>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-Android-arm64.apk"><img src="https://img.shields.io/badge/APK-ARMv8-168039.svg?logo=android"></a><br>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-Android-arm7.apk"><img src="https://img.shields.io/badge/APK-ARMv7-45bf55.svg?logo=android"></a><br>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-Android-x86_64.apk"><img src="https://img.shields.io/badge/APK-x64-96ed89.svg?logo=android"></a>
            </td>
        </tr>
        <tr>
            <td>iOS</td>
            <td>
                <a href="https://apps.apple.com/us/app/hiddify-proxy-vpn/id6596777532"><img src="https://img.shields.io/badge/App_Store-iPhone_and_iPad-0D96F6.svg?logo=apple"></a><br>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-iOS.ipa"><img src="https://img.shields.io/badge/IPA-Universal-c0c0c0.svg?logo=ios"></a>
            </td>
        </tr>
        <tr>
            <td>Windows</td>
            <td>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-Windows-Setup-x64.exe"><img src="https://img.shields.io/badge/Setup-x64-2d7d9a.svg?logo=windows"></a><br>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-Windows-Setup-x64.Msix"><img src="https://img.shields.io/badge/MSIX-x64-0078d7.svg?logo=windows"></a><br>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-Windows-Portable-x64.zip"><img src="https://img.shields.io/badge/Portable-x64-67b7d1.svg?logo=windows"></a>
            </td>
        </tr>
        <tr>
            <td>macOS</td>
            <td>
                <a href="https://apps.apple.com/us/app/hiddify-proxy-vpn/id6596777532"><img src="https://img.shields.io/badge/App_Store-Apple_Silicon-D33A54.svg?logo=apple"></a><br>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-MacOS.dmg"><img src="https://img.shields.io/badge/DMG-Universal-ea005e.svg?logo=apple"></a><br>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-MacOS-Installer.pkg"><img src="https://img.shields.io/badge/PKG-Universal-bc544b.svg?logo=apple"></a>
            </td>
        </tr>
        <tr>
            <td>Linux</td>
            <td>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-Linux-x64.AppImage"><img src="https://img.shields.io/badge/AppImage-x64-f84e29.svg?logo=linux"></a><br>
                <a href="https://github.com/hiddify/hiddify-app/releases/latest/download/Hiddify-Debian-x64.deb"><img src="https://img.shields.io/badge/Deb_Package-x64-FF9966.svg?logo=debian"></a>
            </td>
        </tr>
    </tbody>
</table>
</div>

## ⚙️ Installation and tutorials

Step-by-step guides for every device, with pictures, are on our website:

- [How to install the Hiddify app](https://hiddify.com/app/How-to-install-Hiddify-app/) (Android, iPhone, Windows, macOS, Linux)
- [How to use the Hiddify app](https://hiddify.com/app/How-to-use-Hiddify-app/) (add a profile, connect, choose a server, settings)
- [All app tutorials and videos](https://hiddify.com/app/)

<div align="center">

<a href="https://hiddify.com/app/"><img width="100%" alt="hiddify.com" src="docs/tutorials-en.webp" /></a>

</div>

## 🌎 Translations

The app is available in 30 languages. You can improve a language or add a new one by editing the JSON files in [assets/translations](assets/translations) or with the [Inlang online editor](https://fink.inlang.com/github.com/hiddify/hiddify-app).

## ✏️ Acknowledgements

This fork retains the upstream Hiddify acknowledgements and third-party notices. See the upstream [Hiddify app repository](https://github.com/hiddify/hiddify-app) and [LICENSE.md](LICENSE.md) for full details.
