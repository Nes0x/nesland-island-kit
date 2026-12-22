plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "me.nes0x.islandkit.cards.core"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    api(project(":island-sdk"))
    api(libs.gson)
    implementation(libs.androidx.core.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.json)
    testImplementation(libs.robolectric)
}
