# AtlasClimateWidget Repository Guide

## Scope

These instructions apply to the entire repository.

## Project purpose

AtlasClimateWidget offers a real Android `AppWidget` and a HOME overlay for portrait Geely
OneOS head units on Android 11. The Android widget is the default. It is a user-built climate widget: a temperature bar, a fan bar and tiles of
climate functions. Package name: `com.mmwtl.atlasclimatewidget`; do not change it without an
explicit migration request. All car access goes through the GInputBridge broadcast API
(`com.salat.gbinder`), except the experimental direct mode below; do not bind ECarX services
any other way. Fuel is shown only in the sensor
line, read as in AtlasAppWidget (`Fuel`).

## Architecture

- `ClimateService` is a foreground service that owns the bridge receiver, the periodic
  `LISTEN_*`/`GET_*` refresh, widget controls and widget redraws. The bridge answers with implicit
  broadcasts, so the service must stay running while widgets exist.
- `WidgetGeometry` splits the widget into full-width strips; `WidgetRenderer` draws each strip as a
  bitmap, stretched (`fitXY`) to the full width even when the host rounds its height; `WidgetViews` stacks the strips with an overlay row of equal-weight touch cells. Android 11
  `RemoteViews` cannot set weights, margins or positions dynamically, so every touch target must sit
  on the equal-cell grid computed by `WidgetGeometry`.
- Direct mode (experimental, on by default, global, in the backup): the System tab's
  «Работать через GInputBridge» switch (`!Prefs.directCar`) selects the bridge; when it is off,
  the service reads and writes
  properties and sensors through `Ecarx`, the head unit's `com.ecarx.xui.adaptapi` reached by
  reflection as FX11 calls it, behind the same `CarLink` as the bridge. The bridge's own car
  functions still go through the bridge, except seat memory on head units with the newer
  seat-position API; without the API the service falls back to the bridge and the status card
  says so. Variants of newer head units (windshield heating id, sunshade zone, tailgate state,
  no blower step, seat memory) are chosen from the API's support answers as in MyGeelyWidgets,
  never from errors or silence (`docs/ginputbridge-contract.md`). Switching links clears the
  store, and bridge broadcasts are ignored while the direct link is active. Test doubles of the API live in the test sources.
- `MainActivity` is the full settings editor with Blocks, Tiles, Look and System tabs pinned under
  the title, as in the widgetkit branches of AtlasAppWidget and AtlasMediaWidget. The widget
  selector and live preview are pinned under the tabs on the three layout tabs and hidden on
  System. Keep fine-tuning controls (card sliders, the list of available functions) in collapsed
  sections; the selected tab survives recreation.
- The System tab's display mode activates the placed Android widgets or the HOME overlay.
  Placed widgets keep their layouts in overlay mode and show a link to the mode picker;
  `WidgetSetupActivity` offers switching back to widget mode when opened while overlay mode is
  active. `ClimateOverlay` uses AtlasAppWidget's window visibility policy, accessibility snapshots,
  usage events and screen/lock checks (hiding behind our own interactive activities such as
  `ClimatePanelActivity` as well), renders an initial frame synchronously before attaching, and
  exposes an optional corner drag handle. The System tab owns overlay permissions, Start/Stop,
  auto-start and visibility rules; the Look tab (under the live preview, when «Оверлей климата» is
  selected) owns its backup-able layout slot's (`Prefs.OVERLAY_ID`) width and auto/manual height in
  pixels, drag handle toggle, anchor corner (preserving screen position on change) and X/Y offsets
  in pixels. It shares `InteractiveClimateView` with the shortcut window for in-place bar drags and
  long-press switch-off. Both render and send commands through `ClimateService`.
- `TileDragLayer` hosts the settings preview and lets the finger drag tiles to reorder them
  (`WidgetConfig.dropTile`); the preview follows each step and the order is saved on release.
  Home-screen widgets cannot be dragged: `RemoteViews` only deliver clicks.
