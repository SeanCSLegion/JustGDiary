# 应用内更新：对象存储镜像方案与待办

状态：**待办，尚未实现**。关联 issue：[#31](https://github.com/SeanCSLegion/JustGDiary/issues/31)。

本文记录应用内更新下载源优化方案：用国内按量付费对象存储（阿里云 OSS 或腾讯云 COS，二选一）做静态镜像，放一份 `update.json` 和每个版本的 APK；App 优先从镜像检查更新和下载，GitHub Releases 保留为备用源。实现前，当前行为仍以代码为准。

## 背景与目标

应用内更新目前完全依赖 GitHub：从 `api.github.com` 读取 latest Release，再用返回的地址下载 APK；检查与下载分别位于 [GitHubReleaseUpdater.kt](../app/src/main/java/com/cov/justdiary/service/GitHubReleaseUpdater.kt) 和 [ReleaseDownloadWorker.kt](../app/src/main/java/com/cov/justdiary/service/ReleaseDownloadWorker.kt)。手机网络访问 GitHub 经常不稳定，检查更新与下载 APK 都可能失败。

目标：

- 对象存储里只放普通静态文件，不引入服务器、数据库、自定义域名、CDN 或签名变更。
- 应用先读镜像里的 `update.json`；读不到时回退现有 GitHub API。
- 下载按清单中的地址顺序尝试：镜像优先，GitHub 备用。
- 继续校验大小、SHA-256、包名、版本和签名；失败时不能安装。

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

字段与约束：

- `schema`：清单格式版本，从 1 开始。
- `tag` / `versionName` / `versionCode`：与 GitHub Release 和 APK 的版本信息一致；`versionCode` 是判断新旧的唯一依据。
- `notes`：更新说明，与 GitHub Release 内容一致。
- `apks`：按优先级排列的候选下载地址。第一项为对象存储，第二项为 GitHub Release 资产；每一项都必须指向同一个 APK（大小、SHA-256 相同）。
- APK 路径包含版本号且不复用；`update.json` 固定路径设 `Cache-Control: no-cache`，APK 可长期缓存。
- 清单不是可信根：最终以 APK 的签名证书为准。

## App 流程

1. “检查更新”先取 `update.json`；失败时回退现有 GitHub API，不改变 GitHub 可用时的行为。
2. 只有 `versionCode` 大于已安装版本才提示更新，并显示 `notes`。
3. 下载任务拿到有序的候选 URL 列表，失败时尝试下一个；镜像域名要加入现有 HTTPS 允许列表。
4. 下载后校验大小、SHA-256；校验 APK 包名、`versionName`、`versionCode`（等于清单的 `versionCode` 且大于已安装 `longVersionCode`），并校验签名证书与当前安装一致。
5. 通过后交给系统安装器。
6. 更新检查失败或下载失败要有明确错误并允许重试。

## 待办事项

### 1. 开通并配置对象存储

- [ ] 选择阿里云 OSS 或腾讯云 COS 之一，使用国内地域，开通按量付费。
- [ ] 创建标准存储 bucket：匿名只读，禁止匿名写入，禁止列举文件；只放 `justdiary/` 前缀。
- [ ] 使用默认 HTTPS 地址；不买域名、不开 CDN、不绑定自定义域名。
- [ ] 创建最小权限子账号（仅该前缀的上传/删除/读取权限）；凭据只存本机，不提交、不进 APK。
- [ ] 设置费用告警和余额告警。

### 2. 应用侧

- [ ] 增加 `update.json` 数据模型与读取逻辑；优先读镜像清单，失败时回退现有 GitHub API。
- [ ] 版本比较改用 `versionCode`；只有高于已安装版本才提示更新。
- [ ] 下载任务支持一组候选 URL，按顺序尝试；把镜像域名加入 HTTPS 允许列表，不能信任任意 URL。
- [ ] 保留现有校验，并补充“清单 versionCode 必须等于 APK 的 longVersionCode，且大于已安装 versionCode”的检查。
- [ ] 增加清单解析、回退、下载地址切换和校验拒绝的测试。
- [ ] 实现后同步更新 [release.md](release.md) 的发布步骤。

### 3. 每次发布

- [ ] 继续用 `version.properties` 的版本号构建，并通过 `tools/verify_release_apk.py` 验证签名 APK。
- [ ] 先把 APK 上传到不可变的版本路径，校验公开 URL 的大小和 SHA-256。
- [ ] 最后生成并上传 `update.json`；失败时旧清单仍指向旧版本。继续同步发布 GitHub Release，并把其地址放进清单作为备用。
- [ ] 建议补一个本地发布脚本：读取 `version.properties` 和 APK，计算大小/SHA-256、生成 JSON、上传、校验；只在本地运行，不把存储凭据接入 CI。

### 4. 首次切换与验收

- [ ] 当前已安装版本只认 GitHub；首个支持镜像的版本必须通过 GitHub 或 USB 手动安装一次。
- [ ] 镜像清单不可用时回退 GitHub API。
- [ ] 首个下载地址失败后尝试 GitHub 地址。
- [ ] SHA-256 或大小不符时拒绝安装。
- [ ] 签名不符时拒绝安装；相同或更旧版本不提示更新。
- [ ] 从已安装的上一版完整升级一次。

## 成本与后续花费计划

按 2.0.5 的 release APK 约 4.2 MB 估算；单价以开通时厂商官网实时价格为准。

- 仅按量付费：存储 + 公网下行流量 + 请求，无固定月租。不购买资源包、CDN、VPS 或域名。
- 流量：按约 0.5 元/GB 的公网下行量级，一次下载约 0.002 元（约 0.2 分）；一年 100 次下载约 0.2 元。
- 存储：保留两三个版本、几十 MB，加上请求费，年度合计预计低于 1 元。
- 首次只充值少量余额（例如 10 元，具体以厂商最低要求为准），用于扣费即可。
- 控制：设置月费用告警（例如 1 元）和余额不足告警；发布后核对首月账单，之后每季度查看一次。
- bucket 为匿名只读，链接若被传播会产生持续流量费。告警不是硬性上限；若费用异常，应立即替换/删除清单或停用 bucket，并回退 GitHub 备用源。
