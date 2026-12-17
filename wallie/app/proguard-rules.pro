# Firestore map document <-> data class bằng reflection
-keep class com.minhtrong67.wallie.Wallpaper { *; }
-keep class com.minhtrong67.wallie.Cat { *; }
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
# Thư viện tham chiếu tới class chú thích / tuỳ chọn không có trên Android: bỏ qua thay vì làm R8 báo lỗi "Missing class"
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.checkerframework.**
-dontwarn kotlin.Unit
