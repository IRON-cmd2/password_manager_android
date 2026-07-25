# رمزبان — قوانین R8/ProGuard

# حذف لاگ‌ها در نسخه‌ی انتشار (بدون لاگ حساس)
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}

# Room
-keep class androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# Kotlin coroutines
-dontwarn kotlinx.coroutines.**

# ViewBinding (generated classes referenced reflectively is not used; keep default)
