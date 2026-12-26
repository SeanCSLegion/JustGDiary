# JustGDiary

JustGDiary 是一款本地优先的 Android 日记应用。当前版本为 **2.0.10 (versionCode 24)**，版本号以 [`version.properties`](version.properties) 为准。

## 文档

- [协作与代码约定](AGENTS.md)
- [文档索引](docs/README.md)
- [架构与数据契约](docs/architecture.md)
- [当前功能概览](docs/app-current-state.md)
- [页面说明](docs/screens/)
- [横屏与可变窗口行为](docs/landscape-and-foldables.md)
- [发布与签名](docs/release.md)

## 数据兼容

2.x 与 1.x 数据库和备份格式不兼容。2.x 数据库当前为 SQLite schema v6（2.x 内逐版本事务迁移，保留日记与媒体引用）；`.jdiary` 使用 formatVersion 2，接受 schema v5/v6 的 2.x 备份。1.x 旧数据不会迁移，安装前应使用仍可读取旧数据的应用版本导出或另行保存。

## 技术概要

- Kotlin、Jetpack Compose、Material 3
- SQLiteOpenHelper 与显式 SQL schema
- WorkManager 提醒；SAF 导入导出；Photo Picker 选图
- 应用 ID：`com.cov.justdiary`；最低 Android 版本由 `app/build.gradle.kts` 管理

## 构建

需要 Android SDK 与 JDK 17。设置本机 `local.properties` 后：

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest  # 需要运行中的设备或模拟器
./gradlew :app:assembleRelease
python3 tools/verify_release_apk.py app/build/outputs/apk/release/app-release.apk
```

正式发布不止构建：提交并推送 `v<版本>` tag 后，运行 `./gradlew publishRelease -PnotesFile=<release-notes.md>`，它会自动上传 OSS 镜像、GitHub Release，并在最后发布 `update.json`。发布凭据模板见 [`.env.example`](.env.example)。完整步骤见 [docs/release.md](docs/release.md)；本地 SDK 路径、签名文件和 `.env` 不得提交。
