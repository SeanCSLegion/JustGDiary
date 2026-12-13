# Settings

**Code:** `ui/settings/` contains settings sections, rows and dialogs; `SettingsViewModel` owns settings state and routes persistence/system work to services.

**Structure (2.0):** general / time / **privacy** / diary / reminders / data / about.

**Privacy card:** always shows the location-permission row (not granted / denied / approximate / precise / location services off), with the value “stored on this device”. Tapping requests permission or opens app/location settings as appropriate. It also contains “show time in shared image” (`share_show_time`, default on), which affects only shared images. Automatic location and default-location settings are gone; the location-card menu remembers `default_loc_precision` internally. There is no “share location precision” setting; shared images and text use the precision shown on each card.

**Other behaviour:** settings apply immediately where safe; backup import is atomic; an old (formatVersion 1) `.jdiary` is rejected with an explicit message; release APK updates are manual from About. Version comes from the Android build.

**Layout/design:** single-column scroll on phones including landscape; Material 3 controls, dialogs, snackbars and bottom sheets; dynamic color follows the app setting; touch targets at least 48dp. See `android-design/05-search-footprint-settings.md`.
