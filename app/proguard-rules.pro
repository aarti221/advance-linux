# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /Users/.../build-tools/*/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.kts.

# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Keep classes that may be referenced in layout files or by reflection
-keep class com.nexos.app.** { *; }

# Keep ViewModel classes
-keep class androidx.lifecycle.ViewModel { *; }

# Compose keep rules
-keep class androidx.compose.runtime.** { *; }
-keep class androidx.compose.ui.** { *; }
-keep class androidx.compose.foundation.** { *; }
-keep class androidx.compose.material.** { *; }
-keep class androidx.compose.material3.** { *; }
-keep class androidx.compose.animation.** { *; }

# Shizuku
-keep class moe.shizuku.** { *; }
