# 发布

## 版本

根目录 [`version.properties`](../version.properties) 是版本号唯一来源。每次发布递增 `VERSION_CODE`，并按语义化版本更新 `VERSION_NAME`。当前仓库值为 `2.0.10` / `24`。

## 签名与构建

密钥不入库。复制 `keystore.properties.example` 为本机 `keystore.properties`，或通过 `JUSTDIARY_STORE_FILE`、`JUSTDIARY_STORE_PASSWORD`、`JUSTDIARY_KEY_ALIAS`、`JUSTDIARY_KEY_PASSWORD` 提供签名信息。缺少任一项时 release 产物未签名，不得发布。

```bash
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
python3 tools/verify_release_apk.py app/build/outputs/apk/release/app-release.apk
```

APK 与 AAB 输出在 `app/build/outputs/`。验证脚本检查容器、application ID、版本和签名。更新现有安装时必须使用与已发布版本相同的签名证书。

## 一键发布（唯一发布入口）

**发布不能停在 `assembleRelease`，也不用手动去网页上传。** 从 2.0.9 起，每次发布使用：

```bash
./gradlew publishRelease -PnotesFile=docs/release-notes/2.0.10.md
```

也可以直接调用同一个发布器（默认会重新跑单测和构建）：

```bash
python3 tools/publish_release.py --notes-file docs/release-notes/2.0.10.md
```

流程由 [`tools/publish_release.py`](../tools/publish_release.py) 固定为：

1. 运行单测并构建 `assembleRelease` / `bundleRelease`；校验 APK（`tools/verify_release_apk.py`）、文档、SQLite schema 和备份契约。
2. 用 `tools/make_update_manifest.py` 生成 `app/build/outputs/update/update.json`，填入版本、SHA-256、大小、镜像 URL 和 GitHub 备用 URL。
3. **先上传 APK** 到 `justdiary/apk/JustGDiary-<versionName>.apk`，再用发布凭据做一次 V4 签名 GET，核对字节数和 SHA-256。
4. 创建或更新 GitHub Release，并核对同名资产的 size / digest。
5. **最后上传 `update.json`**（`Cache-Control: no-cache`），检查公开 GET、清单内容和版本。前一步失败时清单不会被更新。
6. 打印 `update.json` / APK / GitHub Release URL 和最终 SHA-256。

Gradle 任务会先跑 `:app:testDebugUnitTest`、`:app:assembleRelease`、`:app:bundleRelease`，然后调用脚本并传 `--skip-tests --skip-build`，避免重复构建。脚本的默认模式同样完成上述检查；`--skip-tests` / `--skip-build` 只用于重试已经通过检查的同一份产物。

运行前必须满足（脚本会检查）：

- 工作区干净；提交本次版本、release notes 等改动。
- 本地 tag `v<versionName>` 指向 `HEAD`，并且同名 tag 已经推到 `origin`。
- 已安装并登录 `gh`（用于 GitHub Release）。
- 这台电脑存在发布用 RAM 凭据（下一节）。

### 发布凭据（与 App 的只读凭证分开）

上传需要的 RAM 子账号是 **`JustDiaryPublisher`**，自定义策略只允许：

- `oss:PutObject`
- `oss:GetObject`

作用于 `acs:oss:*:*:justdiary-updates-android/justdiary/*`。它**不是** App 里填的那把只读 AccessKey；不要把 App 的只读 key 改成可写，也不要复用主账号 AccessKey。

本机把发布凭据保存在仓库根目录的 `.env`（已 gitignore，权限 600），或使用同名的环境变量：

```dotenv
# .env — 只在这台发布机存在，不提交
JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_ID=...
JUSTDIARY_OSS_PUBLISHER_ACCESS_KEY_SECRET=...
```

[`.env.example`](../.env.example) 留有占位模板。脚本按以下顺序读取：环境变量 → `.env` → 失败时退出。**不要把 `.env`、AccessKey Secret 写进仓库、APK、文档或聊天。** 若怀疑泄露，在 RAM 控制台禁用并轮换该 AccessKey。

### 发布后

- 把本次的 APK 大小 / SHA-256 / GitHub Release URL / 发布脚本结果记到 `docs/ui-audit/<version>/release-verification.txt`，并在 [`update-source-mirror.md`](update-source-mirror.md) 更新状态，然后提交、推送。
- 在已安装的上一版本上点“检查更新”，展开“设置 → 关于 → 高级”确认更新源为“更新镜像”，下载、校验、安装成功。若镜像失败，会回退到 GitHub。
- 版本改动、推送 tag 和文档提交可以分开做；不要在发布脚本成功后忘记推送文档更新。

## GitHub Releases 与应用内更新

更新器读取公开仓库 `SeanCSLegion/JustGDiary` 的 Releases。正式版本标签使用 `v${VERSION_NAME}`，APK 资产命名为 `JustGDiary-${VERSION_NAME}.apk`；可保留 `JustGDiary.apk` 作为固定名兼容资产。

对象存储镜像由 `publishRelease` 自动发布。构建前在本机 `local.properties` 设置 `justdiary.updateManifestUrl=https://<bucket>.<endpoint>/justdiary/update.json`（或环境变量 `JUSTDIARY_UPDATE_MANIFEST_URL`），应用会优先读取镜像清单，失败再回退 GitHub。阿里云默认域名禁止匿名下载 `.apk`，所以镜像 APK 的 GET 请求从 2.0.7 起使用 OSS V4 `Authorization` 请求头签名；在应用里填写的只读 RAM 凭证只保存在本机，并可用备份口令加密后写入 `.jdiary` 备份，详见 [`update-source-mirror.md`](update-source-mirror.md)。

`2.x` 与 `1.x` 数据库和备份不兼容；`.jdiary` formatVersion 2 的可选 `encryptedMirrorCredentials` 字段向后兼容旧备份。完整步骤、成本与待办见 [对象存储镜像下载源](update-source-mirror.md)。

## CI

`.github/workflows/android.yml` 运行 debug 构建、JVM 单测（含备份导入/导出覆盖）、SQLite schema 与文档静态校验、发布器 Python 单测，以及设备端测试。签名信息不得用于不可信的 Pull Request 构建。
