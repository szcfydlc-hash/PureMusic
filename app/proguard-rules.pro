# Keep Media3 and audio service classes intact for release builds
-keep class com.puremusic.player.service.PlaybackService { *; }
-keep class androidx.media3.** { *; }

# Keep Monkey's Audio (APE) Media3 extractor, JNI bridge & native callbacks
-keep class io.github.eugenedibtsev.** { *; }
-keep class io.github.eugenedibtsev.media3.ape.** { *; }
-keepclassmembers class io.github.eugenedibtsev.media3.ape.** {
    native <methods>;
    <init>(...);
    *;
}
-keepattributes Exceptions,InnerClasses,Signature
