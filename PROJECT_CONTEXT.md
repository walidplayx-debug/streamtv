# PROJECT_CONTEXT: galsa TV (streamtv; called STV until 1 Jan 2027)

A standalone reference for continuing work on this project in a new conversation.
Rewritten on 2026-12-03 (up to `b34b85a`); brought up to date on 2026-12-05 (version 537) and 2026-12-07 night (section 5c).
**Kept current:** every push that changes the app updates this file (see "Latest changes").

**How sure each part is:**
- "Built" = it is in a commit on `main` (read from the commit messages and the code tree).
- The owner's confirmation on the TV is **not known** unless written here.

---

## 1. The project and its goal
- **galsa TV** is an IPTV player for **Android TV**. It opens M3U playlists and Xtream accounts and plays live channels, films and series.
- **Owner:** Walid. He is the only user for now, and the app is still being tried out. He tests on a real TV with a large Xtream provider (about 19 300 live channels plus thousands of films and series).
- **Goal:** a professional, light app built for the remote, with a clear identity. Channels are found by their logo rather than by long names.
- **Repository:** `walidplayx-debug/streamtv` on GitHub (public).

## 2. Structure and technology
- **Language and UI:** Kotlin and Jetpack Compose, one module `app/`.
- **Compose:** ui and foundation 1.6.8, material3 1.2.1. This version has no `BringIntoViewSpec`, so scrolling is done by hand.
- **Playback:** Media3 1.5.0 (exoplayer, hls, dash, ui), with FFmpeg audio decoders for Dolby and DTS.
- **Storage:** Room is only a cache of the playlist (`data/StreamDatabase.kt`; a schema change bumps its version, destructive fallback). DataStore holds preferences.
- **Android versions:** minSdk 23, targetSdk 34, compileSdk 35. `versionCode` comes from CI (`ciVersionCode`), and updates go by it alone; what people see is worked out from it: build 785 is 1.01, each build .01 more, 2.00 after 1.99 (`shownVersion`, and the same in `build.gradle.kts`; a failed build skips a number).
- **GitHub Actions is the compiler**, unless the SDK can be installed where the agent runs (section 6b, last point).
  - Workflows: `.github/workflows/build.yml` (build, lint, tests, publish `stv.apk` to the `latest` release) and `guide.yml` (the daily Arabic guide, section 6b).
  - The version number is the CI run number, written as `Version code: N` in the release notes.
  - **A push to `main` is a release to every user.** A failed run publishes nothing.
- **Notes from earlier sessions (carried over, not re-checked now):**
  - A push sometimes starts no run. Start it by hand:
    `gh api -X POST repos/walidplayx-debug/streamtv/actions/workflows/build.yml/dispatches -f ref=main`
  - The `gh` GraphQL API is blocked; use the REST API (`gh api repos/...`).
  - Lint runs in the build and has failed it several times. Known causes: `Iterable.forEach` inside a composable (API 23 minimum: use a plain `for` loop); a `@Composable` call such as `t()` inside a non-composable lambda; an `Int * Dp` (write `(n * 32).dp`); an unstable Media3 call (kept in `Players.kt` to pass lint); state assigned in a way lint rejects (see the "Build fix" commits of 3 Dec).