- `WidgetSetupActivity` is the `APPWIDGET_CONFIGURE` dialog (also the launcher's ⚙ reconfigure).
  It edits a copy and saves only on confirm; a widget with reported size counts as reconfigured.
- Settings backup: the card looks like the widgetkit "Импорт и экспорт настроек" card; the buttons
  work as in GInputBridge. Export writes a dated `SettingsBackup` JSON to the cache and sends it
  through the share sheet (`BackupProvider`); import opens the system document picker and replaces
  settings only after confirmation. The app is not a share or open target. `SettingsBackup` holds
  global settings, the template and the placed widgets in id order; widget ids do not survive a
  reinstall, so layouts are restored by position.
- Donations: the accent heart in the title row and the last System card open `DonateDialog`,
  a self-contained window (CloudTips QR code, the link, «Открыть ссылку» only when a browser
  resolves) meant to be copied as is into the other Atlas apps. `ic_donate_qr` is generated by
  `tools/make_donate_qr.py` from the URL; rerun it instead of editing the drawable.
- GStore: the System card before donations recommends GStore for automatic updates and opens
  `GStoreDialog` with the download QR code and link. `ic_gstore_qr` is generated by
  `tools/make_gstore_qr.py`; rerun it instead of editing the drawable.
- `ScrubActivity` is a borderless window placed over a tapped bar (from the host's source
  bounds) that lets the finger drag the value; while it is open the widget draws that strip
  card-only and the window draws content only. The bar fan layout's AUTO column spans both
  fan rows, so it stays with the widget and the window leaves it out. The window covers the bar's
  −, + and AUTO cells too: a touch starting on one sends that button's control and closes the
  window instead of dragging the value to the bar's end. Commands are sent on release. A temperature
  drag shows its value in an untouchable bubble window above the bar, and the widget hides
  that zone's console value meanwhile. The strip is
  hidden only after the window's first frame and restored 300 ms before it closes; `finish()`
  skips the task transition, otherwise the window slides down over HOME.
- Height: the widget always fills its cell (there is no height setting; saved `heightMode` and
  `verticalAlign` fields are ignored). Tile rows grow up to `MAX_TILE_ASPECT`, then card padding,
  so the last card ends at the cell bottom; bars keep their size.
- The sensor line is its own block (`Block.INFO`), the temperature block is only the
  set-temperature bar. Without a car, the line sits left, centred or right (`HeaderAlign`,
  centred by default). With `headerCar` (off by default) the strip becomes an OEM-style side
  card: car on the right, fitted to the space left after measuring the title, readings and status.
  Ignore legacy `headerCarSizePercent`. Keep the soft floor reflection and `headerCarOpacityPercent` 20–100, default 100.
  Silhouette and title follow the global `CarModel` from System settings
  (`car_atlas_*` / `car_preface_*` / `car_cityray_*`). The layout stores the factory finish
  name in `headerCarColor`. Missing or unavailable colours use the model's first finish.
  Metrics stack on the left.
  `HeaderAlign` applies only when the car is off.
  The line shows any of its parts, at least one: cabin temperature, outside temperature, the liters in the tank,
  the sensor's own percent (beside the liters when both are on), the free tank volume from the Fuel Percentage sensor (`Fuel`: value × 0.5 + 4, a 54 l
  tank; at 0 the values become `<4`/`>50`) and the range on fuel (`Hvac.SENSOR_RANGE_FUEL`,
  km; 1 and below show `—`, as in AtlasAppWidget). A line wider than the widget shrinks its font.
  Layouts saved before version 3 kept the line inside the temperature block; they get the line
  block right before the temperature one, each enabled as its old part was.
  A custom formula (System tab, global, in the backup) replaces the default; the tank is the
  formula's larger end over API 0–100. `Prefs.resolved` puts it into the layout, unsaved.
