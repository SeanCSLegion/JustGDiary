# 05 · 2.0 schema、备份与 clean break

> 对应需求一/二的数据部分，以及本轮确认的 **D7：破坏式升级**。  
> 结论：2.0 **不兼容 1.x 数据库、`.jdiary` 与设置**；测试/发布前先卸载旧版，重新安装 2.0。数据库按新模型重建，不做旧列迁移。

---

## 1. 现状与问题

1.5.8 的 `edit_block` 同时承担“内容”和“地点元数据”两类职责：

- iOS 基线列：`loc_text / latitude / longitude / loc_precision / loc_quality / country / country_code / region1..3`；
- Android v4 追加列：`recorded_loc_text / recorded_loc_precision / place_name / thoroughfare / region_meta_version`；
- 另有 `diary_flag` 表，内容就是 `diary.day_key` 的副本。

地点改内容卡后，上述 15 个地点列全部失去来源；`diary_flag` 也可以直接由 `diary.day_key` 查询。继续保留只会让写入路径、备份读取、测试和迁移链持续背债。

**2.0 的选择**：删除这些列/表，按新模型重建；不做旧库迁移，不读旧备份，不保留兼容影子。

---

## 2. 2.0 数据库结构

### 2.1 表

```sql
CREATE TABLE diary (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  day_key TEXT NOT NULL UNIQUE,
  summary TEXT NOT NULL DEFAULT '',
  search_text TEXT NOT NULL DEFAULT '',
  created_utc INTEGER NOT NULL,
  updated_utc INTEGER NOT NULL
);

CREATE TABLE edit_block (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  diary_id INTEGER NOT NULL,
  start_time_utc INTEGER NOT NULL,
  content_json TEXT NOT NULL DEFAULT '{"parts":[],"v":3}',
  search_text TEXT NOT NULL DEFAULT '',
  created_utc INTEGER NOT NULL,
  updated_utc INTEGER NOT NULL
);

CREATE VIRTUAL TABLE diary_fts USING fts5(
  diary_id UNINDEXED,
  text,
  tokenize='unicode61'
);
```

### 2.2 索引

```sql
CREATE INDEX idx_block_diary ON edit_block(diary_id);
CREATE INDEX idx_block_start ON edit_block(start_time_utc);
```

- `diary.day_key` 已有 UNIQUE 约束，足够支撑日历区间查询。
- 删除 `idx_block_country_region` / `idx_block_diary_quality`（地点列已不存在）。
- 不新增“地点索引”：地点是 `content_json` 内容，统计与展示时解析；不参与搜索。

### 2.3 删除清单

| 对象 | 处理 | 原因 |
| --- | --- | --- |
| `edit_block.loc_text` | 删列 | 地点改为内容卡 |
| `edit_block.latitude` / `longitude` | 删列 | 内容卡内保存 |
| `edit_block.loc_precision` / `loc_quality` | 删列 | 内容卡内保存/派生 |
| `edit_block.country` / `country_code` / `region1..3` | 删列 | 内容卡内保存 |
| `edit_block.recorded_loc_text` / `recorded_loc_precision` | 删列 | 内容卡内保存 |
| `edit_block.place_name` / `thoroughfare` | 删列 | 内容卡内保存 |
| `edit_block.region_meta_version` | 删列 | 旧地区修复流程一起删除 |
| `diary_flag` 表 | 删表 | 与 `diary.day_key` 完全重复 |
| `idx_block_country_region` / `idx_block_diary_quality` | 删索引 | 依赖已删列 |

### 2.4 保留的派生列（审计结论）

| 列 | 保留理由 |
| --- | --- |
| `diary.summary` | 搜索结果/首页摘要的现成缓存；删掉后每次都要重算 |
| `diary.search_text` | FTS 重建与 `LIKE` 兜底的来源 |
| `edit_block.search_text` | `diary.search_text` 的分片缓存；写入时生成，避免每次聚合都解析全部 `content_json` |
| `diary.created_utc` / `updated_utc` | 备份、排序、结果时间显示 |
| `edit_block.created_utc` / `updated_utc` | 备份与调试；当前 UI 不直接展示 |

