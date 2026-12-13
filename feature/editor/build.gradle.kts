plugins { id("lumen.android.compose") }

android { namespace = "dev.lumen.feature.editor" }

tasks.register<Copy>("syncCodeMirrorAssets") {
    from(rootProject.file("editor-web")) {
        include("index.html", "editor.css")
    }
    into(layout.projectDirectory.dir("src/main/assets/editor"))
}

tasks.configureEach {
    if (name == "preBuild") {
        dependsOn("syncCodeMirrorAssets")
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
    implementation(libs.androidx.webkit)
    implementation(libs.coroutines)
    testImplementation(libs.junit)
}