- Fan block: `FanLayout.BAR` (new widgets) follows the climate mode and keeps its height. An
  optional AUTO column (`FAN_AUTO_WIDTH`) spans both rows at the start in both modes, each
  strip drawing its slice. The speed row is −, the levels and +: speeds 1–9 in manual mode, the
  auto-fan presets in AUTO (as many segments as presets, lit up to the active one). Above it a
  `FAN_TOP` row holds the direction buttons in manual mode and the preset names in AUTO, both
  across the row's full width. Both rows share one cell grid (`WidgetGeometry.fanBarCells`),
  multiplied up so the levels split the speeds' cells evenly (`Strip.levelStart`) and the
  directions and names the row evenly or finely (`Strip.partStart`); a level
  may span several cells, so the scrubber gets the tapped cell in its URI. `FanLayout.ROWS` is
  the FX11-style stack (speed bar, directions, presets); layouts saved before the bar keep it.
  `TileStyle.ICON` (per widget, the Look tab's «Вид плиток и кнопок», `WidgetConfig.bareButtons`)
  is one look for tiles and the fan block: directions, presets, AUTO and the fan −/+ lose their
  pills in every layout and style and light up like icon tiles; the speed levels stay.
- Cards: `CardLayout.SEPARATE` gives every block its own card; `SINGLE` puts all rows in one card,
  blocks a card padding apart without dividers. Fill shares extra height per block in both
  modes.
- Colours (per widget): `cardColor` and `palette` are the night ones, `dayCardColor` and
  `dayPalette` the day ones, resolved through `WidgetConfig.cardColor(night)`/`palette(night)`.
  `WidgetConfig.THEME_CARD_COLOR` (0; a picked colour is opaque) means the card follows the theme;
  any other colour picks the theme whose text reads on it (`WidgetTheme.forColor`, the same
  luminance threshold as AtlasAppWidget and AtlasMediaWidget). `cardOpacityPercent` is separate;
  `contentOpacityPercent` (20–100) fades tiles, bars, text and icons together as one layer over
  the card, so they never show through each other.
  The Look tab's collapsed «Свои цвета» card is the only editor: a День/Ночь segment switches the
  edited colours and the preview's mode (`MainActivity.editNight`, not stored), and «По теме» in
  `ColorPickerDialog`, the RGB dialog of AtlasAppWidget, sets the card back. Layouts before
  version 5 have one colour set: `#262626` becomes the theme and a picked colour stays in both.
- Day and night: the widget follows the head unit's night mode (OneOS switches it with the
  headlights) in the AtlasLauncher palette, `WidgetTheme` (day card `#EDEEF0`, tiles `#FFFFFF`,
  text `#202124`/`#5F6368`; night `#232528`, `#404347`, `#F1F2F4`/`#C4C7CA`). The strips are
  bitmaps, so the renderer reads the theme from the configuration and
  `ClimateService.onConfigurationChanged` redraws all widgets when the night mode changes. Palette accents, the temperature gradient and white content on a filled tile stay
  fixed; day soft tiles and lit bare icons are derived from the accent for contrast
  (`WidgetThemeTest`). The System tab's global «Тема виджетов» (`Prefs.themeMode`, in the
  backup) is «Авто» (the head unit's mode), «День» or «Ночь»: `WidgetTheme.themed` gives a
  context whose night qualifier is the fixed theme's, and every render path (`ClimateService`,
  `ScrubActivity`, the setup preview, the initial `MainActivity.editNight`) reads the theme
  from it; a fixed theme ignores the system switch. The host resolves the widget's own
  resources in its configuration, so the empty card and the pressed tile cell get their
  day or night drawables from code (`WidgetViews`); only `widget_loading`, the initial layout,
  follows `values-night`. The settings app stays graphite.
- Card radius (`cardRadiusDp`, 0–40, default 24 like the stock OneOS cards) is screen dp, the
  same contract as the other Atlas widgets: `WidgetGeometry.plan` sets `Plan.cardRadius` from
  the display density, outside `scalePercent`, the vertical squeeze and the card size. Layouts
  saved before version 4 multiplied it by the scale and are converted once
  (`round(radius × scale / 100)`, an absent radius being the old 18), clamped to 40.
