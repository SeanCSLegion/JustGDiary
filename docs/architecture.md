# JustGDiary Android architecture (2.0)

This repository is the Android client. Android interaction and visual presentation follow Google Material 3. **2.0 is a clean break from 1.x**: the database, `.jdiary` format and settings are not compatible with 1.x or the old iOS data contract. Product semantics for 2.0 are defined by `docs/plans/2.0/` and the current-state/screen pages.

## Source ownership

- `app/.../app`: `MainActivity`, startup, deep links and dependency wiring.
- `ui/root`: app shell, four destinations and the full-screen diary route.
- `ui/home`, `ui/diary`, `ui/footprint`, `ui/search`, `ui/settings`: screen composition, screen-only subcomponents and screen ViewModels.
- `ui/components`: genuinely shared Compose components.
- `ui/adaptive`: one window geometry snapshot distributed from the root; branch on current width/height and insets, not device category.
- `ui/theme`: Material 3 color, type, shape and motion tokens.
- `data` and `data/db`: SQLite schema, repositories, content JSON and backup format.
- `model`: persisted and domain data types; `service`: platform/infrastructure operations.

## Separation rules

1. Composables render state and emit actions. ViewModels coordinate state; repositories own queries/persistence; services wrap system APIs.
2. Keep the schema, content JSON and backup format in `data`; do not make screen composables parse or write persisted formats directly.
3. Screen state is owned by its ViewModel or explicit navigation state, never shared through mutable globals.
4. Keep Material 3 controls, 48dp targets, semantic colors and native dialog/sheet/snackbar patterns.
5. Support phone portrait and landscape, including foldable window changes. No tablet-only navigation or layout. See `landscape-and-foldables.md`.

## 2.0 data model

### Database (`JustDiarySchema.VERSION = 5`)

```
diary(id, day_key UNIQUE, summary, search_text, created_utc, updated_utc)
edit_block(id, diary_id, start_time_utc, content_json, search_text, created_utc, updated_utc)
diary_fts(diary_id UNINDEXED, text)  -- FTS5 when available
indexes: idx_block_diary, idx_block_start
```

There is no `diary_flag` (calendar markers query `diary.day_key`) and no location column. Opening a 1.x database triggers a destructive rebuild (`DROP` + 2.0 schema); downgrades throw. See `JustDiaryOpenHelper`.

### Content JSON (`ContentDocument.CURRENT_VERSION = 3`)

A document is `{"parts":[…],"v":3}`. A part may carry `location`:

```json
{"style":"location","location":{
  "accuracyMeters":12.5,"capturedAtUtc":1760000000000,
  "country":"中国","countryCode":"CN","displayPrecision":"exact",
  "latitude":22.5,"longitude":113.9,"placeName":"深圳湾公园",
  "recordedPrecision":"exact","recordedText":"…",
  "region1":"广东省","region2":"深圳市","region3":"南山区",
  "thoroughfare":"滨海大道"}}
```

`recordedPrecision`/`recordedText` are the captured facts; `displayPrecision` only controls rendering. `ContentLocation` fields all have defaults, so malformed/partial content decodes without taking the whole entry down. `ContentFlatten.flattenPart(location)` is empty: location cards never enter search text, summaries or FTS. `DiaryText` renders them as `[地点] …` for copy/share text.

### Backups (`.jdiary` format 2)

`manifest.formatVersion = 2`; the ZIP contains `manifest.json`, `db/just_diary.db` (2.0 schema, `user_version = 5`) and referenced `images/`. Import accepts formatVersion 2 only, validates the database schema/columns and image paths before a single-transaction merge, and rejects old packages with an explicit message. `settingsJson` contains the 11 business keys; layout, search-index version and dynamic-color remain device-local.

## 2.0 feature ownership

- **Cards**: `model/DiaryCard` (sealed location/image card abstraction) + `model/ContentPart` (persisted contract). The editor keeps a card as one atomic row (`ui/diary/EditorLine.card`); in `content_json` a location is still one `style=location` part and an image card is still one `style=image` part per image, so the wire/backup format is unchanged and consecutive image parts are regrouped into one card on read.
- **Location**: `service/LocationCardRules` (pure capture/display rules, including click-to-cycle precision), `service/LocationService` (fix + geocode), `model/ContentPart.ContentLocation` (persisted contract). Editor insertion/deletion/actions: `ui/diary`. Rendering: read/Home/share components.
- **Image gallery**: `ui/diary/ImageGallerySpan` (editor), `ui/diary/DiaryImageGalleryPreview` + read `InlineImageGallery` (pager), `data/ShareLayout` (share image only renders the first image of a consecutive group).
- **Settings/privacy**: `model/AppSettings`, `AppSettingsJson`, `SettingsStore`, `SettingsEffects`; permission state and share-time UI in `ui/settings`.
- **Footprint**: `data/WritingStatsAggregator` (pure), `service/FootprintLayoutStore` (device layout), `ui/footprint` (dashboard/customization).
- **Search**: `data/SearchFilters` / `SearchSql` / `SearchViewModel` / `ui/search`; no location filter or location SQL.

## Screen specifications

- [Home calendar](screens/home.md)
- [Diary read and edit](screens/diary.md)
- [Footprint](screens/footprint.md)
- [Search](screens/search.md)
- [Settings](screens/settings.md)

The Material 3 baseline is in [`android-design/01-design-system.md`](android-design/01-design-system.md). The 2.0 design plan and task-level decisions are in [`plans/2.0/README.md`](plans/2.0/README.md).
