# ProGuard / R8 rules for 一日一卦 (offline release build)

# Keep Kotlinx Serialization runtime, serializers, and @Serializable models
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.SerializationKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.github.mossener.dailyhexagram.**$$serializer { *; }
-keepclassmembers class io.github.mossener.dailyhexagram.** {
    *** Companion;
}
-keepclasseswithmembers class io.github.mossener.dailyhexagram.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room database, generated _Impl, entities, and DAOs
-keep class * extends androidx.room.RoomDatabase
-keep class * extends androidx.room.RoomDatabase$Callback
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>(...);
}
-keep class io.github.mossener.dailyhexagram.data.local.** { *; }

# Keep ViewModels instantiated via ViewModelProvider.Factory
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# Compose runtime & Parcelable/SavedState safety
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Keep Glance widget, WorkManager workers, and BroadcastReceivers
-keep class io.github.mossener.dailyhexagram.widget.** { *; }
-keep class io.github.mossener.dailyhexagram.reminder.BootCompletedReceiver { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepclassmembers class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    public <init>();
}
-keep class io.github.mossener.dailyhexagram.data.backup.** { *; }

-dontwarn org.jetbrains.annotations.**
