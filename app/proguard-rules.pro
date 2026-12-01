# Credential Manager (Google ile giriş) - resmi dokümandaki kural
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** {
  *;
}
# kotlinx.serialization DTO'ları
-keepclassmembers @kotlinx.serialization.Serializable class com.rasto.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
