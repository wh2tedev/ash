plugins { id("lumen.android.compose") }

android { namespace = "dev.lumen.feature.editor" }

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:workspace"))
    api(platform(libs.sora.bom))
    api(libs.sora.editor)
    implementation(libs.sora.textmate)
    api(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.coroutines)
}
