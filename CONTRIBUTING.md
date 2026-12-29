# Contributing to Breeze

Thanks for helping. Breeze is two halves, and most changes belong in one of them:

- **The screens**, here: Kotlin and Jetpack Compose.
- **Everything behind them**: Rust, the crate
  [`breeze-app`](https://github.com/monikapurpl3/breeze-core-native/tree/main/crates/breeze-app)
  beside the server. What the app knows, does and says is decided there, and tested there
  against the real server.

## Building it

The Android SDK (platform 37.1), NDK 28.2, JDK 21, and Rust:

```bash
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo install cargo-ndk
./gradlew -Pabis=x86_64 -Pquick assembleDebug     # for an emulator, soon
./gradlew assembleRelease                         # as it is released
```

To work on both halves at once, `core/Cargo.toml` says how to point it at a checkout of
breeze-core-native. To try it without an air conditioner, there is
[breeze-mock](https://github.com/monikapurpl3/breeze-mock).

## Before you open a pull request

- `./gradlew lintDebug` has nothing to say, and it builds.
- Look at it in light, dark and AMOLED Black, with large text, and on something wide.
- Listen to it with TalkBack. Every control says what it is and how it stands.

## What to keep to

- **No logic in the screens.** They draw a `Screen` and say what somebody did. If a screen
  has to decide something, it belongs in the core.
- **No sentence in the Kotlin.** The words are in
  [`breeze-words`](https://github.com/monikapurpl3/breeze-core-native/tree/main/crates/breeze-words),
  in seven languages, and `res/values*/words.xml` is made from them.
- **No colour that is not from the theme**, so that the wallpaper's fit.
- **Nothing that talks to anybody but the server.**
- A new dependency needs a reason, and `core/licences.py` run once more.

## Signing

A release is signed with the key that `key.properties` names. That file and the key are
never committed. Without them, the build is signed as a debug one.

## Security

Privately, please: [SECURITY.md](SECURITY.md).

## License

By contributing you agree that your work is licensed under [AGPL-3.0](LICENSE).
