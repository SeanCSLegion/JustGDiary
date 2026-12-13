# Search

**Code:** `ui/search/SearchScreen.kt` and `SearchViewModel.kt`; FTS query, segmentation and SQL stay in `data`/`service`.

**Flow:** type a keyword, press search/done/go to commit it as a chip, optionally choose a time range, remove one condition or clear all, then open a result at its diary date. Typing alone never queries; an uncommitted input is not a condition. Multiple keywords are AND. Time ranges are all/week/month/year/custom; custom uses the shared date-range sheet. Recent searches are kept locally.

**2.0 changes:** the location quick filter, location picker, location condition chip and all location SQL are removed. Search still indexes body text only; location cards do not produce hits or snippets. Result count is “days found” because results are aggregated per diary day.

**Layout:** portrait: header + 56dp search field + single-row time chips + condition pills + results. Landscape (content width ≥548.5dp and wider than tall): 340dp left column (header/search/time) and results on the right. Conditions remain visible and each can be removed.

**States:** index preparation, loading (progress + skeleton), error with retry, no-condition guide, no results with clear-all, results with 200-item pagination. A stale in-flight query can never overwrite a newer one. Material 3 controls, TalkBack labels and a single live count badge.
