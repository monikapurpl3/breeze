//! The bridge. Three calls in, two back, and bytes on all of them: what goes
//! over is JSON, or the logins, which are nobody's business on the way.
//!
//! `Core.kt` is the other side.

use std::path::PathBuf;
use std::sync::{Arc, OnceLock};

use breeze_app::{App, Screen, Secrets, Shell};
use jni::objects::{GlobalRef, JByteArray, JClass, JObject, JObjectArray, JString, JValue};
use jni::sys::{jbyteArray, jint};
use jni::{JNIEnv, JavaVM};

static APP: OnceLock<App> = OnceLock::new();

/// The phone's side, from whatever thread the core is on.
struct Phone {
    vm: JavaVM,
    shell: GlobalRef,
}

impl Phone {
    fn call(&self, name: &str, bytes: &[u8]) {
        // The thread stays known to the phone for as long as it lives.
        let Ok(mut env) = self.vm.attach_current_thread_as_daemon() else {
            return;
        };
        let done = env.with_local_frame(4, |env| -> jni::errors::Result<()> {
            let b: JObject = env.byte_array_from_slice(bytes)?.into();
            env.call_method(&self.shell, name, "([B)V", &[JValue::Object(&b)])?;
            Ok(())
        });
        if done.is_err() {
            // It says why in the log, and the core goes on.
            let _ = env.exception_describe();
            let _ = env.exception_clear();
        }
    }
}

impl Shell for Phone {
    fn show(&self, screen: &Screen) {
        self.call("show", &json(screen));
    }

    fn keep(&self, secrets: &[u8]) {
        self.call("keep", secrets);
    }
}

fn json(screen: &Screen) -> Vec<u8> {
    serde_json::to_vec(screen).expect("our own types")
}

/// `start(dir, languages, shell)`: the first screen.
#[unsafe(no_mangle)]
extern "system" fn Java_app_breeze_breeze_Core_start(
    mut env: JNIEnv,
    _: JClass,
    dir: JString,
    languages: JObjectArray,
    shell: JObject,
) -> jbyteArray {
    let go = |env: &mut JNIEnv| -> jni::errors::Result<jbyteArray> {
        let dir: String = env.get_string(&dir)?.into();
        let mut wanted = Vec::new();
        for i in 0..env.get_array_length(&languages)? {
            let l: JString = env.get_object_array_element(&languages, i)?.into();
            wanted.push(env.get_string(&l)?.into());
        }
        let phone = Phone {
            vm: env.get_java_vm()?,
            shell: env.new_global_ref(&shell)?,
        };
        let (app, first) = App::start(PathBuf::from(dir), &wanted, Arc::new(phone));
        assert!(APP.set(app).is_ok(), "started twice");
        Ok(env.byte_array_from_slice(&json(&first))?.into_raw())
    };
    go(&mut env).unwrap_or(std::ptr::null_mut())
}

/// `unlocked(kind, bytes)`: 0 is nothing, 1 what `keep` was last given, 2
/// what Breeze 2.x had, as a JSON object of texts.
#[unsafe(no_mangle)]
extern "system" fn Java_app_breeze_breeze_Core_unlocked(
    env: JNIEnv,
    _: JClass,
    kind: jint,
    secrets: JByteArray,
) {
    let bytes = || env.convert_byte_array(&secrets).unwrap_or_default();
    let secrets = match kind {
        1 => Secrets::Kept(bytes()),
        2 => serde_json::from_slice(&bytes()).map_or(Secrets::Nothing, Secrets::From2x),
        _ => Secrets::Nothing,
    };
    if let Some(app) = APP.get() {
        app.unlocked(secrets);
    }
}

/// `act(action)`, a JSON `breeze_app::Action`.
#[unsafe(no_mangle)]
extern "system" fn Java_app_breeze_breeze_Core_act(env: JNIEnv, _: JClass, action: JByteArray) {
    let bytes = env.convert_byte_array(&action).unwrap_or_default();
    match (APP.get(), serde_json::from_slice(&bytes)) {
        (Some(app), Ok(a)) => app.act(a),
        // A mistake of ours, between the two halves of one app.
        (_, Err(e)) => panic!("not an action: {e}"),
        (None, _) => {}
    }
}
