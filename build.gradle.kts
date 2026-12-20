// JustGDiary —— 顶层构建脚本
// 所有版本声明集中在 gradle/libs.versions.toml（唯一版本真源）
plugins {
    alias(libs.plugins.android.application) apply false
    // 注意：AGP 9.0 起内置 Kotlin 支持，**不再需要** org.jetbrains.kotlin.android 插件
    // （见 https://kotl.in/gradle/agp-built-in-kotlin）。
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

// Canonical release publishing entry point. A normal `assembleRelease` only
// builds locally; this task additionally uploads the signed APK, creates the
// GitHub Release, and publishes update.json last. See docs/release.md.
tasks.register<Exec>("publishRelease") {
    group = "release"
    description = "Run the release tests/build, then publish to OSS mirror and GitHub."
    dependsOn(":app:testDebugUnitTest", ":app:assembleRelease", ":app:bundleRelease")
    workingDir = rootDir
    doFirst {
        val notes = providers.gradleProperty("notesFile").orNull
            ?: throw GradleException(
                "Pass -PnotesFile=/path/to/release-notes.md after committing and pushing the v<version> tag.",
            )
        val notesFile = file(notes)
        require(notesFile.isFile) { "Release notes file not found: $notesFile" }
        commandLine(
            "python3",
            file("tools/publish_release.py").absolutePath,
            "--notes-file",
            notesFile.absolutePath,
            "--skip-tests",
            "--skip-build",
        )
    }
}
