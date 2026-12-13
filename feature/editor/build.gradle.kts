plugins { id("lumen.android.compose") }

android { namespace = "dev.lumen.feature.editor" }

tasks.configureEach {
    if (name == "preBuild") {
        doLast {
            val bundle = file("src/main/assets/editor/index.js")
            check(bundle.isFile) {
                "CodeMirror bundle is missing. Run `cd editor-web && npm ci && npm run build` first."
            }
        }
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:workspace"))
    api(platform(libs.sora.bom))
    api(libs.sora.editor)
    implementation(libs.sora.textmate)
    api(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.coroutines)
}
