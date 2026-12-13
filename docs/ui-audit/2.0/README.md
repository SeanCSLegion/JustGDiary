# 2.0 走查证据（2026-12-13）

设备：Pixel 10 Pro AVD（1280×2856 / 480dpi，Android 16）。APK：2.0.1 debug（与 release 同代码，版本号 15）。
截图是**人工驱动**的界面走查记录，不替代自动化测试；自动化覆盖见 `app/src/test` 与 `tools/`。

| 文件 | 覆盖点 |
| --- | --- |
| `home-month-light.png` | 首页月态；无地点抬头 |
| `home-week-light.png` | 周态 + 当日面板；地点卡在正文中紧凑显示 |
| `footprint-light.png` / `footprint-dark.png` | 足迹 6 卡 dashboard；浅色/深色 |
| `footprint-customize-light.png` | 自定义 sheet：显隐/尺寸/上移下移/恢复默认 |
| `footprint-zh-2x-dark.png` | 中文 + 2.0× 字号 + 深色；24 小时轴不裁切 |
| `editor-location-light.png` | 编辑顶栏「插图 / 插入地点 / 保存」；插入结果卡与精度标签 |
| `read-location-light.png` | 阅读态地点卡（无 chevron，精度同卡片） |
| `share-location-light.png` | 分享图按卡片显示精度；分享时间提示；地点卡 compact 渲染 |
| `search-light.png` | 搜索页：无地点筛选；时间筛选单行；条件摘要 |
| `search-landscape-dark.png` | 搜索横屏 340dp 左栏 + 右栏空态 |
| `settings-light.png` | 设置七卡；隐私卡两行 |
| `settings-zh-dark.png` | 中文深色设置；定位权限/分享时间文案 |

## Release 冒烟

- `2.0.1 (15)` release APK 通过 `tools/verify_release_apk.py`；在模拟器上**卸载后干净安装**，首启进入首页并弹出通知权限说明，未出现崩溃（`AndroidRuntime` 无记录）。
-
## 手工走查记录

- 插入地点：Pixel 模拟器（默认位置 Ukiah, CA）授权后一次成功；插入后光标落在卡片下方；点卡片 → 精度菜单（Exact/Street/District/City/Province + Remove location card）；切到 City 后卡片文案与标签同步，坐标/recordedText 未变；「Remove location card」可删除卡片。
- 退出：脏编辑器按返回 → 「Leave editor」两个动作；点外部返回继续编辑；「Keep draft」后再进编辑器恢复草稿；「Discard」清掉草稿。
- 分享：卡片显示 City 时，分享图与复制文字都只出现 City 档地址；分享面板显示「Location is shared at the precision shown on its card」。
- 语言/主题/字号：中文/英文、浅色/深色、1.0×/2.0× 字号、竖屏/横屏分栏均走查；2.0× 下设置值改为标题下方堆叠，足迹 24h 轴改为独立 0/6/12/18/24 刻度，避免截断。
- 未覆盖/有限覆盖：真实权限永久拒绝、定位服务关闭、TalkBack 全流程、旧 `.jdiary` 在真机导入拒绝（由 `BackupRejectionRobolectricTest` 覆盖）、2.0 备份真机 SAF 导入（由 Robolectric 导入导出测试覆盖）。
