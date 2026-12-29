package app.breeze.breeze

/** The bridge; `core/src/lib.rs` is the other side. */
object Core {
    init { System.loadLibrary("breeze") }

    /** What the core says, on a thread of its own. */
    interface Shell {
        fun show(screen: ByteArray)
        fun keep(secrets: ByteArray)
    }

    @JvmStatic external fun start(dir: String, languages: Array<String>, shell: Shell): ByteArray
    @JvmStatic external fun unlocked(kind: Int, secrets: ByteArray)
    @JvmStatic external fun act(action: ByteArray)
}
