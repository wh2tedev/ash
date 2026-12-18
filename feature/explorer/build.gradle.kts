plugins { id("ash.android.compose") }

android { namespace = "dev.ash.feature.explorer" }

dependencies {
    implementation(project(":core:designsystem"))
    api(project(":core:workspace"))
    api(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.coroutines)
}
