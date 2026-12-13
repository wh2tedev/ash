plugins { id("lumen.android.compose") }

android { namespace = "dev.lumen.feature.home" }

dependencies {
    implementation(project(":core:designsystem"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.coroutines)
}
