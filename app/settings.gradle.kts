rootProject.name = "BeatMyBeat"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    // R8 de AGP 8.13 no lee metadata de Kotlin 2.4+.
    buildscript {
        repositories { google() }
        dependencies { classpath("com.android.tools:r8:9.6.3") }
    }
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

plugins {
    // Descarga el JDK 21 que pide gradle/gradle-daemon-jvm.properties si la máquina no lo tiene
    // (el JDK por defecto del sistema puede ser más nuevo y Gradle 8.14 no corre sobre Java 25).
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":composeApp")