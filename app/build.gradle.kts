plugins {
    alias(libs.plugins.android.application)
    id("therouter")
    id("com.google.devtools.ksp")
    id("com.itg.matrix-slow-method")
}

android {
    namespace = "com.itg.itgtools"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.itg.itgtools"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        dataBinding = true
        viewBinding = true
    }
    packaging {
        jniLibs.excludes.add("**/libtrace-canary.so")
    }
    sourceSets {
        getByName("debug").kotlin.directories.add(
            "build/generated/ksp/debug/kotlin"
        )
        getByName("release").kotlin.directories.add(
            "build/generated/ksp/release/kotlin"
        )
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.recyclerview)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    implementation(project(":outter"))
    implementation(project(":itg-dialog"))
    implementation(project(":practice:componse"))
    implementation(project(":practice:flow"))
    implementation(libs.therouter.router)
    ksp(libs.therouter.apt)
    ksp(project(":itg-ksp-compiler"))
    implementation(project(":itg-ksp-annotations"))
    implementation(project(":itg-ksp-runtime"))
    implementation(project(":monitor:MatrixTraceCanary"))
    implementation(project(":practice:uipe"))
    implementation(project(":practice:coroutinepe"))
    implementation(project(":practice:threadpe"))
    implementation(project(":practice:im"))
}
