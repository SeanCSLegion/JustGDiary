# 发布

## 版本

根目录 [`version.properties`](../version.properties) 是版本号唯一来源。每次发布递增 `VERSION_CODE`，并按语义化版本更新 `VERSION_NAME`。当前仓库值为 `2.0.5` / `19`。

## 签名与构建

密钥不入库。复制 `keystore.properties.example` 为本机 `keystore.properties`，或通过 `JUSTDIARY_STORE_FILE`、`JUSTDIARY_STORE_PASSWORD`、`JUSTDIARY_KEY_ALIAS`、`JUSTDIARY_KEY_PASSWORD` 提供签名信息。缺少任一项时 release 产物未签名，不得发布。

```bash
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
python3 tools/verify_release_apk.py app/build/outputs/apk/release/app-release.apk
```

APK 与 AAB 输出在 `app/build/outputs/`。验证脚本检查容器、application ID、版本和签名。更新现有安装时必须使用与已发布版本相同的签名证书。

## GitHub Releases 与应用内更新

更新器读取公开仓库 `SeanCSLegion/JustGDiary` 的 Releases。正式版本标签使用 `v${VERSION_NAME}`，APK 资产命名为 `JustGDiary-${VERSION_NAME}.apk`；可保留 `JustGDiary.apk` 作为固定名兼容资产。发布后通过应用内更新流程确认下载校验和系统安装器升级流程。对象存储镜像下载源尚未实现，设计与待办见 [更新下载源镜像方案与待办](update-source-mirror.md)。

2.x 与 1.x 数据库和备份不兼容。升级或恢复旧数据前应明确提示用户；不要把 1.x 数据迁移描述成受支持的路径。当前 `.jdiary` formatVersion 为 2；数据库 schema v6，接受 v5/v6 的 2.x 备份。

## CI

`.github/workflows/android.yml` 运行 debug 构建、JVM 单测（含备份导入/导出覆盖）、SQLite schema 与文档静态校验，以及设备端测试。签名信息不得用于不可信的 Pull Request 构建。
