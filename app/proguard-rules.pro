# ProGuard / R8 rules untuk Wirid-Tasbih (com.muz.wiridtasbih)

# Kekalkan komponen Android & titik masuk kemas kini latar belakang
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

# Kekalkan nama fail sumber & nombor baris untuk stacktrace yang berguna tanpa dedah data sulit
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Buang log debug dalam binaan release supaya tiada maklumat runtime terdedah di logcat
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