- Style: `Style.CLASSIC` keeps the user's tile order and the knob-labelled temperature bar.
  `CONSOLE` gives each zone a `TEMP_VALUE` row (−, the value centred, +; the middle is inert)
  above a thin all-steps bar and draws fan directions and auto-fan presets as segmented pills
  (rows or the bar's groups). Tiles follow the user's order in both styles; console layouts saved before version 2
  are put once into the old grouped order (modes, glass, seats) so they open unchanged. All
  console round buttons share one diameter and sit on the content edges; labels centre on font
  metrics, not glyph bounds.
  `TempLayout.BUTTONS` (per widget, «− и + в ряд» on the Blocks tab; the bar by default)
  drops the bars: one `TEMP_BUTTONS` row in both styles holds each zone's −, value and +, the
  driver and the passenger side by side behind a thin divider, each owning half the cells
  (− its first, + its last). `TempLayout.EDGES` («− и + по краям») stacks + above − on the
  card's edges in two `TEMP_BUTTONS` rows (index 0 is +), the driver's stack first and the
  passenger's (or the only zone's) last; the names and values span both rows, each strip
  drawing its slice; with two zones each name centres over its value, the pair centred on
  the buttons' midline and leaning towards the divider. The bar's «Кнопки − и +»
  switch applies to neither.
  When a console layout is too tall, tile rows flatten first (down to
  `CONSOLE_MIN_TILE_ASPECT`) so bars and fan buttons keep their size; fill never grows console
  tiles past square.
- Icons: `WidgetConfig.IconSet` picks the Atlas icons or the stock Geely ones (`ic_oem_*`),
  per widget on the Look tab; `ClimateFunction.icon` falls back to the Atlas icon or text glyph
  where the head unit has none. The `ic_oem_*` vectors are traced from the head unit's raster
  icons by `tools/trace_oem_icons.py`; unlit parts keep `fillAlpha` 0.302 so tinting keeps
  levels visible. Rerun the script instead of editing them; do not commit the raster sources.
- `ClimateCommands`, `ClimateStore`, `WidgetConfig` and `WidgetGeometry` are pure Java and covered by
  JVM unit tests; keep Android framework code at the service/provider/activity edges.
- Property ids, zones and value encodings live in `Hvac` and `ClimateFunction`; they mirror
  GInputBridge. Keep unverified values listed in `docs/ginputbridge-contract.md`.

## Behaviour rules

- Never show stale values indefinitely: values expire when the bridge stops answering, and the
  widget shows an explicit "no bridge" state.
- Optimistic values after a command are temporary and replaced by the bridge's confirmation.
  In AUTO the fan −/+ step the auto-fan presets for every model. In manual mode, models other
  than Atlas only nudge the blower (`FAN_BLOWER`); with a known speed the neighbouring speed is
  previewed the same way (`ClimateCommands.nudgedFanSpeed`).
- Controls the car ignores in the current mode rest (`TileState.dormant`): blowing directions
  in AUTO, auto-fan presets outside it, the speed bar in AUTO. They never light up; the choice
  the car keeps is outlined. A tap on a resting speed bar or preset switches AUTO first and
  sends the value after `ClimateCommands.AUTO_SETTLE_MS`, since the switch restores the kept one.
- With the climate off (`ClimateCommands.powerOff`) directions and presets rest as well and the
  fan levels stay unlit. Nothing is outlined then unless the global «Обводить выбор при
  выключенном климате» switch (System tab, `Prefs.keptWhenOff`, in the backup, put into the
  layout unsaved by `Prefs.resolved`) is on. The car then reports AUTO off but returns to the kept mode, so the
  fan block keeps the mode the climate was switched off in (`ClimateCommands.shownAutoMode`,
  remembered by `ClimateStore`; an AUTO change within `POWER_OFF_WINDOW_MS` before the power
  value comes from switching off). Commands still follow the reported AUTO.
