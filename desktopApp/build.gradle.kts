plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":showcase"))
    implementation(compose.desktop.currentOs)
}

compose.desktop {
    application {
        mainClass = "top.lanrhyme.reve.desktop.MainKt"
    }
}
