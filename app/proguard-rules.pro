# ─── SecureSync Vault — ProGuard rules ───────────────────────────────────────

# Keep line numbers for crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ─── Kotlin ──────────────────────────────────────────────────────────────────
-keep class kotlin.** { *; }
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-keepclassmembers class **$WhenMappings { <fields>; }
-keepclassmembers class kotlin.Lazy { *; }

# ─── Hilt / Dagger ───────────────────────────────────────────────────────────
-keep class dagger.hilt.** { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-keep @dagger.hilt.InstallIn class * { *; }
-keep @javax.inject.Singleton class * { *; }
-dontwarn dagger.hilt.**

# ─── Room ─────────────────────────────────────────────────────────────────────
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# ─── Sugar ORM ────────────────────────────────────────────────────────────────
-keep class com.orm.** { *; }
-keep @com.orm.dsl.Table class * { *; }
-keep class com.securesyncvault.logs.** { *; }
-dontwarn com.orm.**

# ─── Retrofit / OkHttp ───────────────────────────────────────────────────────
-keep class retrofit2.** { *; }
-keep interface retrofit2.** { *; }
-keepattributes Signature
-keepattributes Exceptions
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-keep class okio.** { *; }

# ─── Gson ─────────────────────────────────────────────────────────────────────
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
# Keep all DTOs and domain models used with Gson
-keep class com.securesyncvault.data.remote.dto.** { *; }
-keep class com.securesyncvault.domain.model.** { *; }
-keepclassmembers class com.securesyncvault.domain.model.** { *; }
-keepclassmembers class com.securesyncvault.data.remote.dto.** { *; }

# ─── Firebase ────────────────────────────────────────────────────────────────
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# ─── WorkManager ─────────────────────────────────────────────────────────────
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.CoroutineWorker
-keep @androidx.hilt.work.HiltWorker class * { *; }
-dontwarn androidx.work.**

# ─── Compose ─────────────────────────────────────────────────────────────────
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# ─── Biometric ───────────────────────────────────────────────────────────────
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**

# ─── DataStore ───────────────────────────────────────────────────────────────
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# ─── Coroutines ──────────────────────────────────────────────────────────────
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# ─── Security — never obfuscate crypto classes ────────────────────────────────
-keep class com.securesyncvault.utils.CryptoManager { *; }
-keep class com.securesyncvault.utils.EncryptedData { *; }
-keep class com.securesyncvault.utils.HashedPassword { *; }

# ─── App-specific keeps ───────────────────────────────────────────────────────
-keep class com.securesyncvault.VaultApplication { *; }
-keep class com.securesyncvault.MainActivity { *; }
-keep class com.securesyncvault.service.** { *; }
-keep class com.securesyncvault.workers.** { *; }