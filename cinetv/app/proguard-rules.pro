# Keep Gson / Retrofit DTO models, generic TypeToken signatures and local history model
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers class * extends com.google.gson.reflect.TypeToken { *; }
-keep class com.pedro.cinetv.data.model.** { *; }
-keep class com.pedro.cinetv.data.local.ContinueWatchingItem { *; }
