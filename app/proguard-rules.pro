# Keep GeckoView & Gecko native JNI entry points intact under R8
-keep class org.mozilla.gecko.** { *; }
-keep class org.mozilla.geckoview.** { *; }
-dontwarn org.mozilla.**

# Keep Java-WebSocket server classes used by loopback GameSocketBridge
-keep class org.java_websocket.** { *; }
-dontwarn org.slf4j.**
-dontwarn org.java_websocket.**

# Keep our app entry points and diagnostic log categories clean
-keep class io.github.coderleexl.rocoapp.RocoApplication { *; }
-keep class io.github.coderleexl.rocoapp.MainActivity { *; }
