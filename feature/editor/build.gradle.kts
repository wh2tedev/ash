plugins { id("lumen.android.compose") }

android { namespace = "dev.lumen.feature.editor" }

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:workspace"))
    api(project(":core:settings"))
    api(platform(libs.sora.bom))
    api(project(":sora-editor"))
    implementation(libs.sora.textmate) {
        exclude(group = "io.github.rosemoe", module = "editor") // replaced by :sora-editor
    }
    api(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.coroutines)
    testImplementation(libs.junit)
}