> 这些是“有明确读取点的派生缓存”，不是地点列那种失去来源的字段。2.0 只删**确实无效**的列/表。

**进一步候选（本轮不做）**：

- `diary.summary` 可以改为查询时 `substr(search_text, 1, 40)`，省一列缓存；2.0 先保留，避免同时改搜索/首页/备份三处。
- `day_start_hour` 已是死设置（日界固定本地自然日）；`AppSettingsJson` 里仍保留该键，建议 2.1 再删。
- `edit_block.created_utc` / `updated_utc` 当前主要给备份/调试用；如果确认不再需要，可评估合并到 `diary`。

### 2.5 `user_version`

- 新版本号：`JustDiarySchema.VERSION = 5`。
- `onCreate`：直接建 2.0 schema（不再走 v0→v1→v3→v4 的旧迁移链）。
- `onUpgrade`：检测到旧版本时**不迁移**，直接 `DROP TABLE` 后重建 2.0 schema，并记录一条 `Log.db.w("2.0 clean break：旧库已重建")`。
- 由于测试机重新安装，正常情况下不会走 `onUpgrade`；保留它是为了避免开发机残留旧库时崩溃。
- `onDowngrade`：直接抛异常/重建？建议抛 `SQLiteException` 并让启动错误页提示“请安装 2.0 或清除数据”，避免旧版读到新库后写坏。

> **数据丢失风险**：旧库升级会被清空。发布说明必须写“2.0 需要重新安装/旧数据不迁移”；开发与测试必须先卸载 1.x。

### 2.6 内容格式

- `ContentDocument.CURRENT_VERSION = 3`，新增 `location` 段（见 [01](01-location-card.md)）。
- 2.0 只保证 v3 内容可读；v2 旧内容不再需要兼容。
- `ContentFlatten.parseContent` 可以保留对 v1/v2 的宽松解码（成本低、防坏数据），但**不作为产品承诺**；没有旧数据迁移。

---

## 3. 备份格式 2.0

### 3.1 版本

`.jdiary` 的 `manifest.json`：

```json
{
  "formatVersion": 2,
  "appVersion": "2.0.0",
  "createdAt": "...",
  "settingsJson": "...",
  "imageCount": 0
}
```

- `formatVersion` 从 1 升到 **2**。
- 2.0 只导出/导入 formatVersion 2；读到 1 时明确提示“此备份由旧版本创建，2.0 不支持；请在新版本中重新导出/重新开始”，不要静默导入半套数据。
- 备份内的 DB 是 2.0 schema（7 列 `edit_block` + 无 `diary_flag`）。

### 3.2 导入

- 只接受 2.0 备份；旧包直接失败。
- 导入仍保持单事务、图片先落临时目录、失败回滚（沿用 1.5.8 的原子性设计）。
- `DiaryBackupReads` 不再需要“缺列回落”；按 2.0 列严格读取。
- 导入统计保持：新增/跳过/覆盖天数、块数、图片数。

### 3.3 导出

- `VACUUM INTO` 原样导出 2.0 DB。
- 设置 JSON 只含 2.0 的 11 个业务键（见 [02](02-settings-privacy.md)）。
- 不导出设备布局（足迹卡片顺序/尺寸）。

### 3.4 兼容矩阵

| 场景 | 2.0 行为 |
| --- | --- |
| 1.x 数据库 → 2.0 安装 | 重建空库；旧日记不保留 |
| 1.x `.jdiary` → 2.0 导入 | 拒绝，提示旧格式不支持 |
| 2.0 `.jdiary` → 2.0 导入 | 支持；单事务、可重复 |
| 2.0 `.jdiary` → 1.x / iOS | 不保证；旧版可能因缺少旧列而失败 |
| 2.0 备份 → iOS | **不承诺兼容**；如后续需要，另立跨端格式项目 |

> 这是本轮明确的取舍：先让 Android 2.0 的数据模型干净、可维护；跨端兼容不再是 2.0 的约束。

---

## 4. 代码清理清单

### 4.1 数据层