- The sunroof (`Hvac.SUNROOF_POSITIONS`; the first stop is airing, sent through the bridge
  as `SUNROOF_TILT` = 1) and its sunshade
  (`Hvac.SUNSHADE_POSITIONS`) step like heating levels through `WINDOW_POS` percentages. The
  sunshade never closes under an open sunroof: its cycle skips closed then, and opening the
  sunroof first opens a closed sunshade to its lowest stop at or above the sunroof's, the
  sunroof following `ClimateCommands.SUNSHADE_LEAD_MS` later. `WINDOW_POS` has no global
  fallback (that value belongs to another glass) and positions are not resent.
  Both always step upwards; the «levels from the maximum» setting applies only to heating
  and ventilation.
- The «Выключить всё» tile (`ClimateFunction.ALL_OFF`) switches off the widget's own targets
  (`WidgetConfig.offTargets`, toggles and levels only, at least one; heating and ventilation
  by default), chosen in a collapsed section of the Tiles tab. The targets travel in the
  control URI. It is lit while any target is on and sends the off value only to targets that
  are on or unknown, `ClimateCommands.OFF_SPACING_MS` apart, climate power last.
- Multi-level tiles (`ClimateFunction.hasLevels`: heating, ventilation, sunroof, sunshade,
  headlights) let each widget keep only chosen active levels (`WidgetConfig.tileLevels`, all
  enabled by default, at least one kept), edited in the collapsed «Уровни плиток» section on
  the Tiles tab. Custom level subsets travel in the `fn/<NAME>/<levels>` control URI; taps
  cycle through the enabled levels (honouring `Prefs.levelsFromMax` on heating/ventilation,
  never closing the sunshade under an open sunroof) and then switch off.
- Body tiles from GInputBridge (`ClimateFunction.body`: interior light, headlights, trunk,
  mirrors, wiper service position, traction control) are never «switch off all» targets and
  their levels always step upwards. The interior light writes every `Hvac.READING_LIGHT_ZONES`
  zone, as FX11 does, and is lit while any of them is; seat memory is the bridge's
  `SEAT_MEMORY`. Headlights are available only for Preface, seat memory only for Atlas and
  Cityray (`Spec.models`). Saved unsupported tiles stay in the layout but remain inactive and
  send no commands. A body tile with an unknown state sends nothing, zoned body values never
  fall back to the global one (`Hvac.hasZoneOnlyValue`), and the tailgate and mirrors, like
  the roof glass, are not resent while they move (`Hvac.movesPart`); they are read once more
  `ClimateService.MOVE_SETTLE_MS` after their last reported change.
- The settings preview uses the same `RemoteViews` as the widget, inert; demo values are labelled.
- Preserve per-widget layouts across upgrades; `WidgetConfig.fromJson` must tolerate unknown and
  missing fields.

## UI guidelines

The settings app keeps the Atlas graphite palette shared with AtlasAppWidget and AtlasMediaWidget
(the widget itself follows `WidgetTheme`): `#171717`
background, `#262626` cards, `#333333` nested surfaces, `#F5F5F5` primary text, `#D4D4D4` secondary
text and `#7893A0` accent. Tiles follow the GInputBridge launcher tile proportions.

## Version and build

- Keep `appVersionCode` and `appVersionName` at the top of `app/build.gradle`; non-`main` branches
  append the sanitized branch name to the effective version name only.
- Artifact name: `<effectiveVersionName>[<versionCode>]AtlasClimateWidget-<buildType>.apk`.
- Before handing off an improvement run `sh gradlew --offline clean check assembleRelease`.
- For UI changes validate on the Android 11 1440×1920 emulator with a widget placed in a launcher.
- Never commit APKs, decompiler output, the `reference/` folder, signing files or keystores.
- After completing and verifying each improvement, create a Git commit unless asked otherwise.
