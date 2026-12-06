buildscript {
    val composeBom: String by extra
    val composeCompiler: String by extra
    val kotlin: String by extra
    val agp: String by extra

    // Initialize extra properties from gradle.properties or defaults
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

allprojects {
    configurations {
        all {
            resolutionStrategy.eachDependency {
                details ->
                    if (details.requested.group == "androidx.compose.compiler") {
                        details.useTarget(
                            details.requested.group,
                            details.requested.name,
                            extra["composeCompiler"] as String,
                            "Force Compose compiler version"
                        )
                    }
            }
        }
    }
}

tasks.register("clean", Delete) {
    delete(rootProject.buildDir)
}
