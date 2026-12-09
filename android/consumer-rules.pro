-keep class com.naaammme.hermes.HermesDanmakuBridge {
    native <methods>;
}
-keepclassmembers class * implements com.naaammme.hermes.HermesDrawingCacheFiller {
    android.graphics.Bitmap rasterize(java.lang.String, float, int, float, int);
}
