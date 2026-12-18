plugins { id("ash.android.compose") }

android { namespace = "dev.ash.feature.home" }

dependencies {
    implementation(project(":core:designsystem"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.coroutines)
}
