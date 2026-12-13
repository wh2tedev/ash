plugins { id("lumen.android.compose") }

android { namespace = "dev.lumen.feature.settings" }

dependencies {
    implementation(project(":core:designsystem"))
    api(project(":core:settings"))
    implementation(libs.androidx.activity.compose)
}
