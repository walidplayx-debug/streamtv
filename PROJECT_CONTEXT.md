# PROJECT_CONTEXT: STV (streamtv)

A standalone reference for continuing work on this project in a new conversation.
It was written on 2026-12-02 and covers the state up to version **493**.

---

## 1. The project and its goal
- **STV** is an IPTV player for **Android TV**. It opens M3U playlists and Xtream accounts and plays live channels, films and series.
- **Owner:** Walid. He is the only user for now, and the app is still being tried out.
- **Goal:** a professional, light app built for the remote, with a clear identity. Channels are found by their logo rather than by long names.
- **Repository:** `walidplayx-debug/streamtv` on GitHub. The local copy is at `/home/claude/streamtv`.

## 2. Structure and technology
- **Language and UI:** Kotlin and Jetpack Compose, in one module, `app/`.
- **Compose:** ui and foundation 1.6.8, material3 1.2.1. This version has no `BringIntoViewSpec`, so scrolling is done by hand.
- **Playback:** Media3 1.5.0 (exoplayer, hls, dash, ui), with FFmpeg audio decoders for Dolby and DTS.
- **Storage:** Room is only a cache of the playlist; DataStore holds the preferences.
- **Android versions:** minSdk 23, targetSdk 34, compileSdk 35.
- **There is no SDK on the agent's machine.** GitHub Actions is the compiler.
  - Every push to `main` builds the app, runs lint and the tests, then publishes `stv.apk` to the `latest` release.
  - The version number appears as `Version code: N` in the release notes.
- **The build does not always start on its own.** When a push starts no run, start it by hand:
  ```
  gh api -X POST repos/walidplayx-debug/streamtv/actions/workflows/build.yml/dispatches -f ref=main
  ```
- **The `gh` GraphQL API is blocked.** Use the REST API only (`gh api repos/...`).
- **Lint runs in the build.** `Iterable.forEach` inside a composable failed the build because of the API 23 minimum. Use a plain `for` loop.

## 3. Current state (built and published)
- **Latest version:** **493**. All builds succeeded.
- **Branch:** `main` only.
- **Latest commit:** `0684aaa`, which adds the summary file `docs/session-2026-12-01-02.md`.
- **Latest code commit:** "Search without filter tabs; loading dots light one after another" (493).
- `PROJECT_CONTEXT.md` (this file) is added in the commit after `0684aaa`.

## 4. Decisions in force (all of them already built)

### Identity
- **Logo:** the owner's original STV letters. The source file is `/home/claude/stv-logo/src/stv_mark2.png`, which may not exist in a new session.
- **App icon and TV banner:** green #00784A with white letters and a white light from the top-left corner.
  - Files: `mipmap-xxhdpi/ic_launcher.png`, `mipmap-xxxhdpi/ic_launcher_foreground.png`, `drawable-{mdpi,xhdpi,xxhdpi}/banner.png`.
- **Wordmark inside the app:** `drawable-nodpi/stv_wordmark.png`, letters graded from mint to white.
  - The corner wordmark is white at 0.6 opacity and must not change.
- **Background:** one black gradient (`1A1B1E → 0A0A0B → 000`) in `Palettes.Default`.
  - There is no background choice. Theme and blur backgrounds were tried and removed.
  - `Modifier.pageBackdrop()` and `Glow` remain, but `glows` is empty.
- **Opening screen (`StartCover`):** the still wordmark, with 3 mint dots under it that light up one at a time while loading.
  - There is no decorative movement. The animations that were tried stuttered on the TV.
