# galsa TV — working rules for AI coding agents

galsa TV is an Android TV IPTV player (Kotlin, Jetpack Compose, Media3), one module: `app/`.
Every push to `main` is built by GitHub Actions and published to **every user** as the new
`stv.apk`. Treat a push to `main` as a release.

## The four rules

1. **State your assumptions first; ask when something is unclear.** If a request can be read two
   ways, ask one short question before writing code. A wrong guess costs a whole release round.
2. **Write the least code that does the job.** No new abstractions, files or options nobody asked for.
3. **Touch only the lines the change needs.** No drive-by refactors, renames or reformatting.
4. **Logic bug → a failing test first, then the fix.** Add a unit test under `app/src/test/` that
   shows the bug, then fix it. Screen-only issues (layout, focus, clipping) cannot be unit-tested:
   say how to reproduce them on the TV instead.

## How the owner works

- Speaks Levantine Arabic: answer in the same, short, phone-friendly.
- Often sends notes **in batches**: collect them, change nothing, until they write «خلص» / «تم».
- **Batches of five (owner, 8 Dec):** once five notes are collected, apply them and push without waiting
  for «خلص»; then start collecting the next five.
- Tests everything on a real TV and sends photos; trust them over your assumptions.
- For every photo, video or note: say in a line or two what you understood, then ask
  "anything else?". Change nothing until they say «خلص» / «اعمل هدول». Keep it casual, not formal.

## Design rules the owner settled (do not undo them)

