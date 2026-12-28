# 设置

实现位于 `ui/settings/`。`SettingsViewModel` 协调设置状态，持久化由 `SettingsStore` 管理，系统副作用由应用服务执行。

> **长期规则：设置页不使用折叠、展开或二级菜单。** 所有设置项直接显示在一级列表里；不需要给用户看的内容应当实际删除，而不是藏起来、收进“高级”或二级入口。

设置覆盖语言、主题、动态取色、周起始日、记录时间、历史编辑/删除、定位隐私、提醒、数据备份与应用信息，全部直接显示在一级列表中，没有折叠或二级入口。关于分组依次显示“检查更新”和“更新镜像凭证”（可选，只读 AccessKey）；凭证保存在本机应用私有存储，只用于更新镜像 APK 的 OSS V4 请求头签名，未配置或无法使用时更新回退 GitHub。更新检查的状态只显示在“检查更新”行；更新源标题和来源值不进入界面文案、`contentDescription` 或语义树，只保留在内部回退/诊断逻辑中，下载进度通知也不显示来源。

存储占用只显示一个总大小（“共 X” / “Total X”），不显示日记、图片、备份的分类明细；`StorageUsage` 的分项统计、数据库统计与孤儿图清理继续在后台工作。

## 3.1.0 的 Expressive 外观

- `SettingsBody` 使用 `LazyColumn`：顶部全宽 Hero（三容器渐变、自动缩放的标题、“页光”图形与品牌 pill），其下是**通用 / 时间 / 隐私 / 日记 / 提醒 / 数据 / 关于**七张卡片。卡片宽度上限 720dp，在宽屏中居中；Hero 背景保持全宽。设置顺序与行为不变。
- **品牌 pill**：所有页面统一为「页面图标 + JUSTDIARY」、不带版本；设置页使用齿轮图标。完整版本号只在关于卡的“检查更新”行右侧显示，Hero 不再生成/显示版本后缀。
- 卡片色调由 `SettingsCardTone` 决定：通用/隐私/关于为安静纸面卡，时间用 `tertiaryContainer`，日记用 `secondaryContainer`，数据用 `primaryContainer`，提醒开启时用唯一的高对比焦点容器（浅色 `primary`，深色 `primaryContainer`）；提醒关闭后降回安静卡并隐藏时间/通知行，避免留下无用的最大色块。
- 设置页分区卡是少描边规则的参照：普通对比度无静息描边，安静卡用 `quietCard` + 1dp 轻环境阴影，彩色/焦点卡用 `*Container` 且 0dp 阴影；高对比统一 1.5dp 强描边。无描边修订没有反向加重卡片阴影或灰边。
- 通用卡里，动态色 tile 在开启时显示渐变与 6 个角色色点，关闭时改为中性底与品牌三色点；色点只是预览，整行/开关才是操作。颜色角色、形状、间距与字号规范见 [Expressive 设计系统](../../.refactor/expressive-design-system.md) 和 [设置页设计](../../.refactor/expressive-settings-design.md)。
- 数据卡里的“导出备份 / 导入备份”是大按钮；大字号时自动改为上下堆叠。定位状态、通知未授权、存储总量与更新状态继续用可见文字表达，不只靠颜色。
- 页光图形是装饰，不朗读；标题为 heading 语义。设置行整行可点，开关行整行 `toggleable`，Switch 本身不重复获得焦点；`fontScale ≥ 1.5` 时行右侧的值胶囊移到标题下方，避免挤压或截断。

## 弹层与结果

- 语言、主题、周起始日使用底部单选择面板，选项带预览 tile；选中后立即调用原有 setter 并关闭。取消/返回不写回。3.3.3 起未选中选项去掉 1dp 静息描边，使用 `surfaceContainerLow` / 深色 `surfaceContainerHigh` 填充；选中项继续使用 `primaryContainer` + check 并保留状态轮廓，高对比下所有选项为 1.5dp 强描边。
- 提醒时间使用 Material 3 Vibrant TimePicker 底部面板，12/24 小时制跟随系统；保存调用原有提醒时间 setter。
- 导入方式仍是安全跳过 / 破坏性覆盖二选一，破坏性选项使用 `errorContainer` 并在上方保留警告说明；不改变 `ImportMode` 与冲突处理顺序。
- 导出备份口令、导入口令、更新镜像凭证是统一的可滚动表单面板；输入框使用安全输入。3.3.3 起文字字段静息态无描边（`field` 填充），聚焦为 2dp `primary` 状态描边，错误态用 `error`，高对比静息/禁用为 1.5dp 强描边（与搜索框同法）。导入结果、导出/导入失败、更新就绪/失败使用居中结果对话框；更新可用使用可滚动的内容面板；忙碌遮罩不可取消，reduce-motion 时进度环为静态弧。
- 口令/凭证不写日志、不保存明文口令；安全提示（口令不保存、忘记无法恢复、口令错误不导入任何内容、覆盖不可逆）必须保留，不因外观改版弱化。

