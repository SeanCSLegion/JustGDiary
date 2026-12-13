# Diary read and edit

**Code:** `ui/diary/` owns reading, editing, rich-text spans/codec, format actions, location cards, media, page state and sharing. `DiaryPageViewModel` coordinates state and the location-capture operation; persistence stays under `data`, platform services under `service`.

**Flow:** open a date from Home, read its ordered entries, enter edit mode, save or leave with an explicit choice. The edit top bar is **image · insert location · save**; there is no “discard changes” button. Back from a dirty editor opens a two-action dialog: keep draft / discard. Tapping outside or system back on the dialog returns to editing.

**Location cards:** “Insert location” requests permission only when tapped, captures once (8s timeout, reverse-geocode retries), then inserts a card at the caret. The card is content (`ContentLocation` inside `content_json`), not block metadata. Tapping a card in the editor opens its display-precision menu; changing precision never rewrites recorded coordinates, regions or `recordedText`. One entry may contain several cards. Cards render in reading, Home preview and share image/text at the same display precision; plain-text sharing renders `[地点] …`.

**Invariants:** content JSON stores semantic styles, not platform font sizes; v1/v2 documents remain readable, new writes use v3 with an optional `location` object. Reading and editing use the same capped text column. Keyboard changes preserve the caret and keep format controls reachable. Deleting a card is available from its menu; saving/deleting blocks keeps media references consistent. `edit_block` has no location columns.

**Visual/accessibility:** Material 3 top app bar, surfaces and sheets; 48dp actions and TalkBack labels. Each location card is one semantic node (`地点：…；显示精度：…`) with a “change display precision” action; in the editor cards are exposed as virtual accessibility nodes. No tablet-specific presentation. See `android-design/04-diary.md`.
