buildscript {
    val composeBom: String by extra
    val composeCompiler: String by extra
    val kotlin: String by extra
    val agp: String by extra

    extra["composeBom"] = "2024.09.00"
    extra["composeCompiler"] = "1.5.15"
    extra["kotlin"] = "1.9.25"
    extra["agp"] = "8.4.0"

    dependencies {
        classpath("com.android.tools.build:gradle:$agp")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlin")
        classpath("androidx.navigation:navigation-safe-args-gradle-plugin:2.7.7")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
