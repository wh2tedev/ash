plugins { id("lumen.android.application") }

android {
    namespace = "dev.lumen.ide"
    defaultConfig { applicationId = "dev.lumen.ide" }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:workspace"))
    implementation(project(":feature:editor"))
    implementation(project(":feature:explorer"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.coroutines)
}
