<div align="center">

# Breeze

**Your air conditioner, on your phone, without the cloud.**

The Android app for a
[**Breeze Core**](https://github.com/monikapurpl3/breeze-core-native) server:
Midea air conditioners at home, over your own network.

[![License](https://img.shields.io/badge/license-AGPL--3.0-blue)](LICENSE)
[![Latest release](https://img.shields.io/github/v/release/monikapurpl3/breeze?label=release)](https://github.com/monikapurpl3/breeze/releases/latest)
[![APK](https://img.shields.io/badge/APK-aspic-6aa84f)](https://aspic.salataputarica.hr.eu.org/breeze/)
[![Documentation](https://img.shields.io/badge/docs-wiki-8e7cc3)](https://github.com/monikapurpl3/breeze/wiki)

</div>

<p align="center">
  <img src="docs/phone.png" alt="Breeze 3: the living room cooling in the dark theme, the bedroom heating in the light theme, the kitchen drying in AMOLED Black, the timers, and Settings" width="900">
</p>

## Why

The vendor's app sends "make it 23°" to a datacentre and back, to reach a unit in
the same room as you. Breeze asks a server in your own home.

- **One room per screen, swipe to switch.** Everything a unit can do is on it, in
  the colour of what it is doing.
- **It opens with your rooms on it**, as they were last, and is up to date a moment
  later. A tap shows at once, and the unit has done it in three quarters of a second.
- **Everybody sees the same**, in the same moment: what somebody else changes, or a
  program, shows on your screen too.
- **A widget with real buttons**, for the times when even opening an app is too much.
- **Programs that don't need your phone.** Favourites, schedules, temperature curves
  and timers run on the server.
- **Post-quantum logins.** Two private keys that never leave the phone, and nothing
  secret that is ever sent.
- **Quiet.** No beep unless you want one. No account, no analytics, no ads.
- **Small.** 17 MB, and three permissions: the internet, whether there is a network,
  and vibration.
- **In seven languages**, light, dark or black, in your wallpaper's colours or your
  own, °C or °F, and usable with TalkBack.

## Bigger screens

On a tablet or an open foldable the rooms are listed beside the one you are in. A
foldable bent like a book keeps them on either side of the fold, and a phone on its
side shows two columns.

<p align="center">
  <img src="docs/tablet.png" alt="A tablet on its side: the rooms listed beside the kitchen, in AMOLED Black" width="700">
</p>

## Install

Grab the APK from the
[latest release](https://github.com/monikapurpl3/breeze/releases/latest) or from
[aspic](https://aspic.salataputarica.hr.eu.org/breeze/), the project's host:

```bash
adb install -r Breeze-<version>.apk
```

…or copy it to the phone and open it. Android 7 or newer. **Coming from Breeze 2**,
install it over the old one: your servers, logins and settings stay.

The first time, it asks for the server's address and its API key, and shows a code.
Somebody at home says yes to it, on the server or on a phone that is in already. So
each phone has a login of its own, which can be taken back alone.

> **It needs a [Breeze Core](https://github.com/monikapurpl3/breeze-core-native) server** in your home; a Raspberry Pi or an old
> laptop is plenty. Breeze 3 is made for version 5, and works with 4.x too.

## Documentation

Everything lives in the **[wiki](https://github.com/monikapurpl3/breeze/wiki)**:

|  |  |
|---|---|
| [Installing it](https://github.com/monikapurpl3/breeze/wiki/Installing-Breeze) · [Version history](https://github.com/monikapurpl3/breeze/wiki/Version-history) | getting started, and what changed when |
| [The control screen](https://github.com/monikapurpl3/breeze/wiki/The-control-screen) · [Programs](https://github.com/monikapurpl3/breeze/wiki/Programs) | using it day to day |
| [Home-screen widgets](https://github.com/monikapurpl3/breeze/wiki/Home-screen-widgets) | controlling it without opening it |
| [Diagnostics and the Nerd screen](https://github.com/monikapurpl3/breeze/wiki/Diagnostics-and-the-Nerd-screen) · [Multiple servers](https://github.com/monikapurpl3/breeze/wiki/Multiple-servers) | when something's off, and running more than one server |
| [Security](https://github.com/monikapurpl3/breeze/wiki/Security) | what a login is, and where the keys are |
| [Architecture](https://github.com/monikapurpl3/breeze/wiki/Architecture) · [Building and releasing](https://github.com/monikapurpl3/breeze/wiki/Building-and-releasing) | working on it |
| [iOS](https://github.com/monikapurpl3/breeze/wiki/iOS) | what there is for an iPhone |

## Honest limits

It needs a server that somebody runs. It is for **Android only**; everything else has
the server's own web page. From outside your home it takes a VPN or a proxy you set up.
If the server is down, the app can do nothing, and your remote still can. And the units
get into your Wi-Fi through the vendor's app, once.

The full comparison, drawbacks included:
[Compared to NetHome Plus](https://github.com/monikapurpl3/breeze/wiki/Compared-to-NetHome-Plus).

## How it is made

The screens are Kotlin, with Jetpack Compose, and live here. Everything behind them is
Rust, [beside the server](https://github.com/monikapurpl3/breeze-core-native/tree/main/crates/breeze-app), with which it shares the
logins, the rules and the words.

```bash
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo install cargo-ndk
./gradlew assembleRelease       # → app/build/outputs/apk/release/app-release.apk
```

It takes the Android SDK (platform 37.1), NDK 28.2 and JDK 21. More:
[Architecture](https://github.com/monikapurpl3/breeze/wiki/Architecture) · [Building and releasing](https://github.com/monikapurpl3/breeze/wiki/Building-and-releasing).

## License

[AGPL-3.0](LICENSE), same as the server. What it is made of, with every licence, is in
the app under *Settings → Licences*.
