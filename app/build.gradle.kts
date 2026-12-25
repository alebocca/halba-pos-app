plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ai.halba.pos"
    compileSdk = 36

    defaultConfig {
        applicationId = "ai.halba.pos"
        minSdk = 26
        targetSdk = 36
        versionCode = 24
        versionName = "0.4.1"
        // Sandbox di halba: in produzione https://api.halba.ai
        buildConfigField("String", "HALBA_API", "\"https://api.sandbox.halba.ai\"")
    }
    // Un'app per PSP: SDK, firma e store diversi (Stripe Apps on Devices, Adyen Customer Area, myPOS AppMarket)
    flavorDimensions += "psp"
    productFlavors {
        create("stripe") {
            dimension = "psp"
            applicationIdSuffix = ".stripe"
            buildConfigField("String", "PSP", "\"stripe\"")
        }
        create("adyen") {
            dimension = "psp"
            applicationIdSuffix = ".adyen"
            buildConfigField("String", "PSP", "\"adyen\"")
        }
        create("mypos") {
            dimension = "psp"
            applicationIdSuffix = ".mypos"
            buildConfigField("String", "PSP", "\"mypos\"")
        }
    }
    buildTypes {
        // Per i DevKit di Stripe: la sua dashboard accetta solo build non di debug, e per i soli DevKit salta la revisione.
        // Firmata con la chiave di debug di chi compila: mai per i terminali dei negozi, che vogliono la chiave di rilascio
        create("devkit") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { jvmToolchain(17) }

dependencies {
    // Apps on Devices: core (anche il lettore simulato dello sviluppo) e il driver del lettore del terminale (handoff).
    // Non com.stripe:stripeterminal, che porta solo il core: sull'S700/S710 il lettore non si troverebbe
    "stripeImplementation"("com.stripe:stripeterminal-core:6.0.0")
    "stripeImplementation"("com.stripe:stripeterminal-appsondevices:6.0.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.google.zxing:core:3.5.3")
    // Video dello schermo a riposo: loop senza fotogramma nero (REPEAT_MODE_ALL), senza audio
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    // Test JVM (cifratura della Terminal API locale di Adyen): org.json vero, non lo stub di Android
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
