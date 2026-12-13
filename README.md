# JustGDiary

## 项目入口

- 维护与协作约定：[`AGENTS.md`](AGENTS.md)
- Android 架构与模块职责：[`docs/architecture.md`](docs/architecture.md)
- 页面设计和交互说明：[`docs/screens/`](docs/screens/)
- 发布、签名与 APK 校验：[`docs/release.md`](docs/release.md)
- 文档索引：[`docs/README.md`](docs/README.md)
- 2.0 更新规划：[`TODO-2.0.md`](TODO-2.0.md) · [`docs/plans/2.0/`](docs/plans/2.0/README.md)

日记应用 **[JustADiary](../JustADiary)** 的 Android 版本。**2.0 是 clean break**：数据库 schema v5、`.jdiary` formatVersion 2，不兼容 1.x 数据库/备份/设置，也不承诺与 iOS 旧格式互导。安装 2.0 前请卸载 1.x 或清除应用数据；旧 `.jdiary` 会被明确拒绝。

> **当前状态（2026-12-13，2.0.4 / versionCode 18）**
> 下载：[JustGDiary 2.0.4](https://github.com/SeanCSLegion/JustGDiary/releases/tag/v2.0.4) · APK 资产 `JustGDiary-2.0.4.apk`
> 当前功能与交互见 **[`docs/app-current-state.md`](docs/app-current-state.md)**，架构见 [`docs/architecture.md`](docs/architecture.md)，逐屏说明见 [`docs/screens/`](docs/screens/)。
> 本地 `./gradlew clean assembleDebug testDebugUnitTest` 通过，**660 条 JVM 单测（含 Robolectric）**全绿；
> 另有 `verify_sqlite_schema.py`、`verify_backup_interop.sh`、`verify_docs.py` 三个独立校验脚本。
> 已在 Pixel 10 Pro AVD 上走查竖屏/横屏/深色与编辑器、阅读、分享流程；证据与后续补充见 `docs/ui-audit/2.0/`。

**2.0 主要变化**

- **2.0.4 图片与地点修正**：首页/阅读统一图片卡（多图正方形横滑，单图原始比例），全屏预览支持双指缩放、双击原始大小/全屏，并按原分辨率解码；地点捕获加反地理编码/整条链路超时，取不到时一定结束转圈；编辑区滚动只回收越界偏移，不再把用户滚到的位置弹回光标。
- **2.0.3 细节修复**：首页周视图地点卡与阅读页统一外观；编辑态地点卡去掉右箭头与精度标签；精确/街道档补上区县；编辑输入区固定高度并修正滚动回弹；图片全屏预览真正占满状态栏/刘海区域。
- **2.0.2 卡片体验**：地点/图片卡改为编辑器里的独立行（不参与段落样式、光标不进卡片、下一行样式不被改写）；一次选多张图合成一张横向滑动图片卡，点图全屏翻页，分享长图只取每组第一张；地点卡点击循环显示精度，长按打开卡片菜单。
- **地点改为正文卡片**：编辑顶栏「插图 / **插入地点** / 保存」；点卡片改显示精度，记录事实不因改精度而丢失；阅读/首页/分享按同一张卡渲染。移除自动定位、片段地点抬头与「放弃修改」。
- **退出编辑**改为返回时二选一：保留草稿 / 舍弃；点外部/系统返回继续编辑。
- **设置隐私化**：删除自动地点/默认精度/分享位置精度；新增「隐私」卡（定位权限常驻 + 分享时显示时间）。分享按卡片当前显示精度，且长图与文字一致。
- **足迹重做**：时间维度写作 dashboard（累计/连续/时段/星期/最近 12 个月/月度之最），支持显隐、尺寸、上下移动，布局本机持久化。
- **搜索重做**：删除地点筛选；搜索框、时间筛选、条件摘要与结果列表重排；关键词提交/删除/清空逻辑不变。
- **数据清理**：`edit_block` 7 列、无 `diary_flag`/无地点列；旧库破坏式重建，旧备份拒绝导入。

规划与决策记录见 [`TODO-2.0.md`](TODO-2.0.md) 与 [`docs/plans/2.0/`](docs/plans/2.0/README.md)；历史里程碑见 [`docs/migration-progress.md`](docs/migration-progress.md)。

## 关键约定

当前版本：Android **2.0.4 (18)**，版本来源见 [`version.properties`](version.properties)。2.0.4 是 2.0.x 功能更新，**可直接覆盖安装 2.0.3 / 2.0.2 / 2.0.1**，数据与 `.jdiary` 备份格式不变。


| 项目 | 约定 |
| --- | --- |
| 应用包名（applicationId） | `com.cov.justdiary` |
| 与 1.x 的关系 | **clean break**：不迁移数据库/备份/设置；旧 `.jdiary` 明确拒绝 |
| minSdk / targetSdk / compileSdk | 33 / 36 / 37 |
| 设计语言 | **Material 3 + 动态取色（Material You）+ 底部 NavigationBar**；不模仿 iOS 的 Liquid Glass，界面按 Google 规范重新设计，只对齐功能、交互与动画（详见 [`docs/android-design/01-design-system.md`](docs/android-design/01-design-system.md)） |
| 方向 | 手机竖屏与横屏均支持；布局按窗口宽高与安全区自适应，不按设备类别分支 |
| 第三方 UI 库 | **零**（不引入任何玻璃/模糊库；柱状图等自绘） |
| 默认分支 | `main` |

## 技术栈

| 项 | 版本 / 说明 |
| --- | --- |
| Kotlin | 2.4.20（**AGP 9 内置 Kotlin 支持**，不应用 `org.jetbrains.kotlin.android`） |
| AGP / Gradle | 9.5.1 / 9.7.1（wrapper 走华为镜像 + sha256 校验） |
| Compose | BOM 2026.09.00，material3 1.4.0 |
| JDK | 17（本机用 Android Studio 自带的 JBR 25 编译，见下） |
| 数据库 | `SQLiteOpenHelper` + **裸 SQL**（不用 Room：schema/迁移要可审计、可测试） |
| 后台任务 | WorkManager（每日提醒）；无精确闹钟权限 |
| 定位 | 运行时探测 GMS：有 Play services 走 `FusedLocationProviderClient`，否则退原生 `LocationManager` |
| 单测 | JUnit4 + **Robolectric**（数据层与备份链路的运行时验证） |

## 构建与验证

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"   # 本机无系统 JDK

./gradlew clean assembleDebug testDebugUnitTest   # 编译 + 660 条 JVM 单测（含 Robolectric）
./gradlew :app:connectedDebugAndroidTest          # 7 条 instrumented（需已启动模拟器/真机）
./gradlew :app:assembleRelease                    # 签名配置见 docs/release.md；R8 + 资源压缩
python3 tools/verify_release_apk.py app/build/outputs/apk/release/app-release.apk  # 验签 / 包名 / 版本

# 三个独立校验脚本
python3 tools/verify_sqlite_schema.py    # 从 Kotlin 源码抽出 2.0 DDL，用宿主 sqlite3 真跑一遍
bash    tools/verify_backup_interop.sh   # 2.0 fixture 结构 + 旧备份拒绝（Robolectric）
python3 tools/verify_docs.py             # 测试计数 / 文档事实 / release 配置的静态校验
```

CI：`.github/workflows/android.yml`（单测 + 校验脚本 + API 35 模拟器 instrumented）。

> 第一次跑 Robolectric 需要下载 `android-all-instrumented`（约 100MB）。
> `app/build.gradle.kts` 已把 `robolectric.dependency.repo.url` 指到阿里云镜像
> （直连 `repo1.maven.org` 在本机网络下会被 TLS 重置）。

## 目录结构

```
JustGDiary/
├── app/src/main/java/com/cov/justdiary/
│   ├── app/          # Application、AppContainer（手工 DI）、MainActivity、LaunchIntent、DebugFlags
│   ├── model/        # 纯模型：AppSettings、DiaryModels、DateUtil、ContentPart（content_json 编解码）
│   ├── data/         # DiaryRepository、SearchSql、WritingStatsAggregator、FootprintLayout、ShareLayout、db/
│   ├── service/      # 平台服务：Location、LocationCardRules、Reminder、Backup、ZipArchive、MediaStore、FtsSegment …
│   ├── ui/           # adaptive / home / diary / footprint / search / settings / root / components / theme
│   └── ...
├── app/src/test/     # JVM 单测（含 golden file 与 Robolectric 运行时验证）
├── docs/             # 迁移方案、进度记录、逐页源码分析报告
└── tools/            # 两个独立校验脚本（SQL schema、跨端备份互通）
```

## 架构上的两条主线

1. **纯逻辑下沉，平台细节注入**。日历数学、分享长图版式、编辑模型、足迹聚合、搜索筛选、
   提醒排期、设置副作用、版面判定，全部是不依赖 Android/Compose 的纯函数或纯数据，
   因此可以在 JVM 上逐条断言（这也是 668 个测试里绝大多数能存在的原因）。
   平台相关的部分（`Geocoder`、`Spannable`、`WorkManager`、SAF、Canvas 绘制）放在 `service/` 与外层 `ui/`。
2. **跨端契约冻结**。表名/列名/字符串取值/`content_json` 字节/zip 布局/`settingsJson` 的 12 个键
   都不允许"顺手改干净"：`.jdiary` 必须双向互通。为此专门用真实 iOS 源码编译出的产物当测试夹具
   （`app/src/test/resources/golden/`），并保留了两处看起来很别扭、但**故意**与 iOS 一致的差异
   （例如 `region1` 在"记录新位置"与"回填历史"两条路径上规则不同）。

## 已验证 / 未验证

**已验证**（都有可复现的命令）

- 编译：`clean assembleDebug` 通过；
- 单元测试：668 条全绿，覆盖日历/morph 数学、编辑模型与编辑器状态机、`content_json` 与 iOS 的字节级一致、
  跨端 zip 布局、搜索筛选、足迹聚合、提醒排期、设置副作用、版面判定的临界值、内联图片尺寸规则；
- **运行时**（Robolectric）：真开一次 SQLite 跑完 v0→v1→v3 迁移链、写入/读回/编辑/删除/搜索、
  `day_key` 重算幂等、`EditorLine` ↔ `Spannable` 往返不丢图、导出→导入的 SKIP/OVERWRITE 两种模式；
- 跨端：用 iOS 真实的 `ZipArchive.swift` 读 Android 写出的 `.jdiary`（15 条断言）。

**已在模拟器上实测**（Pixel 10 Pro AVD，1280 × 2856 @ 480dpi）

- 安装、启动、竖屏 / 横屏 / 深色三种形态的首页版面；
- 日历无障碍：`uiautomator dump` 里 31 个日格节点，`content-desc` 为完整日期，
  `today`/`selected` 状态与 `onClick` 标签齐全；
- 交互：点日期换当日内容、再点已选中日期进日记、上下滑翻月、年历 / 今天 /
  横屏分栏。逐条证据见 [`docs/design-spec.md`](docs/design-spec.md) §8。

**仍未验证**

- morph 动画的**帧率实测**（调试开关 `-slow-morph` / `-morph-log` 已就位）；
- TalkBack **真人走查**（语义已实测存在，但朗读顺序与提示语尚未逐条听）；
- 其余三屏（足迹 / 搜索 / 设置）的横屏与深色只做了目视核对，没有逐条断言；
- 设置页行图标目前取 `material-icons-core` 里语义最近的图标 —— 换成真正的 Material Symbols
  需要 `material-icons-extended`（35.7MB aar，`isMinifyEnabled = false` 下不划算），
  已集中在一处映射里，将来替换只改一个对象。

## 文档

| 文件 | 内容 |
| --- | --- |
| [`docs/app-current-state.md`](docs/app-current-state.md) | **当前应用现状稿（用户可见行为的唯一事实来源）** —— 按界面分类的功能/布局/交互/状态/限制，随每次行为变更更新 |
| [`docs/ui-design-plan.md`](docs/ui-design-plan.md) | 界面设计方案 v2（历史设计意图；与现状稿冲突时以现状稿为准） |
| [`docs/design-spec.md`](docs/design-spec.md) | 首轮界面规范与上机缺陷清单（**部分条款已被 v2 取代**，见 v2 附录 B） |
| [`docs/ios-reference/`](docs/ios-reference) | iOS 侧逐条数值提取（含 `file:line`），供对照实现 |
| [`docs/android-migration-plan.md`](docs/android-migration-plan.md) | 迁移方案（含所有已确认的决策与理由、逐页迁移清单、风险清单） |
| [`docs/migration-progress.md`](docs/migration-progress.md) | 逐里程碑的交付物、验证证据、与 iOS 的差异（含**有意不复制**的 iOS 缺陷清单） |
| [`docs/migration-analysis/`](docs/migration-analysis) | 数据层 / 编辑器 / 首页日历 / 服务与平台的逐行源码分析报告 |

## 环境要求

- Android Studio（本机 2026.1）
- JDK 17+（`app/build.gradle.kts` 的 `sourceCompatibility`/`jvmTarget` 为 17）
- Android SDK：`local.properties` 里的 `sdk.dir`（该文件**不入库**）
