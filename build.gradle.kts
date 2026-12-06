buildscript {
    extra["composeBom"] = "2024.09.00"
    extra["composeCompiler"] = "1.5.15"
    extra["kotlin"] = "1.9.25"
    extra["agp"] = "8.4.0"

    val agp: String = extra["agp"] as String
    val kotlin: String = extra["kotlin"] as String

    dependencies {
        classpath("com.android.tools.build:gradle:$agp")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlin")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.kapt) apply false
}
