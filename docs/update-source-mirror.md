# 应用内更新：对象存储镜像下载源

状态：**3.3.5 已发布，待真机验证**。关联 issue：[#31](https://github.com/SeanCSLegion/JustGDiary/issues/31)。

本文记录应用内更新的对象存储镜像方案。更新器先读镜像里的 `update.json` 和 APK；镜像不可用时回退现有 GitHub API。阿里云默认公网域名禁止匿名下载 `.apk`，所以镜像 APK 的 GET 请求使用 OSS V4 `Authorization` 请求头签名，RAM 只读凭证在应用内填写，默认只保存在本机（可用备份口令加密后随 `.jdiary` 备份）。GitHub Releases 保留为备用源。

## 背景与目标

在此改动前，应用内更新完全依赖 GitHub：从 `api.github.com` 读取 latest Release，再用返回的地址下载 APK；检查与下载分别位于 [GitHubReleaseUpdater.kt](../app/src/main/java/com/cov/justdiary/service/GitHubReleaseUpdater.kt) 和 [ReleaseDownloadWorker.kt](../app/src/main/java/com/cov/justdiary/service/ReleaseDownloadWorker.kt)。手机网络访问 GitHub 经常不稳定，检查更新与下载 APK 都可能失败。

目标：

- 对象存储里只放普通静态文件，不引入服务器、数据库、自定义域名或 CDN，也不改 APK 签名。
- 应用先读镜像里的 `update.json`；读不到或清单无效时回退现有 GitHub API。
- 下载按清单中的地址顺序尝试：镜像优先，GitHub 备用。
- 继续校验大小、SHA-256、包名、版本和签名；失败时不能安装。

## 配置

镜像通过构建期配置启用：在本机 `local.properties` 添加

```properties
justdiary.updateManifestUrl=https://<bucket>.<endpoint>/justdiary/update.json
```

或在构建环境中设置 `JUSTDIARY_UPDATE_MANIFEST_URL`（两者同时存在时 `local.properties` 优先）。Gradle 把它的值写入 `BuildConfig.UPDATE_MANIFEST_URL`。未设置时值为空，镜像被跳过，检查更新仍只走 GitHub。`local.properties` 已被 git 忽略，不要提交到仓库。修改后需要重新构建应用。

清单地址必须是 HTTPS；实际 APK 地址的 host 还必须在允许列表内。

## OSS V4 请求头签名

阿里云 OSS 对 2023-08-15 之后创建的 Bucket 有一个平台限制：通过默认公网域名匿名读取 `.apk`（或 APK MIME 类型）会返回 `400 ApkDownloadForbidden`；在 URL 中携带签名也会被拦截。官方允许“在 Header 中包含签名”的访问方式，因此从 2.0.7 起：

- `update.json` 仍然匿名读取（JSON 不受该限制）。
- 把镜像 APK 地址交给下载任务后，用 `OssV4Signer` 生成 OSS V4 请求头：`x-oss-date`、`x-oss-content-sha256: UNSIGNED-PAYLOAD` 和 `Authorization: OSS4-HMAC-SHA256 ...`。签名的 canonical URI 包含 bucket 名。
- AccessKey 不属于构建产物：在应用的“设置 → 关于 → 更新镜像凭证”中填写 AccessKey ID 和 AccessKey Secret，保存到应用私有 SharedPreferences（`update_mirror_auth`）。它不会写入 APK/GitHub、`local.properties` 或 Android Auto Backup。2.0.9 起可在导出 `.jdiary` 时设置备份口令，把凭证以 PBKDF2-HMAC-SHA256 派生密钥 + AES-256-GCM 加密后写进可选的 `manifest.encryptedMirrorCredentials`；口令不保存，留空不备份凭证。换机导入时输入口令即可恢复，忘记口令则该字段不可解。
- 该凭证应来自一个**只读 RAM 子账号**：自定义策略只允许对 `justdiary/*` 执行 `oss:GetObject`，不要授予写入、删除、列举或其它桶的权限；不要使用主账号 AccessKey。若凭证泄露，可在 RAM 控制台禁用/轮换它。
- 签名依赖手机时钟与 OSS 的时钟偏差；手机时间严重不准会导致 OSS 返回鉴权失败，此时下载会自动尝试候选列表里的 GitHub 地址。没有配置凭证或签名失败也走同样的回退：更新检查仍可读到公开的 JSON 清单，下载则回退 GitHub。
- 只读密钥放在本机比写进公开 APK 安全，但仍不是“绝对安全”：能读取应用私有数据的人（如 root/调试备份）仍可能拿到它；把这个风险限制在只读子账号并设置费用告警。

官方参考：[在 Header 中包含 V4 签名](https://help.aliyun.com/zh/oss/developer-reference/recommend-to-use-signature-version-4)、[报错 ApkDownloadForbidden 怎么处理](https://help.aliyun.com/zh/oss/what-to-do-with-apkdownloadforbidden-reporting-an-error)。

## 文件布局与 `update.json`

对象存储内（路径为示例）：

```text
justdiary/
  update.json
  apk/JustGDiary-2.0.6.apk
  apk/JustGDiary-2.0.5.apk
```

`update.json` 固定在 `justdiary/update.json`，内容示例：

```json
{
  "schema": 1,
  "tag": "v2.0.6",
  "versionName": "2.0.6",
  "versionCode": 20,
  "notes": "更新说明",
  "apks": [
    {
      "url": "https://justdiary.oss-cn-hangzhou.aliyuncs.com/justdiary/apk/JustGDiary-2.0.6.apk",
      "size": 4352000,
      "sha256": "发布脚本计算的 SHA-256"
    },
    {
      "url": "https://github.com/SeanCSLegion/JustGDiary/releases/download/v2.0.6/JustGDiary-2.0.6.apk",
      "size": 4352000,
      "sha256": "发布脚本计算的 SHA-256"
    }
  ]
}
```

当前解析器强制以下约束：

- `schema` 必须为 `1`；`versionName` 只允许最多三段数字（如 `2.0.6`）。
- `tag` 去掉前缀 `v`/`V` 后必须等于 `versionName`；`versionCode` 必须为正数。
- `apks` 至少一项，按优先级排列；每一项的 `url`、`size`、`sha256` 都必须有，且大小、哈希在所有候选中一致。
- URL 必须是 HTTPS，host 只能是清单所在 host、`github.com` 或 `objects.githubusercontent.com`；不接受带用户信息的 URL。
- `sha256` 是 64 位十六进制；`size` 必须不超过 100 MB。

发布约定：APK 路径包含版本号且不复用；`update.json` 的固定路径要设置 `Cache-Control: no-cache`，带版本号的 APK 可长期缓存。

安全边界：清单不是可信根，最终以 APK 的签名证书为准。

## App 流程

1. “检查更新”先取 `update.json`。404、超时、非法 JSON、字段不合法或不安全 URL 都会回退现有 GitHub API；镜像清单成功读取后即以它为准，不再访问 GitHub。
2. 清单路径按 `versionCode` 与已安装的 `longVersionCode` 比较；只有更大才提示更新并显示 `notes`。GitHub API 不提供 Android `versionCode`，回退路径继续按 `versionName` 提示，并在安装前校验 APK 的 `longVersionCode` 大于已安装值。
3. 下载任务拿到有序的候选 URL 列表（去重），按顺序尝试；某个 URL 下载或校验失败会尝试下一个。候选 URL 在使用前仍要过 HTTPS 和 host 允许列表。镜像 host 的 APK GET 请求会带 OSS V4 请求头签名（如果有凭证）；GitHub 地址不签名。
4. 下载后校验大小、SHA-256；校验 APK 包名、`versionName`；当清单提供了 `versionCode` 时还要等于 APK 的 `longVersionCode`，且必须大于已安装的 `longVersionCode`；签名证书必须与当前安装一致。
5. 通过后交给系统安装器。
6. 失败时显示错误，用户可以再次点“检查更新”重试。
7. 设置页所有设置项直接显示在一级列表里，不使用折叠或二级入口；“更新镜像凭证”位于“检查更新”下方。界面文案、`contentDescription` 与语义树都不显示更新源标题或来源值；更新源状态只用于内部回退与诊断日志，下载进度通知也不再显示来源。镜像下载失败并切换到 GitHub 时，内部仍会更新下载任务的活动来源与进度数据。检查结果与下载确认对话框不显示来源。

`ReleaseDownloadWorker` 会传递候选 URL 数组、`versionCode` 和更新源；它仍能读取旧版只带单个 `url` 的排队任务。实现见 [UpdateManifest.kt](../app/src/main/java/com/cov/justdiary/service/UpdateManifest.kt)、[UpdateSource.kt](../app/src/main/java/com/cov/justdiary/service/UpdateSource.kt)、[OssV4Signer.kt](../app/src/main/java/com/cov/justdiary/service/OssV4Signer.kt)、[OssCredentialStore.kt](../app/src/main/java/com/cov/justdiary/service/OssCredentialStore.kt)、[GitHubReleaseUpdater.kt](../app/src/main/java/com/cov/justdiary/service/GitHubReleaseUpdater.kt) 和 [ReleaseDownloadWorker.kt](../app/src/main/java/com/cov/justdiary/service/ReleaseDownloadWorker.kt)。

## 发布流程与一键上传

**不要再用控制台手工上传，发布必须使用一键发布器。** 从 2.0.9 起，提交并推送版本号、release notes 与 `v<versionName>` tag 后，运行：

```bash
./gradlew publishRelease -PnotesFile=docs/release-notes/<versionName>.md
```

`publishRelease` 会运行单测与 release 构建，再调用 [`tools/publish_release.py`](../tools/publish_release.py)。发布器固定按以下顺序执行：

1. 用 `tools/verify_release_apk.py` 验证 APK；生成清单（`tools/make_update_manifest.py`），核对版本、tag 与首个镜像 URL；SHA-256 和大小在后续上传校验时按 APK 字节核对。
2. **先上传 APK** 到 `justdiary/apk/JustGDiary-<versionName>.apk`；使用 V4 签名 GET 核对字节数与 SHA-256。
3. 创建/更新 GitHub Release；核对资产大小与 digest。
4. **最后上传 `update.json`** 到 `justdiary/update.json`，带 `Cache-Control: no-cache`；随后用公开 GET 校验清单哈希、`Cache-Control` 与版本。清单一步失败时旧清单保持有效。
5. 发布器要求干净的工作区、指向 `HEAD` 且已推送到 `origin` 的 tag，并从环境变量或已 gitignore 的根 `.env` 读取独立发布 RAM 凭据。Gradle 任务会先完成单测、assembleRelease、bundleRelease；脚本默认也会跑完整验证，`--skip-tests` / `--skip-build` 只用于重试同一产物。

发布凭据来自独立 RAM 用户 **`JustDiaryPublisher`**（不是 App 的只读下载凭证）：自定义策略只授予 `oss:PutObject` 与 `oss:GetObject`，资源限 `acs:oss:*:*:justdiary-updates-android/justdiary/*`。其 AccessKey 只放在发布机环境变量或根 `.env`（模板 `.env.example`），不要写入 APK/仓库/文档或发到聊天里。完整步骤、变量名和发布后检查见 [`docs/release.md`](release.md)。

首次建好环境、在已安装旧版上确认一次“检查更新”的完整流程即可。后续每次发布都由 `publishRelease` 自动上传 APK 与说明；旧版不认识清单的情况下，这一次仍需先经 GitHub 或 USB 安装支持镜像的版本。

## 开通对象存储（阿里云 OSS 示例）

腾讯云 COS 的步骤相近：创建按量付费 bucket、开启匿名只读、保持匿名写入关闭，并确认默认 HTTPS 域名可用。

1. 注册阿里云账号并完成个人实名认证，在控制台搜索“对象存储 OSS”并开通。选择按量付费，不购买资源包或预留空间。
2. 创建 Bucket：
   - Bucket 名全局唯一，例如 `justdiary-<随机串>`；地域选离你近的中国内地地域。
   - 存储类型选**标准存储**，冗余选**本地冗余**；版本控制可关闭。
   - 读写权限选**公共读**，不要选公共读写。
   - 创建后到 Bucket 的权限控制里确认**阻止公共访问已关闭**。2025 年 10 月后新建的部分 Bucket 默认开启它，只把 ACL 设为公共读会被拦截。
   - 不需要自定义域名、CDN、传输加速或来源（Referer）防盗链；镜像走默认 HTTPS 外网域名即可。某些地域的默认域名在浏览器中会强制下载，这不影响应用通过 HTTPS 获取字节。
3. 在 Bucket 内建立 `justdiary/` 和 `justdiary/apk/` 路径前缀；不要在这里放 AccessKey。
4. 在 Bucket 概览里确认默认访问域名，网页中的一个对象 URL 形式为 `https://<bucket>.<oss-cn-region>.aliyuncs.com/justdiary/update.json`。把该 URL 填到本机 `local.properties` 的 `justdiary.updateManifestUrl`，重新构建并安装新版本。
5. 在访问控制 RAM 中创建只用于下载签名的子账号（开启 OpenAPI 调用访问），添加一条只读策略并创建 AccessKey。把 AccessKey ID / Secret 填到应用“设置 → 关于 → 更新镜像凭证”，不要发到聊天里，也不要提交到仓库。策略示例：

   ```json
   {
     "Version": "1",
     "Statement": [
       {
         "Effect": "Allow",
         "Action": ["oss:GetObject"],
         "Resource": ["acs:oss:*:*:justdiary-updates-android/justdiary/*"]
       }
     ]
   }
   ```

6. 到费用中心设置费用告警和余额告警。

## 成本与后续花费计划

按当前 release APK 约 4 MB 估算；单价以开通时厂商官网实时价格为准。

- 仅按量付费：存储 + 公网下行流量 + 请求，无固定月租。不购买资源包、CDN、VPS 或域名。
- 流量：按约 0.5 元/GB 的公网下行量级，一次下载约 0.002 元（约 0.2 分）；一年 100 次下载约 0.2 元。
- 存储：保留两三个版本、几十 MB，加上请求费，年度合计预计低于 1 元。
- 首次只充值少量余额（例如 10 元，具体以厂商最低要求为准），用于扣费即可。
- 控制：设置月费用告警（例如 1 元）和余额不足告警；发布后核对首月账单，之后每季度查看一次。
- bucket 为匿名只读，链接若被传播会产生持续流量费。告警不是硬性上限；若费用异常，应立即替换/删除清单或停用 bucket，并回退 GitHub 备用源。

## 待办事项

### 仍需手动完成

- [ ] 在手机上从 3.3.4 检查更新到 3.3.5，验证农历标签中的法定节假日与二十四节气（2027-02-06 应为「丁未年春节」、2026-12-22 应为「丙午年冬至」、2026-10-01 应为「丙午年国庆」，并抽检月/年历日格、周条、DayPanel 与 DayCover），以及更新下载、SHA-256、安装和 TalkBack / 大字号 / 深色 / 高对比的基本体验；3.3.5 的 Manual pass 仍 **pending**。
- [ ] 在手机上从 3.3.3 检查更新到 3.3.4，验证农历日期修复（2027-02-06 应为丁未年正月初一、2027-02-07 为初二、2030-02-03 为庚戌年正月初一；并抽检月/年历日格、DayPanel 与日记 DayCover），以及更新下载、SHA-256、安装和 TalkBack / 大字号 / 深色 / 高对比的基本体验；3.3.4 的 Manual pass 仍 **pending**。
- [ ] 在手机上从 3.3.2 检查更新到 3.3.3，验证无描边修订（浅 / 深色卡片与 chip 层次、搜索框 / 设置字段聚焦描边、高对比强描边）、首页年视图底栏上方 12 个月与上下翻年 / 月↔年动画、微小窗口滚动回退，以及 TalkBack、真实高对比、动态色、reduce-motion、2.0× / 320dp / IME；3.3.3 的 Manual pass 仍 **pending**。
- [ ] 在手机上从 3.3.1 检查更新到 3.3.2，验证搜索 Hero 收放 / PageSun 一次性入场、展开态搜索框与 Hero / 筛选卡的 16dp 间距、紧凑态与宽屏间距、足迹卡片 16dp 间距，以及长日记滚动时卡片穿过状态栏下沿、顶栏按钮仍在安全区下方；并复核 TalkBack、真实高对比、动态色、reduce-motion、2.0× / 320dp / IME；3.3.2 的 Manual pass 仍 **pending**。
- [ ] 在手机上从 3.3.0 检查更新到 3.3.1，验证底部导航与日记顶栏真实悬浮 / 内容从其下方滚过、导航 / 设置项 / 其它按钮点击无阴影特效、首页 FAB / Snackbar 避让，以及 TalkBack、真实高对比、动态色、reduce-motion、2.0× / 320dp / IME；3.3.1 的 Manual pass 仍 **pending**。
- [ ] 在手机上从 3.2.0 检查更新到 3.3.0，验证搜索 SearchHero / 紧凑顶栏 / 320dp 左栏、足迹固定六卡 / 8 桶 / 空态、全页品牌 pill，以及 TalkBack、真实高对比、动态色、reduce-motion、2.0×、320dp、IME / 滚动末端；3.3.0 的 Manual pass 仍 **pending**。
- [ ] 在手机上从 3.1.0 检查更新到 3.2.0，验证首页 tonal 胶囊 / secondary 墨条 / 纸卡与 HomeWriteFab、日记 DayCover / 白纸条目 / 无 FAB、编辑器 chrome、2.0× 图标回落、320dp 窄屏、键盘弹出与滚动末端 clearance；3.2.0 的 Manual pass 仍 **pending**。
- [ ] 在手机上从 3.0.1 检查更新到 3.1.0，验证设置页 Expressive 改版、悬浮主导航、底部面板 / 结果对话框、动态色开关、深色、高对比、2.0× 大字号与 reduce-motion 的真机体验；3.1.0 的 Manual pass 仍 **pending**。
- [ ] 在手机上从 3.0.0 检查更新到 3.0.1（确认“更新镜像凭证”直接在“检查更新”下方、无需折叠或二级入口），并验证首页 / 阅读 / 搜索 / 设置、QuickWriteFab 与 3.0.1 组件 / 无障碍修复的真机体验；3.0.0 与 3.0.1 的 Manual pass 仍 **pending**。
- [ ] 在真机上补验 2.0.10 的切后台 / 返回后草稿保存与大文本输入；并导出 / 导入一次带备份口令的 `.jdiary`，验证 2.0.9 起的加密镜像凭证备份 / 恢复（2.0.10 的 Manual pass 仍未完成）。
- [ ] 设置费用告警和余额告警，核对首月账单。
- [ ] 验证：镜像清单不可用时回退 GitHub API；首个下载地址失败后尝试 GitHub 地址；SHA-256 或大小不符时拒绝安装；签名不符时拒绝安装；相同或更旧版本不提示更新；从上一版完整升级成功。
