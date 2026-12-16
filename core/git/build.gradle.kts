plugins { id("lumen.android.library") }

android { namespace = "dev.lumen.core.git" }

dependencies {
    implementation(libs.jgit)
    testImplementation(libs.junit)
}
