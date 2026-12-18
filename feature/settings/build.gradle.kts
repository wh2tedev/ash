plugins { id("ash.android.compose") }

android { namespace = "dev.ash.feature.settings" }

dependencies {
    implementation(project(":core:designsystem"))
    api(project(":core:settings"))
    implementation(libs.androidx.activity.compose)
}
