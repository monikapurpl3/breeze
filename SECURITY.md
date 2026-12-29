# Security Policy

Breeze is a client that holds credentials for controlling physical devices, so security reports are welcome.

## Reporting a vulnerability

**Please report privately — do not open a public issue.**

Use GitHub's private vulnerability reporting: the repo's **Security** tab → **Report a vulnerability** (or [open a draft advisory](https://github.com/monikapurpl3/breeze/security/advisories/new)). Include what the issue is, its impact, steps/PoC to reproduce, the app version, and your Android version/device.

Please allow a reasonable window to fix before public disclosure. No bounty (hobby project), but credit is gladly given. Server-side issues belong in [breeze-core](https://github.com/monikapurpl3/breeze-core-native/security).

## What the app does with secrets

- **Its two private keys** (Ed25519 and ML-DSA-65) are made on the phone and never leave
  it. They, the API key and a login from 4.x are encrypted with a key in the Android
  Keystore that can't be read out.
- `android:allowBackup="false"` keeps them out of backups.
- **To Breeze Core 5** it only speaks TLS 1.3 with a post-quantum key exchange, and only to
  the server whose key it remembered when it was paired. No secret is ever sent.
- **To 4.x** it signs every request with Ed25519. Without encryption it only speaks to a
  4.x server at a home address, and never sends the API key to one it does not know to be
  that.
- **What was on the screen last** is kept unencrypted, to have something to show at once:
  names of rooms and temperatures, nothing that lets anybody in.

## Scope

In scope: credential handling/leakage, TLS/transport issues, anything that lets another app or party read the stored secrets or control units. Out of scope: issues requiring a rooted/compromised device, and server-side vulnerabilities (report those on breeze-core-native).
