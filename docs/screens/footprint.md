# Footprint

**Code:** `ui/footprint/FootprintScreen.kt`, `FootprintCards.kt` and `FootprintViewModel.kt`. Aggregation is pure (`data/WritingStatsAggregator.kt`); layout persistence is `service/FootprintLayoutStore.kt`.

**Flow:** a time-based writing dashboard, not a place tree. Six cards are available: totals, streak, time of day, weekday, last 12 months and best months. Cards can be hidden, resized (within each card’s allowed sizes) and moved up/down from the “Customize” sheet; layout is stored per device and survives restart, but is not exported in backups. No year/place filters.

**Data:** aggregates `day_key`, `start_time_utc` and `content_json` only. Days are distinct diary days; blocks are edit-block rows; characters are non-whitespace code points from body text (location cards and images excluded); locations count `style=location` parts and de-duplicate by region/name/coordinates. Streaks use `day_key`; hours and weekdays use the local zone; weekdays follow `week_start`. Month cards always include 12 months, including empty months. “Best months” uses a cross-year average only when at least two years are covered, otherwise marks the sample as insufficient.

**Loading/performance:** rows are read on IO, aggregated on `Dispatchers.Default` with a generation token; old values stay visible while a 2dp progress bar runs. The 10k-block regression test measures the aggregator (about 94ms on the development host, budget 150ms).

**Responsive/accessibility:** 4-column grid, content max 720dp; no tablet-specific split. Each card is one semantic node with a spoken summary; the customize sheet uses switches, size menus and up/down buttons as the accessible path (drag reordering is not required). Charts grow once on appearance and respect reduce-motion.