- **Channel tiles take a colour that lets the logo show.** People find channels by logo, not by
  long names; keep the tiles as they are. Their shadow falls under them only (owner, 30 Dec: all round, it blurred the dark tiles' edges).
- **Background (owner, 7–8 Dec):** a first install opens on Clouds, an updated app that never chose one stays on the grey lit from the middle (`pageBackdrop`; owner, 30 Dec); Settings › Backgrounds offers the
  drawn backdrops he picked (changes on OK only, owner, 11 Dec). **No photos** (owner, 8 Dec: they did not suit the app). The last four (30–31 Dec): Moonlight, Sea sunset, Stadium, Flowers: blurred scenes painted in code, not pictures.
- **No top bar (owner, 7 Dec):** each page has a black glass side panel (`GlassPanel`) with the tabs as soft
  squares at its top; the open one stretched, grey while the focus is not on it;
  OK changes page (from the Settings tab, sideways goes into its page, never back from it, owner, 27 Dec); the focus is one green marker that glides between the tabs and stretches with the one opened: no white square, no colour of its own per tab, no dark blink on OK but a short dip, and quick: a slower glide felt heavy (owner, 29 Dec; `TabMove` keeps it across pages). The panel is drawn ×1.1
  (owner's "zoom"), side margins 33 dp. On Live TV and Search a channel's options (long OK), and the PIN they ask for, show inside the panel (in Settings every PIN too, in place of the sections, owner 19 Dec), same glass, pushed across sideways (`PanelSwap`; a fade was not felt, a turning card was dropped). Arranging Favourites works like a phone's home screen: the focused tile wiggles, no frame. While arranging or selecting several, the tabs are faded and out of reach; selecting, Back goes from the tiles to the panel's rows, a second Back ends it (owner, 29 Dec). Remote drawings show a generic remote (arrows, OK in the middle), never one brand's marks. **Panel size is fixed (owner, 8 Dec; 5% larger since 11 Dec, grown outward, so a little taller than the tiles):** always the one size (`GlassPanel` ×0.924 inside its own layout), tiles, posters and search results ×1.06 toward it; nothing grows or shrinks when the focus moves, only the panel's see-through changes (clear with the focus in it, fainter beside it). Since 12 Dec it is a little wider (+12 dp), toward the screen's edge only.
- **No decorative animation.** The opening (and a first playlist loading) is the still wordmark on near black with a thin mint
  line filling under it. A movement that stutters on a TV is worse than none.
- **The sleep timer's wristwatch stays as it is** (his own idea; rim, strap and colours too): tiles, rows, a ring and a flat glass one were all shown or tried, and dropped (owner, 27 Dec).
- **Green (mint, `number`) marks meaning only:** channel numbers, progress, loading, "playing", and in Settings the chosen option
  (`ChoiceMark`, a round tick that draws itself, owner, 26 Dec; on the chosen one only, no empty circles and no lighter fill anywhere, owner, 27 Dec).
  The logo is the owner's own picture of "galsa" (1 Jan 2027): never redraw its letters; green to pale mint on black (owner, 2 Jan). `stv.apk`, `com.streamtv` and the repository keep their old names, or installed apps stop updating.
- **Focus colour:** always green, medium (the Appearance section was removed on 5 Dec), but red on Remove in a playlist's options, and only there (owner, 2 Jan); text on a
  light focus is dark. Only the channel whose options are open (long OK) has a green ring (owner, 12 Dec: a ring on every focused tile was dropped), none while arranging Favourites. The open tab or list entry, when not focused: a faint flat fill, no glass, no frame.
  The open tab in the panel, when focused: grows a little on a shadow, no frame (owner, 7 Dec).
- **The glass panel and its tab squares stay as they are**; error and option cards keep their
  style. When asked to change these, change size or spacing, not the style.
- **One block for every page (owner, 7 Dec):** as tall as 5 rows of tiles (20 in view, none cut),
  centred; the panel reaches a little past the first row's top and the last row's bottom (owner, 11 Dec). Every Settings page lies on a
  second layer of the same black glass behind the panel (`settingsLayer`, owner, 25 Dec; it replaces the separate, smaller card): as tall as the panel,
  from the panel's start to the page's end, rounded, sliding out from behind it once when Settings opens and back
  behind it when another tab is chosen (that tab's channels, posters or results then slide out the same way; between other tabs nothing slides); the section's icon and name on top, a short page's options in the middle of its room, and at the foot
  one or two quiet lines on what the option under the remote does (`explains`, owner, 25 Dec; every new option in Settings gets one, but not languages or backgrounds).
- **Grids:** a list of 20 or fewer never moves; a longer one never scrolls past its last row.
  Movies/Series: 4 posters a row with names under them (named shelves were tried and dropped).
- **Tips never cover content:** above the player's channel bar, under the channel grid.
- **Side lists keep the focused row in the middle** while moving.
- **One design language (owner, 6 Dec):** one shape everywhere, the pill of the tab bar; a set of
  controls sits together in one frame like the tab bar, not one box each; controls side by side
  have the same width and height (44 dp); short words ("Rename", not "Rename playlist"), no
  explaining the obvious; few type sizes and colours. Never drop or restyle something the owner
  settled while redesigning around it (the framed M3U/Xtream/File/Reload row was lost once; on 19 Dec the owner himself replaced it with one "+ Add a playlist" row and Refresh in the playing playlist's row).
- **Not one shape for everything (owner, 6 Dec, "bored of the same shape"):** the pill stays where it
  is settled, but new or redesigned screens may use other shapes (Add M3U / Xtream: soft 12 dp corners,
  no card). Show the options as pictures first.
- **Proposals:** show them as pictures or short videos sent in the chat (the owner reads on a
  phone where interactive previews do not appear): the current look, then 3–4 options, numbered 1, 2, 3, 4 (never letters; owner, 30 Dec), and one
  recommendation. Do not explain at length.

## Building and releasing

- There is usually no Android SDK where the agent runs: **CI is the compiler** (when it can be installed: `PROJECT_CONTEXT.md`, 6b).
- **Do not test on the emulator** (owner, 30 Dec: too slow): check the code, push, and say what he should try on his TV.
- **Do not wait for the build** (the owner asked): push, then send the run's link at once
  (`gh api "repos/walidplayx-debug/streamtv/actions/runs?head_sha=$(git rev-parse HEAD)" --jq '.workflow_runs[0].html_url'`)
  and say it is not confirmed yet. The owner follows the run. When the next message comes, check
  the last run; on failure read the job log (`grep " e: "`) and fix. A failed build publishes nothing.
- **Keep `PROJECT_CONTEXT.md` current:** every push that changes the app updates it in the same
  push (a line or two under "Latest changes", and any rule or open problem that changed), so a new
  conversation starts from it without the owner explaining again.
- One topic per commit, a message that says what changed for the viewer and why.
- See `.claude/skills/release/SKILL.md` for the exact steps.

## Conventions in this code

- **Text:** every visible string goes through `t("English")`; add its translation for all nine
  languages in `ui/ExtraStrings.kt` (fr, ar, es, ru, zh, tr, de, pt, nl).
- **Colours:** read them from `ActivePalette.current` (themes in `ui/Palette.kt`), never fixed colours in screens.
- **Database:** Room is only a cache of the playlist. A schema change bumps the version in
  `data/StreamDatabase.kt` (destructive fallback: the playlist is downloaded again).
- **Xtream:** API first (`data/XtreamApi.kt`): live channels at once, films and series in the
  background, episodes and title details only when a page opens. `get.php` is a fallback.
- **Light on the TV:** no endless animations, no polling without need, nothing loaded before it
  is shown; TVs have little memory (big playlists ran out of it before).
- **Remote first:** every screen must work with the D-pad, OK and Back; mind focus and RTL (Arabic).
