# Called from Rust, by name.
-keep class app.breeze.breeze.Core { *; }
-keep interface app.breeze.breeze.Core$Shell { *; }
-keepclassmembers class * implements app.breeze.breeze.Core$Shell { public *; }
