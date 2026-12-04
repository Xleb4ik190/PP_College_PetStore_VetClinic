// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false

}
buildscript {
    dependencies {
        // Принудительно указываем версию KSP для AGP 9.5.3
        classpath("com.google.devtools.ksp:symbol-processing-gradle-plugin:2.3.6")
    }
}