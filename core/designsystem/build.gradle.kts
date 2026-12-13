plugins { id("lumen.android.compose") }

android { namespace = "dev.lumen.core.designsystem" }

dependencies {
    api(platform(libs.compose.bom))
    api(libs.compose.ui)
    api(libs.compose.foundation)
    api(libs.compose.material3)
    implementation(libs.material.symbols.rounded)
}