- [ ] `JustDiarySchema`：删 15 个地点列、`diary_flag`、两个地点索引；`VERSION=5`。
- [ ] `JustDiaryOpenHelper`：删除 v1→v3、v3→v4 迁移函数；`onCreate` 建 2.0 schema；`onUpgrade` 破坏式重建。
- [ ] `DiaryRepository.prepare`：删除 `normalizeDiaryDays`（旧日界迁移）、旧内容迁移与 `diary_flag` 重建；只保留打开库/建 FTS/必要的索引。
- [ ] `DiaryRepository`：
  - 删除 `locText/latitude/longitude/locPrecision/region/recorded*/placeName/thoroughfare` 参数与 SQL 绑定；
  - 删除 `getLocationOptions()`、`allFootprintRows()`、`RegionBackfiller` 相关方法；
  - `getDiaryFlagsRange()` 改为直接查 `diary`；
  - 删除 `INSERT_DIARY_FLAG_IF_ABSENT` / `CLEAR_DIARY_FLAGS` / `REBUILD_DIARY_FLAGS`；
  - `TOUCH_DIARY` 与 `UPDATE_BLOCK_CONTENT` 去掉地点列。
- [ ] `DiaryModels.EditBlock`：删地点字段；保留 `searchText`、时间戳。
- [ ] 删除 `LocRegion` / `LocQuality` / `FootprintRow` / `FootprintNode` 等不再使用的模型（`LocPrecision` 保留，地点卡需要）。
- [ ] `RegionBackfiller` 及其测试删除；`RootScreen` 启动回填删除。

### 4.2 备份层

- [ ] `BackupService` / `BackupModels`：`formatVersion=2`；拒绝 1；严格读 2.0 列。
- [ ] `DiaryBackupReads`：删地点列读取与缺列回落。
- [ ] `tools/make_test_backup.py`：改成 2.0 schema/格式。
- [ ] `tools/verify_sqlite_schema.py`：期望列改为 2.0 的 7 列；表名去掉 `diary_flag`。
- [ ] `tools/verify_backup_interop.sh`：如仍校验旧包，改成“旧包被拒绝”的用例。

### 4.3 文档/测试

- [ ] `docs/architecture.md`、`docs/app-current-state.md`、`docs/screens/*`、`docs/release.md` 更新 2.0 数据模型与“不兼容 1.x”。
- [ ] `DiaryRepositoryRobolectricTest` / `BackupServiceRobolectricTest` 改为 2.0 fixture；删除旧列/旧迁移用例。
- [ ] 新增“旧 `.jdiary` 被拒绝”的用例。
- [ ] 新增“旧库 `onUpgrade` 重建空库”的 Robolectric 用例（如保留 upgrade 路径）。

---

## 5. 实施顺序

1. 先改 schema 与模型（编译会暴露所有地点列引用）。
2. 再改 repository/SQL/备份读。
3. 再改备份格式与工具脚本。
4. 最后删除 `RegionBackfiller`、旧测试、旧字符串。
5. 在干净安装上跑通“新建日记 → 插入地点 → 导出 → 重新安装 → 导入”。

> 因为不做迁移，**不要**再写“兼容影子列”“旧列回填”“旧备份转换”的代码；这些是 1.6 方案的遗留物，2.0 全部删除。

---

## 6. 风险

| 风险 | 影响 | 缓解 |
| --- | --- | --- |
| 升级安装清空旧数据 | 高 | 发布说明明确“先导出/重新安装”；测试机先卸载；开发机可接受 |
| 旧 `.jdiary` 无法导入 | 中 | 明确提示；不静默半导入；如需保留旧日记，先在 1.5.8 里手工抄出/截图 |
| 删列后某处仍读旧列 | 高 | 先改 schema 让编译器报错；全仓 grep `locText/loc_/region_/recorded_` |
| `diary_flag` 删除后首页性能 | 低 | `diary.day_key` UNIQUE 索引直接范围查询；补基准 |
| 备份格式 2 与工具脚本不一致 | 中 | schema/backup 校验脚本同轮改；CI 跑 |
| iOS/旧版读 2.0 备份失败 | 中 | 明确不承诺；文档写清 |
