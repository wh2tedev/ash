// Vendored Sora Editor core. See README.md in this folder.
plugins { id("lumen.android.library") }

android {
    namespace = "io.github.rosemoe.sora"
    defaultConfig { consumerProguardFiles("consumer-rules.pro") }
}

dependencies {
    api(libs.androidx.annotation)
    implementation(libs.androidx.collection)
    testImplementation(libs.junit)
}
