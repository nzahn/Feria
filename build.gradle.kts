import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.sqldelight)
}

group = "com.leaveledger"
version = "1.0.0"

kotlin {
    jvmToolchain(21)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        freeCompilerArgs.add("-opt-in=io.github.composefluent.ExperimentalFluentApi")
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

dependencies {
    implementation(compose.desktop.currentOs) {
        exclude(group = "org.jetbrains.compose.material")
        exclude(group = "org.jetbrains.compose.material3")
    }

    implementation(libs.fluent.core)
    implementation(libs.fluent.icons.extended)

    implementation(libs.sqldelight.sqlite.driver)
    implementation(libs.sqldelight.coroutines)
    implementation(libs.sqlite.jdbc)

    implementation(libs.poi.ooxml)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.swing)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
}

sqldelight {
    databases {
        create("LeaveLedgerDatabase") {
            packageName.set("com.leaveledger.db")
            dialect("app.cash.sqldelight:sqlite-3-38-dialect:${libs.versions.sqldelight.get()}")
            schemaOutputDirectory.set(file("src/main/sqldelight/databases"))
            verifyMigrations.set(true)
        }
    }
}

tasks.test {
    useJUnitPlatform()
}

compose.desktop {
    application {
        mainClass = "com.leaveledger.MainKt"

        nativeDistributions {
            targetFormats(
                TargetFormat.Dmg,
                TargetFormat.Pkg,
                TargetFormat.Msi,
                TargetFormat.Exe,
            )
            packageName = "Feria"
            packageVersion = "1.0.0"
            description = "Feria — Lokale HR-Abwesenheits- und Urlaubsverwaltung"
            vendor = "Feria"

            modules(
                "java.sql",
                "java.naming",
                "java.xml",
                "java.desktop",
                "jdk.unsupported",
            )

            macOS {
                bundleID = "com.feria.desktop"
                dockName = "Feria"
                iconFile.set(project.file("src/main/resources/icons/app-icon.icns"))
            }

            windows {
                menuGroup = "Feria"
                upgradeUuid = "8f4b2c1a-7d3e-4a9b-9c2f-5e1d8a3b6c04"
                perUserInstall = true
                shortcut = true
                menu = true
                iconFile.set(project.file("src/main/resources/icons/app-icon.ico"))
            }
        }
    }
}