- **Mint green `ActivePalette.current.number` (#21B482) is for meaning only:** channel numbers, progress, loading.
  - Channel numbers stay green whatever the focus colour is.

### Focus colour
- **The viewer picks it** in Settings › Appearance.
- **5 colours in one row:** `FocusHues = white, green, red, trueblue, blue`. The last one, `blue`, is shown as "Blue grey".
- **3 shades for each**, built by `focusColours()` and `paletteWithFocus()` in `Palette.kt`.
  - The red is the rose red: `D8636B / C04A55 / 9A3340`.
- **Default on first install:** `green:1` (green, medium). It is saved under the `focus_colour` key.
- **Text on a light focus is dark** (`onLit`).
- **A press keeps the focus colour.** `press = fill`, and the text no longer turns white on press.
- **The choice ring `RadioMark()`** replaces ✓ everywhere a choice is made. Its filled dot takes the focus colour (`lit`).
- **The open tab or list entry when not focused:** a faint flat fill (white at 0.06 to 0.08), with no glass and no frame.

### Lists
- **Side lists keep the focused row in the middle** (`CentreFocus`).
- **By language:** the first 10 languages show, the app's language first, and the rest go under "More languages" (`foldLanguages`).
- **By country:** regions that open and close (`byRegion`, `regionsOf`, `shownSections`).
  - A country only moves inside its own region (`sameRegion`).
  - A whole region moves from its heading: held OK › Move section (`moveRegion`, covered by a test).
  - The entry being moved stays in the middle of the list, with room under the last entry.
- **The order heading** ("BY COUNTRY / LANGUAGE…") always shows under All channels, small: 12sp, Muted.
- **Search:** no filter tabs (All / Live / Movies / Series). The `scope` variable stays at "All".
- **Channel tiles:** unchanged. Their colour lets the logo show. There is no mark on the playing channel.

### Player
- **Channel bar buttons:** `•••` (three dots), then sound, `CC` and `EPG`, all the same size. A fixed-width progress line comes after the last button.
- **TV guide (`GuideWheel`):**
  - It starts at the programme on now. Programmes already over are hidden, and `guideOpenedAt` is updated when the guide opens.
  - The parser keeps from 2 hours back to 24 hours ahead (`XmlTvParser.kt:63`).
  - OK on a coming programme sets a reminder, shown by a larger filled bell (`BellGlyph`, 19dp).
  - The "Now" tag on the lit row reverses the row's colours so it reads with any focus colour.
- **Reminders:**
  - They show in a corner card. Unless a film is playing, the card moves to the channel by itself after 10 seconds.
  - They do not show when that channel is already playing.
  - They do not show more than 5 minutes after the programme starts (`REMINDER_LATE_MILLIS`, covered by a test).
- **Reconnecting:** the last picture stays on screen (`setKeepContentOnPlayerReset(true)` while reconnecting, `false` on a channel change).
- **The "Can't play" card:** about 20% smaller. After 60 seconds with no key pressed it calls `onBack()`.
- **Tips (`Hints`, `HintPlace`):** above the player's bar (`AboveBar`) or under the channel grid (`UnderGrid`), never covering anything. They follow the app's language.

### Settings
- **Navigation:** Down from the tabs lands on the side list. OK on a section enters its page.
- **Parental control:** "Show list" opens the locked channels, the hidden channels and the hidden sections.
  - Each one comes back on its own ("Show again" or "Unlock"). "Restore all" stays.
  - The hidden-channel list asks for the PIN.
- **Updates:** a small red dot (`AlertBadge`, 9dp) right beside the word "Settings" and the word "About".

### The app
- **Back from the main screen** calls `moveTaskToBack` instead of closing the app, so the viewer comes back to the same place.
- **`configChanges`** in the manifest stops the app from restarting when TV settings change.

## 5. Problems not solved or not confirmed
- **Not tried on the TV yet** (written in 490–493, and the owner has not confirmed them):
  - moving a region to the bottom of the list
  - Settings navigation, OK on a section, and the parental-control lists
  - the red update dot. It only shows when a newer version exists, so it could not be shown on the emulator.
  - the order of the opening dots
- **The country order saved before 489 is still on the TV.** Asia was at the top; the owner was told to move it back down himself.
- **Remaining code:** in search, `scope` and its branches are now always "All". They do no harm, but they are dead code.
- **The iptv-org playlist** has many channels blocked outside their country (Geo-blocked). This is not an app bug.

## 6. Proposals that were discussed but not built (do not build them without asking)
- Simpler wording for the "Can't play" message when a channel is "[Geo-blocked]" (for example "This channel does not work in your country"). It was mentioned; the owner kept the current style.
- Turning the channel's `[Geo-blocked]` from its name into an explanation. Not requested.

## 7. Important files
| File | What it holds |
|---|---|
| `CLAUDE.md` | Work rules and the owner's design rules. **Read it first.** |
| `.claude/skills/release/SKILL.md` | Release steps: commit, push, wait for the build, fix |
| `app/src/main/java/com/streamtv/MainActivity.kt` | Entry point, Back handling (moveTaskToBack), StartCover |
| `ui/MainScreen.kt` | Main screens: Live TV, side lists, settings, search, tiles, StartCover |
| `ui/PlayerScreen.kt` | Live player: bar, TV guide, reminders, track menus, error card |
| `ui/VodPlayer.kt` | Film and series player |
| `ui/Palette.kt` | Colours, `focusColours`, `paletteWithFocus`, `pageBackdrop` |
| `ui/ChannelGrouping.kt` | Sections, regions, `foldLanguages`, `moveRegion`, `sameRegion` |
| `ui/MainViewModel.kt` | State (TvState), preferences, reminders, hide and lock |
| `ui/Hints.kt` | Tips and where they show |
| `ui/UpdateNotice.kt`, `ui/AppUpdate.kt` | The update dot and checking for updates |
| `ui/ExtraStrings.kt` | Translations of new strings in 9 languages |
| `data/PlaylistPreferences.kt` | DataStore keys (`focus_colour`, `live_list_choice`, `programme_reminders`…) |
| `data/XmlTvParser.kt`, `data/EpgRepository.kt` | Reading the TV guide |
| `app/src/test/java/com/streamtv/ui/RegionTest.kt`, `GuideTest.kt` | Tests for regions, languages and reminders |
| `docs/session-2026-12-01-02.md` | Short summary of the last session |
| `/tmp/tools/addstr.py` | Script that adds a JSON of translations to the 9 languages. **Outside the repository; may not exist in a new session.** |

## 8. Constraints and preferences (required)
- **Language:** reply in Levantine Arabic, short, suited to a phone screen.
- **For any photo, video or note:**
  1. Say in a line what you understood.
  2. Ask "anything else?".
  3. **Change nothing** until he writes «خلص» or «اعمل هدول».
- **Before any change:** think like an ordinary user. What happens if he presses here, and where does he end up? Do not hand over anything that has not been thought through.
- **Proposals:**
  - Send pictures or videos in the chat with SendUserFile. Interactive widgets do not show on his phone.
  - **Order them from right to left.**
  - Show the current look first, then 3 or 4 options, with one recommendation.
- **Do not change** the top bar, the channel tiles, the corner wordmark or the style of the cards. Changing size or spacing is allowed.
- **No glass, no decorative animation, no new backgrounds.**
- **Every visible string** goes through `t("English")`, with a translation in all 9 languages: fr, ar, es, ru, zh, tr, de, pt, nl.
- **Colours** come from `ActivePalette.current` only.
- **Logic bug:** write a failing test in `app/src/test/` first, then the fix.
- **One topic per commit.** The message says what changed for the viewer and why, and ends with:
  ```
  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  Claude-Session: https://claude.ai/code/session_01SHVxphsPCb7A6tJcpAP4NY
  ```
  In a new session, use the attribution the session itself gives.
- **Never say it is done** before the build succeeds and the version number is read.

## 9. Last state of the code
- **Branch:** `main`. No other branches and no open pull requests.
- **Commit:** `0684aaa`, plus the commit that adds this file.
- **Latest published version:** 493.

## 10. Next step
There is no open task. The next step is to wait for the owner's notes after he tries **493** on the TV, especially the items in section 5. Then collect his notes the usual way until «خلص».
