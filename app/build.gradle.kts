plugins { id("lumen.android.application") }

android {
    namespace = "dev.lumen.ide"
    defaultConfig { applicationId = "dev.lumen.ide" }
    // PRoot is executed from the native library directory, so it must be extracted.
    packaging { jniLibs { useLegacyPackaging = true } }
}

dependencies {
    implementation("com.github.termux.termux-app:terminal-view:v0.118.0")
    implementation(project(":core:designsystem"))
    implementation(project(":core:workspace"))
    implementation(project(":feature:editor"))
    implementation(project(":feature:explorer"))
    implementation(project(":feature:home"))
    implementation(project(":feature:settings"))
    implementation(project(":core:settings"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.coroutines)
}
