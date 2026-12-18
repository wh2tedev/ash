plugins { id("lumen.android.compose") }

android { namespace = "dev.lumen.feature.explorer" }

dependencies {
    implementation(project(":core:designsystem"))
    api(project(":core:workspace"))
    api(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.coroutines)
}