## 3. Identity and look (built, settled by the owner: do not undo)
- **Name and logo (owner, 1 Jan 2027):** the app is **galsa TV**; the logo is the owner's own picture of the word "galsa" (small letters, a play triangle in the last a), its letters not to be redrawn. TV banner (owner, 2 Jan 2027): the word green to pale mint (#0E9F62 → #21D08A → #E9FFF5) on black lit grey from the top-left, raised 2% so it looks centred. App icon: only the last **a** with its triangle, same colours (Google TV shows round icons; his own TV shows the banner). Files: `mipmap-xxhdpi/ic_launcher.png`, `mipmap-xxxhdpi/ic_launcher_foreground.png` (the letter kept small: launchers show the middle two thirds), `drawable-{mdpi,xhdpi,xxhdpi}/banner.png`.
- **Kept under the old name on purpose, do not rename:** `com.streamtv` (application id), `stv.apk` and the repository's address (installed apps update from them), the `stv-show:` addresses and `stv_player` preferences (stored on people's TVs), the `STV_*` signing variables.
- **Wordmark in the app:** `drawable-nodpi/galsa_wordmark.png`, the banner's green to pale mint (opening, welcome, About).
- **Background (7 Dec):** Clouds on a first install (30 Dec), else grey lit from the middle; Settings › Backgrounds (kept, 8 Dec) offers 8 drawn backdrops (no photos), `Modifier.pageBackdrop()` in `Palette.kt` (#555558 → #3A3A3D → #242426). No theme or blur backgrounds.
- **Layout (7 Dec redesign, mockups in chat):** no top bar. Every page = one block 444 dp tall, centred: a black glass side panel `GlassPanel` (300 dp drawn ×1.1 since 7 Dec night, as tall as the tiles since 8 Dec (14); side margins 33 dp; right in Arabic, `PanelGlass/PanelShine/PanelEdge`, no shadow: it showed through the glass) as tall as 5 rows of tiles, tabs on its top (`TabStrip`, order Live TV, Movies, Series, Search, Settings; open tab stretched, the focus is one green marker, 29 Dec; OK changes page; open tab in focus grows 1.08 on a shadow, no frame). 20 tiles in view (4×5) with a light shadow. Movies/Series: grids of 4 posters a row with names under them (no details box; shelves tried and dropped). Search: quiet letters, 6 per row, white focused key. Settings: sections in the panel, page beside; short pages centred in height. Clock and STV wordmark removed from the browse screens.
- **Opening screen (`StartCover`):** the still wordmark on near black, a thin mint line filling under it while loading (`LoadingLine`). No decorative movement (animations stuttered on the TV).
- **Mint green `ActivePalette.current.number` (#21B482)** is for meaning only: channel numbers (always green, whatever the focus colour), progress, loading, "playing".
- **Focus colour: always green, medium.** The Appearance section was removed on 5 Dec (`4c134bf`); The colour is `FocusGreen` in `Palette.kt`. Text on a light focus is dark (`onLit`). A press keeps the focus colour. Choices use the ring `RadioMark()` instead of ✓. The open tab or list entry, when not focused: a faint flat fill (white 0.06–0.08), no glass, no frame.
- **Do not change:** the glass panel and tab squares (above), the channel tiles' colour (it lets the logo show), the corner wordmark, error and option cards' style. Size or spacing may change.
- **Tips** (`Hints.kt`) never cover content: above the player's bar or under the channel grid.

## 4. Behaviour built before 3 December (versions up to 493)
- **Lists:** side lists keep the focused row in the middle (`CentreFocus`). By language: the app's language, then Arabic, then by size; the first 10 and any with 100 channels or more in view, the rest under "More languages" (`foldLanguages`). By country: regions that open and close (`byRegion`, `regionsOf`, `shownSections`); a country moves only inside its region (`sameRegion`); a region moves from its heading, held OK › Move section (`moveRegion`, tested). The order heading ("BY COUNTRY / LANGUAGE…") is always shown under All channels (12sp, Muted). Search has no filter tabs.
- **Live player:** channel bar buttons `•••`, sound, `CC`, `EPG`, same size, then a fixed-width progress line. TV guide (`GuideWheel`) starts at the programme on now; the parser keeps 2 h back to 24 h ahead (`XmlTvParser.kt`). OK on a coming programme sets a reminder (bell `BellGlyph`). Reminders: corner card, moves to the channel after 10 s unless a film is playing, not shown if that channel already plays, not shown more than 5 min after the start (`REMINDER_LATE_MILLIS`, tested). Reconnecting keeps the last picture. The "Can't play" card is smaller and calls `onBack()` after 60 s without a key.
- **Settings:** Down from the tabs lands on the side list; OK on a section enters it. Parental control "Show list" opens locked channels, hidden channels (asks for the PIN) and hidden sections, each restorable one by one; "Restore all" stays. Update notice: small red dot (`AlertBadge`) beside "Settings" and "About".
- **App:** Back from the main screen calls `moveTaskToBack`. `configChanges` in the manifest stops restarts when TV settings change. The guide address is read from the first line of an iptv-org style playlist; the recommended guide is `https://dearbulut.github.io/iptv/epg/guide.xml.gz`.

## 5. Behaviour built on 2–3 December (after 493), from the commits
All of this is on `main`. For each, the commit message says what the owner asked or saw. Not known: whether he has confirmed each on the TV.

**Provider names and country (Xtream)** — files `ui/ProviderNames.kt`, `ui/ChannelGrouping.kt`
- Names are made plain: emoji, ™, invisible marks, small capitals, odd spaces, Turkish İ, "VIP" tags and short lead tags ("KD | ", "[osn] ", "Sh: ", "(ar) ") go while something meaningful is left. A section shows the half in the app's language. The stored name is untouched: the player's bar and search show it whole (the bar uses the clean name; see commit `d59da2a`).
- By country: the country is read from the provider's category name (English and Arabic, whole words), codes in front of categories are learnt ("DE ⚡ …" is Germany; a code used for two countries is left to the names); when four channels in five still have no country, the provider's categories are shown instead under their own heading.
- By category: the provider's order is kept; consecutive categories of one country fold under the country's name (209 entries instead of 317 on the owner's list).

**Tiles and logos** — files `ui/ChannelLogo.kt`, `data/LogoIndex.kt`, `data/LogoSearch.kt`, `ui/MainScreen.kt`
- A picture used by 4+ channels under 3+ different names counts as a provider stand-in and does not hide the channel's own logo (the lookup tries the name without decoration and without a country in front). Logo hits on the owner's list went from 940 to 3 901 of 9 769.
- Under a shared logo a tile shows only what tells channels apart (words every sibling has are dropped; round-bracket words count; [tags] never; "7", "Xtra 7", "News"; numbers stay, picture sizes never show; sports tiles in clear bold letters like "HD1"). A tile leaves out the category's own country ("Tunisia NAT 2" → "NAT 2"). A label is never a bare number unless it is the only thing that tells them apart.
- Picking a logo for a channel whose provider picture is shared asks: "This channel only" (first, focused) or "All channels with this picture". A channel's own pick wins over the category's; "Original logo" takes back its own pick, else the category's.
- SVG logos now show.
- Entry screens (Search logo, playlist, login): a focused button takes the viewer's focus colour.

**Lists and pages (films, series)** — files `ui/MainScreen.kt`, `ui/MovieGenres.kt`, `data/Series.kt`
- Movies and Series: five larger posters a row. CH+/CH− turn four rows at a time, same direction as the channel grid. Back from a poster or tile goes to the side list's chosen entry; Back from the list goes to the tabs.
- Film and series pages use the whole screen: a column (poster, name, story, wide buttons Play / Resume, Start over, favourite) and a grid beside it (film: other parts and similar titles under their own headings; series: the chosen season's episodes three a row, seasons listed in the column). When a film has been started, the plot gives way (fewer lines) so the buttons always fit.
- Series side list: folders by origin (Arabic, Turkish, Foreign, Asian, Dubbed, Kids & anime, Shows) read from category names or the title's letters; a folder opens on the provider's categories, each genre on its origins; Back in an open folder closes it; rows are lower. Films keep their old list.
- Series watch history now lists the series (playing an episode adds its series; choosing it opens the series page, whose Resume shows the season and episode reached).

**Performance**
- Big playlists froze the app (names and logos worked out on the UI thread, 5–10 s on a TV). That work now runs in the background, once per list, and is kept on disk (`TileNameCache`): only a list never seen before shows the provider's names first and the clean ones a moment later.

**Film and episode player** — file `ui/VodPlayer.kt`, `ui/Players.kt`
- Episodes opened from a series page have "⏮ Previous episode" and "Next episode ⏭" buttons at any time.
- Choosing a place on the bar: the film goes on where it was; **OK plays the chosen place, Back keeps the old one**. A small preview picture (160×90) follows the place, at most four new pictures a second, keeping the last one until the next is drawn; while choosing, the title and buttons hide. The stretch from the title's position to the chosen place is see-through white under the green.
- Subtitles rise above the bar while the controls show.

## 5b. Changes of 3–5 December (versions 494–537)
- **Settings:** the sections are a list in the middle (540 dp); a section opens only on OK, Back returns to the list (`e604e8f`, `5268dc6`). No Appearance section.
- **Settings › Playlist** (537): a playlist shows its name only (no address); the playing one has a mint dot and short counts ("11480 · 5 · 0"); the playlists sit in a box of three that scrolls inside, so the page keeps every option on screen; the page is as wide as the settings list. Back up to the first playlist returns the page to its top (534). Unnamed playlists are stored as "Playlist N" in English (not translated; the owner was told).
- **Movies and Series:** always left to right, side list as wide as Live TV's; search box fixed; no darkened posters; no preview picture on the film bar.
- **Live TV:** the channel card opens beside the side list (Arabic too); Back from the tiles returns to the chosen country even with its region closed (532; owner confirmed it works); back from a channel the grid and tile names stay still (529).
- **Light or dark tile** (`LogoTone.needsPlate` / `plate` in `ChannelLogo.kt`, tested in `LogoToneTest`): back to the rule of version 534 — light tile when the logo is dark on average (< 0.36) or more than a quarter of its points are dark (< 0.22). On 5 Dec evening three newer rules were tried (540: a logo filling its picture keeps the dark tile; e22cb01: outline contrast; 82eca8e: grounds, blue, strong hues — 20/20 on invented logos) and the owner asked to go back: Al Arabiya looked better on the light tile. Known with this rule: Sky's blue "sky" and HSE's navy "TREND" stay on the dark tile. Do not change the rule again without the owner asking. SVG logos are judged too (Coil 2.7's SvgDecoder gives a BitmapDrawable).
- **Search logo** (535): a PNG/SVG/WebP original is used instead of Bing's JPEG thumbnail, so see-through logos have no white square (`LogoSearch.picturePick`, tested). Logos already picked keep their white square until picked again.
- **Player bar logo** (536): a logo picked for a whole category now shows in the live player's bar too (`playingChannel` in `MainViewModel.kt`, tested in `PlayingLogoTest`).
- **Not built (owner declined):** a new Settings layout; a new Playlist page design beyond the above; showing US stations as "FOX 13 Memphis" instead of call signs.

## 5c. Changes of 7 Dec night (after version 579), from the owner's TV notes
All on `main`; the owner saw most of them on the TV the same night and asked for the next step from there.
- **Series tab "stall":** it was the empty Movies/Series page (playlist «tva» has no series) drawn without the panel;
  now the panel and tabs stay beside it and Back reaches them.
- **Grids (channels, posters, search):** a list that fits in view (≤ 20 tiles) never moves: no glide, CH moves only the
  focus, no ▲ CH ▼ hint (`GlideToFocus` checks rows × columns). A longer list never scrolls past its last row: near the
  end the last row stays at the bottom and the focus walks down (`GlideToFocus`, `lastTopIndex` for CH). Right from the
  side list lands on the first tile in view (`focusProperties.enter` in `ChannelGrid`). A row scrolled out above is not
  drawn (its shadows showed as a line). ▲ CH ▼ sits at the scroll bar's middle.
- **Glass panel:** drawn ×1.1 in every direction like a zoom (owner's word "bigger, same shape"): `GlassPanel` gives its
  content density ×1.1, callers still say 300 dp (330 on screen), it reaches 5% past the tiles above and below. The
  screen's side margins are 33 dp so four tile columns still fit (a first try, only wider + words ×1.05, was undone).
- **Tabs:** green under the focus only, one marker (29 Dec); the open tab otherwise stays stretched, uncoloured.
- **Side lists:** compact rows ~40 dp (owner's pick of 4: 8 entries in view, all side lists and Settings); 6 dp side room
  so the focused row's growth is not cut; only whole rows at the list's bottom (`wholeRows`; not at the top, where
  Favourites vanished); "Others" (no region) lines up with the regions (unseen ▸); going into the tiles brings the
  chosen entry back into view without moving the focus (`backToChosen(focus = false)`, every list order).
- **Movies and Series:** 4 posters a row, each with its name under it and a thin watched bar; the details box under
  the list (`TitleNote`) is gone. A Home of named shelves was built and dropped the same night (owner: not nice) —
  do not bring it back unasked.
- **Settings › Backgrounds** (`Backdrops` in `Palette.kt`; SharedPreferences "backdrop"): first temporary; since 8 Dec (17)
  it stays, see "Latest changes".
- Note on history: three commits of that night carry a hunk of the next topic (the split by hunk went wrong); the code
  on `main` is right.

## Latest changes
(Newest first; one or two lines per push.)
- 2 Jan (162) — Owner's two: (1) **By language:** a language with 100 channels or more has a row of its own past the tenth too; smaller ones stay under "More languages"
  (`foldLanguages`, tested). (2) **Kosovo** under Europe: its code XK is not in the official list, so KTV, RTK, T7… were under "Other" (tested). Asked and left as it is:
  a channel known only to be from India counts as Hindi. Not yet seen on the TV.
- 2 Jan (161) — **About** (owner, from pictures): (1) two buttons under the update one, **Privacy** and **Disclaimer**, each opening a short text in the page's place, Back returns to its
  button. Keep the texts true (`PrivacyText`): add to them when the app keeps or contacts something new. (2) **The version is 1.01** and goes up by itself (his pick 1 of 2).
  Dropped with him: an "original copy" address or QR code in the app (a copier changes it in a minute). Not yet seen on the TV.
- 2 Jan (160) — **Cleanup and fixes** (owner: clean the code, tidy the repository). Fixed: (1) the last playlist removed while it was loading left the welcome screen on
  "Loading…" for good (`withoutPlaylists`, tested); (2) a second Xtream account added while another played kept the first one's TV guide, so its channels had none; the same
  for an imported file; (3) a playlist being added, left for a saved file, kept its "Loading…" line; (4) a film whose details failed to load once stayed without them until
  the app restarted; (5) "Example" on the add-a-playlist pages was in English in seven languages. Removed: the playlist classifier (only its list of Arab actors was used, now `data/ArabActors.kt`;
  same answers on 3,148 names) and the emulator screenshots tool. No change in looks. Nothing to merge: the branches `tabs-test` and `settings-layer-test` were tries whose work is on `main` already; `epg` is the daily guide and stays.
- 2 Jan (159) — (1) **The logo on black, its letters green to pale mint** (his pick 1 of 3, his own letters untouched): banner, icon, opening, welcome and About.
  Shown and dropped the same day: other names (tvapp, tvup and Sora are used by others; a quick search found nobody using galsa) and letters like Apple TV's.
  (2) **Remove in a playlist's options has a red focus** (`danger`; owner: red says "careful", and under the remote it turned green). Only there: the question
  that follows stays green, the PIN is enough (owner). Not yet seen on the TV.
- 2 Jan (158) — Owner's three notes: (1) **Search tiles say what tells them apart** under a shared logo, with the quality badge, as on Live TV ("bbc" showed fifteen
  tiles all alike); worked out with the search itself (`SearchFound.labels`, `badges`), from the whole names, no category's lead words dropped. Two channels of the very same name still look alike.
  (2) **Languages** in two columns: English, Français, Español, Deutsch, Nederlands / العربية, Türkçe, Português, Русский, 中文 (`AppLanguages`, read two to a row).
  (3) **Movies / Series with nothing in them:** the tab's icon, large and faint, and "No movies" / "No series" in the panel that stood empty (his pick 1 of 3); the grey sentence
  beside it was in English in every language, now translated. Shown and dropped: the logo on black with a green last letter. Not yet seen on the TV.
- 1 Jan (157) — **The app is now galsa TV, with the owner's new logo** (his name and picture): banner, icon (the a with the play triangle; 4 of 4), opening, welcome and About
  (mint to white; 2 of 2), every text in all languages, README and its pictures. Shown and not taken: the word drawn with STV's letters, a flat green. What keeps the old name is in section 3.
  Not yet seen on the TV.
- 31 Dec (156) — **Moonlight** (8) in place of Lavender: his picture of a moon over layered mountains, blurred (his pick over the sharp one), painted in code like the other
  three scenes. Not yet seen on the TV.
- 31 Dec (155) — **Lavender** (8) in place of Sky: on his TV the clear blue came out as one flat colour. His photo: a silver tile (169,176,189) shows as (124,173,254) and any clear
  blue as full blue, so backgrounds must be **muted** to keep a fade there; one matched exactly to his TV would be beige for everyone else (shown, not taken). Tiles' shadow no longer
  narrower than the tile (the dark ones' bottom corners looked cut). Not yet seen on the TV.
- 30 Dec (154) — **Channel tiles' shadow under them only** (owner's photo: dark tiles looked blurred at the edges; the black shadow all round melted into them). Drawn in
  `ChannelCard` instead of `.shadow`; posters keep theirs (not asked). **Sky** (clear blue, 8) in place of Mountains, his pick. Not yet seen on the TV. His TV strengthens blue.
- 30 Dec (153) — **Four new backgrounds in place of the last four** (owner's photo and pick): Mountains (8, was Night sky), Sea sunset (9, was Sunset), Stadium (10, was Mint),
  Flowers (11, was Lavender); whoever had one of the old four now sees the one in its place. They look like photos far out of focus, dimmed, but are painted in the app
  (`Backdrops.scene`, kept as a small picture and stretched, so they cost a TV nothing per frame): **no photo, no rights**. He saw them as pictures, not yet on the TV.
  Shown and not taken: frosted glass for the panel, an Apple-like look (white focus), desert, night mountain, galaxy, planet, cinema curtain.
- 30 Dec (152) — **Search with the TV's own keyboard** (owner: letters typed there never showed): the field now holds what is typed itself (`TextFieldValue`)
  instead of waiting for the model; while it is open the field shows its hint and "Back when you are done" under it. A low, pale "TV keyboard" button under
  the letters opens it (his pick), as does OK on the bar. One Back closes that keyboard and brings the letters back (it took two). The lost letters never happened on the emulator;
  on his TV they now show (owner, 30 Dec). **First install opens on Clouds**; an update without a chosen backdrop stays grey.
  README has six pictures of the app with made-up channels (`docs/`).
- 29 Dec (151) — **Select several** (owner's photo, 4 notes): (1) the tabs are faded and out of reach (`Tabs.locked`; the same while arranging Favourites);
  (2) Back from the tiles goes to the panel's rows, a second Back ends it (it ended at once), and sideways from the rows returns to the tile left;
  (3) one short line at the foot instead of three (the French one was cut); (4) "1 sélectionnée" in the singular. Back from the marked channels'
  colours lands on their row (the focus was lost). Asked and dropped: a second OK to take several out of Favourites. Seen on the emulator, all but the last fix.
- 29 Dec (150) — **Tile colour page** (owner's photo): (1) the colour under the remote grows and the others fade (his pick 2 of 3; the green ring was lost).
  (2) **Fixed: the channel's tile takes the colour under the remote at once**; since 15 Dec it did so only after Done (`tilePreview` was read only inside a
  `SideEffect`, so nothing redrew). Left idle, the old colour comes back. (3) Auto / Light / Dark: a tick at the row's end on the chosen one, no
  empty circles (they stood out of line). Seen on the emulator, not yet on the TV. The tabs of (149) were seen on the TV and liked: leave their movement as it is.
- 29 Dec (149) — Tabs (owner on 770: the press was no longer felt, the movement too heavy): OK makes the marker and its words dip for a moment (`TabMove.dip`,
  no shade), the glide is about twice as fast and the stretch takes 200 ms (was 320). Seen on the TV, liked.
- 29 Dec (148) — **Tabs all green, one soft marker** (owner on 769: not smooth, a quick dark shadow on OK, drop the tabs' own colours). The blink was the new
  page's panel starting faint without focus, plus the system's press shade; both gone. Stretch and marker now live in `TabMove` / `TabMotion`, outside the pages,
  so a page change does not cut them; the marker is a spring without bounce. Seen on the emulator (film, frame by frame), not yet on the TV.
- 29 Dec (147) — **Tabs: one marker** (owner's idea, picked from a video): the green focus square slides from tab to tab, no white one; the open tab
  turns grey (still stretched) when the remote leaves it, and OK takes the new one from green to its own colour. Not yet seen on the TV. Asked and dropped the
  same day: Arabic with the panel on the left as in English (the mirrored page stays).
- 27 Dec (146) — (1) **The sleep timer's watch is back exactly as it was** (rim, strap, colours): the flat one of (145) was seen on the TV and he liked the
  first better. (2) **Holding Up / Down in the player** passes over the channels fast (a step every 100 ms at most, was 350): only name, number and logo; the
  stream starts 300 ms after the last step, and the channels passed over stay out of the history (`zap(delta, passing)`, `zapEnd`). One press unchanged. Not
  yet seen on the TV. (3) Cleanup, nothing visible: the old Movies / Series glass menu, the unreachable Favourites page, their texts and colours.
- 27 Dec (145) — Owner's batch of five: (1) **the watch is flat, in the panel's glass** (no metal rim, no blue strap; same shape, size and movement; over the
  video and in the last-minute bar too). A ring with the stop time beside it was drawn, tried and dropped by him: do not propose another shape.
  (2)(3) **Playlists:** the tick on the playing one only, no empty circles, no lighter fill on its row. (4) **About:** wordmark, "Version" and the build's number, "You're
  up to date" with the tick, one button (his pick 1 of 3). (5) **Sideways from the Settings tab enters the open page** (`TabSide`), Settings only; the
  way back stays the side list. Backdrops drawn for him but left for later: black, plain navy, violet waves, violet light. Not yet seen on the TV.
- 27 Dec (144) — (1) **Back (or Cancel) from a page that adds a playlist comes back one step**, to the four ways, on the one it was opened from (owner: the
  focus jumped to the Settings tab; the entry page replaces the whole screen, so Settings is rebuilt: `lastEntry` remembers). The guide's Edit link the
  same; File keeps the four ways open behind the picker. (2) **Group channels by:** no fill behind the chosen one, the tick is enough (owner: it read as
  beige). (3) **Refresh and Edit in a playlist's row take the focus at the row's full height** (his pick 1 of 3: the focus shrank on them). Not yet seen on the TV.
- 27 Dec (143) — **The round tick shows on the chosen one only** in Languages, Backgrounds and Group channels by (owner, from a picture he sent): no
  empty circles on the rest, their room kept so no word moves. Playlists keep theirs (`ChoiceMark(ring = true)`). New looks for the sleep timer were
  shown again the same day (tiles, rows, big number, glass watch) and **dropped by the owner**: the watch stays. Not yet seen on the TV.
- 26 Dec (142) — (1) **Reload on the TV guide page turns and ends on a tick** like the playlists' Refresh (owner: "why not here?"; `rememberReload`,
  `ReloadMark` for both; `TvState.epgLoading` says a guide is downloading; an error from before is cleared when Reload is pressed). (2) **Edit's icon** is
  a pencil over a square, on playlists and on the guide's Edit link (his pick 2 of 4: the outline pencil of 141 was not nice). (3) **Reset order asks for the
  PIN** once one is set (it brings hidden groups back); with none, a second OK as before. Not yet seen on the TV.
- 26 Dec (141) — (1) M3U / Xtream / guide address pages: **Save & load is green only under the remote** (owner: two green things at once), still wider
  than Clear and Cancel (his choice: saving matters most). (2) **Refresh says it is working:** its arrows turn (one whole turn at least) until the list is
  in, then a tick for a second and a half; on a failure they just stop, the reason in red below. (3) **Edit is a pencil the size of Refresh**, not a word
  (a long word in German made them unequal). Not yet seen on the TV. Still to be seen by anyone: the first-playlist loading page of (140).
- 26 Dec (140) — (1) Languages: the round tick is at the row's far end, as in Backgrounds (owner: before the name it left the end empty); playlists and
  Group channels by stay. (2) **First playlist on a fresh install:** while it loads, the wordmark, the filling line, its name and "Loading…" take the
  cards' place (picture 1 of 3); if it fails the cards come back with the reason. A link or Xtream added later in Settings also shows by its own name
  (`importing` is set by `loadPlaylist` too). (3) **Loading backdrop:** the welcome page's near black fading to black, on first load and on every opening
  (`Backdrops.drawOpening`), instead of the grey of 8 Dec he found ugly; twelve others drawn. Not yet seen on a TV. 761's tick works well for him.
- 26 Dec (139) — **Settings' mark of a choice is a round tick** (owner, after nine pictures and videos; from a checkbox GIF he sent, "the last one, but
  round"): languages, backgrounds, playlists and Group channels by use `ChoiceMark` (empty ring; green disc with a white tick, white with a green
  tick under the focus; a third of a second when the choice changes). The player's and cards' menus keep `RadioMark`. Not yet seen on the TV.
  760's slide after Settings: no complaint so far.
- 25 Dec (138) — **After Settings the next page slides out too** (owner, on 759: "a slight lag closing Settings and opening another tab", his idea,
  a video in chat): channels, posters or search results come out from behind the panel in 0.24 s once they are built (`LocalArrival`, `slidesOut`),
  and Settings goes back in 0.16 s, not 0.2. Only after Settings. Not yet seen on the TV: if the slide stutters while logos load, drop it
  (`arrivals++`) and keep the quicker closing.
- 25 Dec (137) — **Settings, the owner's five** (758's sizes and light shadow worked for him, "but something is missing"): (1) **Parental control is three
  squares** (Locked, Hidden, Sections; icon, name, count) in the middle with Change PIN under them, picture 2 of 3; OK opens that one's list in
  their place, five tiles a row, Back returns to its square, an empty one opens nothing; the shelves of 8 Dec are gone. (2) Short pages sit in the
  middle. (3) **Leaving Settings slides the page back behind the panel** (0.2 s), then the other tab opens (`leavingFor`); the glass under the
  panel fades with the slide, as two sheets read as a doubled panel. (4) In Arabic, OK on a section now goes to its first option, not to "Edit"
  (`enterPage`). (5) **One or two lines at the foot say what the focused option does** (`Modifier.explains`, his idea; picture 1 of 3), in all languages.
  Seen on the emulator in English and Arabic; not yet on the TV: if leaving feels slow, shorten the 200 ms.
- 25 Dec (136) — **Settings' options smaller, the panel's shadow lighter** (owner, after seeing 757 on the TV: "too large", and he asked what
  the shadow was; picture "ب"): the whole page is drawn ×0.9 (`SettingsCard`), languages and backgrounds 52 dp before that; the shadow .28 over
  22 dp instead of .6 over 40. On trial: he said "let's see, then judge"; the other picture had no shadow at all. Not yet seen on the TV.
- 25 Dec (135) — **Settings on a layer behind the panel** (owner, his own idea; nine pictures and a video in chat, he picked "ب"): the page is
  no longer a separate smaller card but the panel's black glass, whole and rounded, lying behind the panel and as tall as it, the panel's
  shadow on it (a gradient, no blur). It slides out from behind the panel in a third of a second when the Settings tab is opened, not
  between sections (`settingsLayer`, `SettingsCard`; the numbers of where the panel is drawn are in `panelGlass`: change them with
  `GlassPanel`). Rows 48 dp (`SettingHeight`), Parental control's tiles 104×65 (sizes: see 136).
  Seen on the emulator (English and Arabic), not yet on the TV: if the slide stutters there, start `slide` at 1f.
  The owner said the same day that (129) channels opening faster, (132) the switch, (133) the guide's buttons and (134) Move work well on the TV.
- 24 Dec (134) — **Move in Favourites takes the channel in hand at once** (owner: it wiggled, but the arrows only walked past it until a
  second OK): options › Move, the arrows carry it, OK puts it down; then OK lifts another, as before. Not yet seen on the TV.
  **Clean-up in the same push**, nothing changes on the screen: the series folders by origin (`TitleOrigins`), the other focus colours,
  the left-to-right grid option, unused parameters, 20 texts nothing shows, test libraries without tests. The TV guide's programme
  stories were read and kept in memory (up to 400 letters each) and never shown: no longer read.
- 24 Dec (133) — **TV guide's buttons in one frame** (owner, picture 2 of 4): Edit link, Reload, Remove, an icon and a word each,
  the same strip as Playlist's "Group channels by" (owner: like that one, not the error card's sliding green; `ButtonFrame`;
  `FocusPill` is gone, nothing else used it). A new look for the
  sleep timer was shown the same day (dial, flip clock, moon, tiles) and **dropped by the owner**: the watch stays. Not yet seen on the TV.
- 24 Dec (132) — **On/off options are a switch** (owner, "like the iPhone"; a lamp, two words and a side line were shown and not
  taken): `CardRow(on = …)` / `SwitchMark`, on Settings › TV guide (Arabic TV guide, Reminder sound), the only two there are. The ring
  stays for one of several (language, backgrounds, playlists). Any new on/off option takes the switch. Not yet seen on the TV.
- 24 Dec (131) — **Arabic TV guide beside the playlist's own** (owner; back after he cancelled it on the 23rd): Settings › TV guide ›
  "Arabic TV guide", off by default. Loaded after the playlist's guide; a channel it has takes its programmes from it alone
  (`mergedGuide`, tested), one guide failing leaves the other. Matched by id or exact name, as before: Xtream lists may match few.
  Seen on the TV: the owner likes it.
- 24 Dec — **Old-TV static when changing channel, taken out again** (was in 752, off by default; gone since 132): one picture of noise moved about to stay light looked to the owner like two pictures sliding over each other.
- 23 Dec (130) — **Tile names kept across updates:** the lists' clean names, labels and badges (`TileNameCache`) hang on a number
  of their own, `NAMING_RULES`, not on the app's version, so an update no longer works them all out again. **When you change how
  tiles are named, raise it by one**; `NamingRulesTest` stops the build when that code changes (its message gives the new print
  to paste). This first update still works them out once; the gain shows from the next one.
- 23 Dec (129) — **Channels open faster:** the live player shows the picture after 0.8 s gathered, not 1.5 (`Players.create`;
  films and episodes keep 1.5 s; 3 s after a stall as before). On trial: if channels stutter in their first seconds, put
  `startMs` back to 1_500. Not yet seen on the TV. Pausing a live channel was discussed and **dropped by the owner** (no more
  buttons or options that crowd the design): do not bring back unasked.
- 23 Dec (128) — Owner's two notes: (1) **Live TV, open region** (video: each Up, the last country vanished half way out "as if it
  fell", leaving an empty place): 8.6 rows fitted and `wholeRows` hid the cut one. Now exactly nine (`OpenRows`, `rowToFit`,
  tested; rows ~1.5 dp lower, panel unchanged), four above and four below the focused one, sliding out at the edge. In the
  other side lists of Live TV the cut row shows while the list moves and fades when it rests. (2) **Player's bar:** the
  programme's name runs up to 12 dp before the programme line (it was held to the group's 110 dp). Not yet seen on the TV.
- 23 Dec (127) — **Purple tiles «Content not viewable in your region»** (owner, VPN on): Imgur, home of 68% of the public logos,
  sends that picture to the UK (or a VPN through it). `BlockedPictures` (data/, tested) tells it by the same bytes also coming for
  an unrelated channel's logo, not by its look, so a new picture is found too and a group's shared logo (BBC) stays. The tile
  then shows the channel's logo from another host (index lines "o", few have one) or its name; nothing is cached, and Imgur is
  asked again once a minute. One small extra picture per start. Purple ones cached before: TV settings › STV › Clear cache.
  Not yet seen on the TV.
- 23 Dec (126) — **Error card, a small hint** (owner): when a channel that does not play has [Geo-blocked] in its name, the line
  says «This channel only works in its own country.»; with [Not 24/7], «This channel is not on air all day.»
  (`whyNotPlaying`, tested; both: the country). No mention of a VPN (owner). A VPN or proxy per channel inside the app was
  weighed and dropped the same day (needs servers in each country; Proton offers no proxy). Not yet seen on the TV.
- 22 Dec (125) — **Previous channel** (owner's idea): first row of a channel's options over the video (long OK, then OK), focused,
  the label small over the channel's name. A channel counts once watched 20 s; one left by this row counts at once, so it goes
  back and forth (`watchedAfter`, tested; two keys in memory, no timer, not saved). No row when there is none, or it is locked
  or hidden. The card keeps its exact size (owner): the row uses the empty room at its bottom. If the previous channel is not in
  the list now playing from, CH+/CH− go on in All channels. Not yet seen on the TV.
- 22 Dec (124) — **Channel options over the video:** after Back from the sleep watch, Up lost the highlight or jumped over
  Lock / Rename: the watch, unseen behind the options, took the focus. It takes it only while it is turned to the viewer.
- 22 Dec (123) — **By country:** (1) a country in the channel's **name** decides its country, before the tag and the id
  (`.uk`, `.sa` say where the company is): MBC Masr in Egypt, AMC Hungary in Hungary (`namedCountry`, tested). Two countries
  in a name, or a word that is often something else (Georgia, عمان), leave it to the tag / id / category as before.
  (2) New entry **"Arabic international"** (`ArabicAbroad`, a globe for a flag), first among the Arab countries: channels
  that speak only Arabic of companies outside the Arab world (DW Arabic, BBC Arabic, France 24 Arabic).
- 22 Dec (122) — Owner's batch of three: (1) **Favourites:** taking one out there closes its options and the focus goes on to
  the next tile (`nextAfter`, tested; it was sent to the missing tile and froze); an arrow toward the tiles leaves a channel's
  options, as Back does; "Select several" in Favourites offers "Remove from favorites" for all marked. (2) **Channel grid,
  Down / Up held:** a step no longer works out the whole grid again (`GlideToFocus` and `OnFocusMove` read the focused key
  themselves, each tile knows by a derived state) nor goes through the whole list for the focused tile (`focusedIndex`). Do
  not read `focusedKey` in the grid's own body. (3) Up / Down never leave the tiles (Live TV, Search, film and series lists):
  `stayInGrid`; from Search's results Up fell on the Settings tab. Not yet seen on the TV.
- 22 Dec (121) — **Dead links** (owner: several Egyptian channels did not answer until he pressed Refresh). A live channel that
  fails twice, or shows nothing in 10 s, has the playlist downloaded again quietly (`freshLink`; at most once in 10 min, not
  offline, an Xtream account's films left alone); if its link changed it plays the new one by itself, waited for up to 15 s
  more before the error card. The daily refresh is also checked when the app comes back from memory (only a cold start did).
  **Keys follow the links:** a channel's key holds its address, so a changed link used to lose its favourite, lock, name,
  logo…; `movedKeys` (data/MovedLinks.kt, tested) matches old to new by name + category, and all of it moves at once.
  No hourly refresh (weighed with the owner: heavy, and it would not catch a link that has just changed).
- 22 Dec (120) — Sleep timer, owner's batch of four: (1) the number in the watch counts down by itself while in view (woken
  once a minute); (2) the watch sits 10 dp above the middle; (3) the warning a minute before is a slim bar at the bottom,
  nothing dimmed, with the small watch counting the seconds and "30 more minutes" (`SleepWarning`; it was a big card in the
  middle); (4) "Sleep timer" is the last row of a channel's options over the video (long OK), with OFF or the time at its end:
  the card turns over to the same watch, smaller (`SleepWatch(small = true)`, all of it at ×0.68); OK closes the card, Back
  returns to the options. Turning the TV off when it ends was dropped (needs device admin). Not yet seen on the TV.
- 22 Dec (119) — Sleep timer, after the owner saw it on the TV (he liked it): the watch and its strap sit in the exact middle
  of the card, with or without «Stops at» under them; one quiet line at the bottom, «OK or Back to confirm»; OK presses the
  watch in a touch (to 94% and back, ~200 ms) and goes back to the list. A choice still counts at once.
- 22 Dec (118) — Sleep timer off reads "OFF" in every language, in the watch and beside its name in Settings (owner's
  idea; the only untranslated word: the translations are long and, in French, Spanish and Portuguese, plural).
- 22 Dec (117) — (1) Opening a locked channel from its tile (Live TV, Search) asks the PIN in the side panel, like locking
  one, not on a card over the tiles; left without the PIN, the focus goes back to the tile. Several at once (lock, hide)
  and locked films keep the card. CH+/CH− still skip locked channels (owner asked, kept). (2) Sleep timer is a **wristwatch**
  (`SleepWatch`, the owner's own idea, picture "هـ"): the minutes left in the watch in mint, the choices (Off, 15, 30, 45, 60,
  90, 120, 180) on its strap, which slides with Left / Right (280 ms); «Stops at 23:00» under it; the grey rim lights up
  in focus. The strap widens toward its ends: he tried the other ways (narrowing, straight) and kept this one. The line
  (`SleepTimeline`) and its Off button are gone. Its colours are the picture's own (`WatchStrap`, `WatchRim`… in Palette.kt).
  Not yet seen on the TV.
- 21 Dec (116) — Owner's batch: (1) Select several: two quiet centred lines at the bottom of its panel («Select several
  channels at once.» / «Press OK to select, then choose an action.»), no frame; (2) after a PIN the focus goes back where
  it was asked from: `CardUp` marks the PIN card (its own window) and `RestoreFocus` waits until it is gone (a request made
  while it was up was lost, then the next press started at the tabs); a locked channel's PIN card left without playing
  sends the focus back to its tile; Settings asks again once the panel has swapped back; (3) Live TV › Favourites is built
  once per change (`favoriteList`), not on every redraw: a new list each time made the grid recount its tiles at every
  step (heavy) and could lose the focus. Not yet seen on the TV.
- 21 Dec (115) — Error card buttons (owner, option 4 of the pictures + the sliding video): both the same width in one
  frame across the card; only the focused one is green, and the green slides between them (280 ms) like the tab square.
- 21 Dec (114) — Player error card back to the one from before the dinosaurs (owner): «Can't play this channel», the
  channel's name, «The stream is not responding right now.», Retry and Next channel each on its own. Offline the same card
  says «No internet connection» / «Back by itself once you're online.» with Retry and Network settings. Gemini's card (112) is gone.
- 20 Dec (113) — Owner, after the TV: the favourite star is back as it was before 112 (the carved one is undone).
  Back from a search result the page shows the results it had at once (`LastSearch` keeps them while the result
  plays); they vanished for a second while the same search ran again.
- 20 Dec (112) — Owner's batch of three: (1) Back from a search result: the results grid opens with that result's row
  in view (a row above it), so the focus lands on it again (it was never laid out further down); (2) the player's error
  card is Gemini's look the owner sent: the channel's number (mint) | name in a small frame, «Couldn't play the channel» /
  «No internet» (18 sp, white 86%, smaller and less white on purpose), Retry + Next channel, or Retry + Network settings
  offline (Wi-Fi settings, the TV's settings if missing); the icon and the second line are gone; (3) a carved favourite
  star, undone in 113 at the owner's word.
- 20 Dec (111) — Owner (option A of the pictures, "as it is"): the player's error card is a quiet glass card (400 dp,
  centred): a drawn TV with a cross (Wi-Fi crossed out when offline, `ErrorGlyph`), «Channel not answering» / «No internet
  connection», a quieter line, Retry · Next channel together in one frame (`CardButton(inFrame)`). Dinosaurs removed.
- Older ones, up to 19 Dec (also what was tried and dropped, and why): `docs/history.md`. Search there before proposing something anew.

## 6. Problems not solved or not confirmed
- **Very big playlists:** since 8 Dec (24) the live channels show first; the rest still takes minutes to read in the
  background on a TV.
- **Screen edges:** side margins are 33 dp (Android TV's safe area is 48): the owner should say if anything is cut on his TV.
- **Redesign not yet like the mockups:** search results are one grid (mockup grouped channels / movies / series). Open region's fixed heading not tested on real data.
- **Not confirmed on the TV:** the previous/next episode buttons, the series folders, the background name work on a big list (section 5); 534–537 (section 5b). The film bar's preview picture was removed on 4 Dec (`e55dba9`).
- **Still listed as not tried from before 493:** moving a region to the bottom; Settings navigation and the parental-control lists; the red update dot (only shows when a newer version exists); the order of the opening dots.
- **Country order saved before version 489 may still be on the TV** (Asia at the top); the owner was told to move it back himself.
- **The iptv-org playlist** has many channels blocked outside their country (Geo-blocked): not an app bug.
- **Logo image cache** is 64 MB (`StreamTvApp.kt`); with ~19 000 channels old logos may be downloaded again. Raise it only if the owner sees logos slow to come back.

## 6b. The Arabic TV guide's daily job
- `tools/tv_guide.py`, run every day by `.github/workflows/guide.yml` ("TV guide"; by hand: workflow_dispatch), publishes
  `https://raw.githubusercontent.com/walidplayx-debug/streamtv/epg/guide.xml.gz` (branch `epg`, one commit). The app reads that
  address: do not delete the branch. No stv.apk.
- Source: the big guide of `iiMNM/arabic-epg` (~310 channels). Its elcinema.com channels were 5 hours early and its Rotana ones 3:
  those are read from elcinema.com itself, the shift worked out each day from MBC, Roya, dmc… Channels whose hours two sources
  disagree on are left out (`DOUBTFUL`). The other channels were not all checked.
- **English titles on foreign film channels (owner, 24 Dec: "ذا بلوت اغاينست اميركا"):** MBC 2, Action and Max from Shahid's English
  schedule; OSN Showcase, Action, Premiere, Hollywood and Comedy from elcinema.com/en (`in_english`: same minute, then the same title
  elsewhere). Stories stay Arabic; MBC 4 and the Arabic channels are left alone. osn.com's own data is encrypted: not used.
- The big guide mixes up some OSN channels: Hollywood, Comedy and Yahala are read from elcinema.com; Kids, Mezze and Yahala Aflam are out.
- Commit changes to these two files alone with `[skip ci]`, so that no app update goes out. GitHub stops a daily job after 60 days
  without a commit in the repository.
- The app can be compiled and tested where the agent runs, if dl.google.com answers: the Android command-line tools with platforms 34 and 35
  and build-tools 35.0.0, then `ANDROID_HOME=… ./gradlew testDebugUnitTest lint`. When Maven Central answers 429, an init script outside the
  repository that swaps its address for `https://maven-central.storage-download.googleapis.com/maven2` gets through.

- **Licence of the repository:** none, and the owner wants none (2 Jan). "All rights reserved" would not go with `media3-ffmpeg-decoder` (Dolby / DTS sound),
  which is GPL-3.0 and ships in `stv.apk`; look at this again before a wide publication.

## 7. Proposals discussed but NOT built (do not build without asking)
- **Shown as pictures or videos on 24 Dec, dropped by the owner:** a soft fade on coming back to the app; the Arabic layout with the
  panel on the left; slanted "racing game" menus; an opaque glossy / satin black panel; one frame around panel and tiles; the
  whole side black instead of the floating panel. Also shown, not chosen: the new channel's logo on its colour while it opens.
- **Side channel list restyle** (16 Dec): tried twice from mockups, (86) and (88); both reverted. Later the same day the
  owner asked himself for the main panel's look and built it as (92). The header options he did NOT pick (tab-like squares
  with icons, name + square arrows, neighbours faded with dots): do not bring back unasked.
- **Sections inside a big country** (15 Dec): a country with 300+ channels (USA) with a ▸ of its own opening All / News /
  Sports / Music / Movies / Family / Other, one section per channel. Built as (84), the owner tried the idea and cancelled it
  in the same hour (85). Do not bring back unasked.
- **Channel list panel + live preview** for providers whose channels share one picture (owner's sketch, 8 Dec: a list
  sliding out from behind the panel, a preview on the right): turned down by him the same night — with Tidy names the
  tiles' labels tell such channels apart (beIN HD1…HD9, Alwan 1…10). Do not bring back unasked.
- **Auto-hiding a shared provider picture** (13 Dec): when the channels under one picture share no common word
  (Syria Plus on "بقعة ضوء", "أخوة التراب"…), drop the picture and write the name large; plus cleaning "Sy:.", dots and
  HD from names in the player's channel list. Pictures were sent (after.png); the owner **cancelled the idea** before
  anything was built. The manual **Remove logo** (59) stays the way. Do not bring back unasked.
- **Settings in one style** (owner, 8 Dec: "each section has its own design"; postponed by him to later): A = every page
  a title + grey value line, then one glass frame of the same width holding the page's own control (wheel, shelves,
  timeline stay) — recommended; B = rows with rings everywhere (wheel and timeline go). Pictures were sent; pick pending.
- Top bar: a movement as the focus goes from tab to tab (5 Dec). Owner wants it **later**; options shown: jump (now), glide (recommended), stretch, fade.
- Opening screen: the owner dislikes the three dots, but turned down a line, a filling line, a ring, a breathing logo and small text ("too ordinary"). Dropped for now; bring bolder ideas only if he asks again.

## 8. Important files
| File | What it holds |
|---|---|
| `CLAUDE.md` | Work rules and the owner's design rules. **Read it first.** (Read automatically.) |
| `.claude/skills/release/SKILL.md` | Release steps: commit, push, wait for the build, fix |
| `app/src/main/java/com/streamtv/MainActivity.kt` | Entry point, Back handling, StartCover |
| `…/ui/MainScreen.kt` | Main screens: Live TV, films, series, side lists, settings, search, tiles, film and series pages |
| `…/ui/PlayerScreen.kt` | Live player: bar, TV guide, reminders, track menus, error card |
| `…/ui/VodPlayer.kt` | Film and episode player (bar, preview, prev/next episode) |
| `…/ui/Players.kt` | Player helpers (holds the unstable Media3 call kept for lint) |
| `…/ui/Palette.kt` | Colours, `FocusGreen`, `pageBackdrop` |
| `…/ui/ChannelGrouping.kt` | Sections, regions, country/category grouping, `foldLanguages`, `moveRegion` |
| `…/ui/ProviderNames.kt` | Cleaning provider names, tile labels |
| `…/ui/ChannelLogo.kt`, `data/LogoIndex.kt`, `data/LogoSearch.kt` | Logos: lookup, stand-ins, picks |
| `…/ui/MovieGenres.kt`, `data/Series.kt` | Film genres; series, seasons and episodes |
| `…/ui/MainViewModel.kt` | State (TvState), preferences, reminders, hide and lock, history |
| `…/ui/Hints.kt`, `ui/UpdateNotice.kt`, `ui/AppUpdate.kt` | Tips; update dot and update check |
| `…/ui/Strings.kt`, `StringsMore.kt`, `ExtraStrings.kt` | Texts; `ExtraStrings.kt` holds new strings' translations in 9 languages |
| `…/data/XtreamApi.kt`, `M3uParser.kt`, `PlaylistRepository.kt` | Playlist loading (Xtream API first, `get.php` fallback) |
| `…/data/XmlTvParser.kt`, `EpgRepository.kt` | TV guide |
| `…/data/PlaylistPreferences.kt` | DataStore keys (`live_list_choice`, `programme_reminders`…) |
| `app/src/test/java/com/streamtv/{ui,data}/` | Tests: Region, Guide, Pin, ProviderNames, CountryRuns, GroupCountry, ScrubStep, PlaylistGuide, GuideAddress, M3uParser, Resume, SharedLogo, Shows |
| `tools/gen_channel_languages.py` | Generates channel-language data |

Not in the repository and not guaranteed to exist in a new session: `/tmp/tools/addstr.py` (adds a JSON of translations to the 9 languages) and `/home/claude/stv-logo/src/stv_mark2.png` (logo source).

## 9. Last state of the code
- **Branch:** `main` only. Version numbers are CI run numbers; the latest is in "Latest changes".
- **Access:** to push, the session needs the repository attached with push access.

## 10. Rules to follow (from `CLAUDE.md`, plus what the owner asked in this project)
- **Language:** reply in Levantine Arabic, short, phone-friendly.
- **Four rules:** state assumptions and ask when unclear; least code; touch only the lines the change needs; logic bug → failing test first in `app/src/test/`, then the fix (screen-only issues: say how to reproduce on the TV).
- **For every photo, video or note:** say in a line or two what you understood, ask "anything else?", **change nothing** until he writes «بلّش» / «اعمل هدول». Notes come in batches.
- **Before any change:** think like an ordinary user (what happens if he presses here, where does he end up).
- **Proposals:** pictures or short videos sent in the chat (SendUserFile), because interactive previews do not show on his phone; ordered right to left; the current look first, then 3–4 options and one recommendation; no long explanation.
- **Every visible string** goes through `t("English")` with translations in all 9 languages (fr, ar, es, ru, zh, tr, de, pt, nl) in `ui/ExtraStrings.kt`.
- **Colours** come from `ActivePalette.current` only.
- **One topic per commit.** Message: what changed for the viewer and why. Use the attribution the session itself gives (earlier commits used `Co-Authored-By: Claude Opus 5.5` and a `Claude-Session:` link).
- **Do not wait for the build:** push and send the run's link right away (the owner follows it); check the result at his next message and fix a failure.
- **Update this file in every push** that changes the app.
- **Tokens:** the owner wants short answers and short conversations; a new conversation starts from this file.
- **Light on the TV:** no endless animation, no polling without need, nothing loaded before it is shown (TVs have little memory). Every screen must work with D-pad, OK and Back, and in RTL (Arabic).

## 11. Next step
Waiting on the owner for:
- how the black logo and the red focus on Remove (159) look on his TV;
- whether he wants channels told apart only by a number ordered by number ("2" before "12", e.g. شاهد وثائقية): asked, not clearly answered; not built.