## 既有数据行为

更新镜像凭证可以选择随 `.jdiary` 备份迁移：导出时设置至少 8 位的备份口令，凭证以 PBKDF2-HMAC-SHA256 派生密钥、AES-256-GCM 加密后写入 manifest 的 `encryptedMirrorCredentials`；口令不保存。留空则只导出日记与设置。导入带密凭证的备份时先选导入方式，再输入口令；留空可只导入日记与设置，口令错误无法恢复凭证且不会导入任何内容。导入设置时还需应用对应的语言、主题和提醒副作用；危险或不可逆的数据操作应先明确告知用户（覆盖导入在“导入方式”里单独用错误色提示）。

导入导出通过系统文件选择器完成；输入备份口令的弹窗在导入之后不持久化口令。旧版本备份格式会被拒绝并说明原因。变更时核对权限拒绝后的入口、跨进程设置恢复、提醒重排和导入失败回滚。设置写入仍走异步提交与设置副作用，不绕过原有 ViewModel/协调器。

## 状态栏、按压反馈与条件行动画（3.1.0 后修补；按压反馈于 3.3.1 更新）

以下改动已进入 `main`，但**没有升版本号、没有打新 tag、没有重新打包**；已发布的 3.1.0 APK 不包含它们。

- **沉浸式顶栏**：设置、搜索、足迹通过 `AppTab.drawsBehindStatusBar = true` 显式 opt-in（设置仍为齿轮品牌 pill + JUSTDIARY）。`RootScreen.tabContentPadding` 只去掉这三个目标页的顶部 Scaffold inset，左右与底部 inset 保留；三个 Hero / 渐变顶栏的全宽背景继续铺到状态栏下，内容在页面内部通过 `WindowInsets.safeDrawing` 的顶部 inset 避让。首页不在此 opt-in 范围，仍由 Scaffold 统一避让状态栏；日记作为独立全屏路由在 3.3.2 起自行处理顶部沉浸（见[日记页说明](diary.md)）。见 [横屏与可变窗口](../landscape-and-foldables.md) 和设计系统 §7.4。
- **按压反馈（3.3.1 起无状态层）**：3.1.0 后曾为设置行、主导航等使用 `ShapedPressFeedback` 让 ripple 贴合圆角容器；3.3.1 按用户要求已全部移除。`JustDiaryTheme` 现在通过 `LocalIndication = NoPressIndication` 与 `LocalRippleConfiguration = null` 全局关闭 ripple / hover / focus 状态层，设置行的整行点击、`Role`、`toggleable` 语义与 48dp 触控区保持不变，按下不再出现任何阴影或明暗特效。卡片静态阴影与选中态不变。规则见设计系统 §6.1。
- **条件行过渡**：写日记提醒开关打开/关闭时，提醒卡的全部语义色（容器、文字、图标、switch、装饰）用 220ms 同曲线过渡；提醒时间行和通知权限行使用 `AnimatedVisibility` 从开关下方展开、向顶部收起并淡入淡出；通知权限单独变化时也过渡。reduce-motion 下颜色与显隐直接落终态。没有把条件内容做成会残留焦点的 `if` 切换。

## 验证索引

- 截图基线：`app/src/screenshotTest/kotlin/com/cov/justdiary/ui/screenshot/C2SettingsPreviews.kt`（设置页 light / dark / 中文 / 高对比 / 2.0×，以及模拟 24dp 状态栏安全区的 Hero 预览）与 `AccessibilityDialogsPreviews.kt`（选项、口令、导入方式、镜像凭证、更新说明、结果、忙碌遮罩；3.3.3 新增设置选项面板浅/深/高对比）。
- 测试：`SettingsBodyInteractionTest`（选项即时回调、整行开关、选项卡 RadioButton 角色、提醒开关与通知权限行的显隐）、`SettingsSimplifiedCopyTest`（无折叠/无更新源、镜像凭证与存储汇总）、`SettingsCardContrastTest`（彩色卡片说明文字对比度）、`SettingsRowsA11yTest`（动作描述本地化）、`BrandPillTest`（三个 Hero 均无版本、关于卡保留完整版本）、`RootTabInsetsTest`（根 padding 只对设置/搜索/足迹去掉顶部 inset）及既有的导入行为测试。
- 主导航（`ExpressiveNavigationBar`）在 `ui/root/`，规范见设计系统 §10.12；设置页不随导航改动改变内容路由。3.3.1 起主导航是根页面覆盖层，不占整行；设置列表视口延伸至导航下方，滚动末端通过 `LocalBottomDockClearance + 24dp` 留白，保证最后一张卡片可完整滚出。
