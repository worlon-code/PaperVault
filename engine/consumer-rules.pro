# JNA calls into the engine by reflection.
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keep class com.worloncode.papervault.engine.core.** { *; }
-dontwarn java.awt.**
