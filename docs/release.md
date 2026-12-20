# 发布

## 版本

根目录 [`version.properties`](../version.properties) 是版本号唯一来源。每次发布递增 `VERSION_CODE`，并按语义化版本更新 `VERSION_NAME`。当前仓库值为 `2.0.7` / `21`。

## 签名与构建

密钥不入库。复制 `keystore.properties.example` 为本机 `keystore.properties`，或通过 `JUSTDIARY_STORE_FILE`、`JUSTDIARY_STORE_PASSWORD`、`JUSTDIARY_KEY_ALIAS`、`JUSTDIARY_KEY_PASSWORD` 提供签名信息。缺少任一项时 release 产物未签名，不得发布。

```bash
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
python3 tools/verify_release_apk.py app/build/outputs/apk/release/app-release.apk
```

APK 与 AAB 输出在 `app/build/outputs/`。验证脚本检查容器、application ID、版本和签名。更新现有安装时必须使用与已发布版本相同的签名证书。

## GitHub Releases 与应用内更新

更新器读取公开仓库 `SeanCSLegion/JustGDiary` 的 Releases。正式版本标签使用 `v${VERSION_NAME}`，APK 资产命名为 `JustGDiary-${VERSION_NAME}.apk`；可保留 `JustGDiary.apk` 作为固定名兼容资产。发布后通过应用内更新流程确认下载校验和系统安装器升级流程。

可选的国内对象存储镜像已支持。构建前在本机 `local.properties` 设置 `justdiary.updateManifestUrl=https://<bucket>.<endpoint>/justdiary/update.json`（或环境变量 `JUSTDIARY_UPDATE_MANIFEST_URL`），应用会优先读取镜像清单并下载 APK，失败再回退 GitHub。阿里云默认域名禁止匿名下载 `.apk`，所以镜像 APK 的 GET 请求从 2.0.7 起使用 OSS V4 `Authorization` 请求头签名；在应用的“设置 → 关于 → 对象存储镜像凭证”填写只读 RAM AccessKey（只保存在本机，不写入 APK）。首次使用前需开通对象存储；发布时先上传 APK，再上传带 `Cache-Control: no-cache` 的 `update.json`。清单可用下面的命令生成（默认输出 `app/build/outputs/update/update.json`）：

```bash
python3 tools/make_update_manifest.py --base-url https://<bucket>.<endpoint>/justdiary --notes-file release-notes.md
```

完整步骤、成本与待办见 [对象存储镜像下载源](update-source-mirror.md)。

2.x 与 1.x 数据库和备份不兼容。升级或恢复旧数据前应明确提示用户；不要把 1.x 数据迁移描述成受支持的路径。当前 `.jdiary` formatVersion 为 2；数据库 schema v6，接受 v5/v6 的 2.x 备份。

## CI

`.github/workflows/android.yml` 运行 debug 构建、JVM 单测（含备份导入/导出覆盖）、SQLite schema 与文档静态校验，以及设备端测试。签名信息不得用于不可信的 Pull Request 构建。
