plugins { id("lumen.android.compose") }

android { namespace = "dev.lumen.feature.scm" }

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:workspace"))
    api(project(":core:git"))
    api(project(":core:settings"))
    api(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.coroutines)
}
