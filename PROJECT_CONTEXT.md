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
- **Android versions:** minSdk 23, targetSdk 34, compileSdk 35. `versionName` is "1.0.1"; `versionCode` comes from CI (`ciVersionCode`).
- **There is usually no Android SDK where the agent runs. GitHub Actions is the compiler.**
  - Workflows: `.github/workflows/build.yml` (build, lint, tests, publish `stv.apk` to the `latest` release) and `screens.yml`.
  - The version number is the CI run number, written as `Version code: N` in the release notes.
  - **A push to `main` is a release to every user.** A failed run publishes nothing.
- **Notes from earlier sessions (carried over, not re-checked now):**
  - A push sometimes starts no run. Start it by hand:
    `gh api -X POST repos/walidplayx-debug/streamtv/actions/workflows/build.yml/dispatches -f ref=main`
  - The `gh` GraphQL API is blocked; use the REST API (`gh api repos/...`).
  - The emulator's test playlist (a public Xtream test server, a few films and 3 series) is in `.github/screens/run.sh`; the owner has it too.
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
- **Lists:** side lists keep the focused row in the middle (`CentreFocus`). By language: first 10 languages, the app's language first, rest under "More languages" (`foldLanguages`). By country: regions that open and close (`byRegion`, `regionsOf`, `shownSections`); a country moves only inside its region (`sameRegion`); a region moves from its heading, held OK › Move section (`moveRegion`, tested). The order heading ("BY COUNTRY / LANGUAGE…") is always shown under All channels (12sp, Muted). Search has no filter tabs.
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
- 19 Dec (110) — Owner: Refresh in the playing playlist's row brings back the guide the playlist names (M3U first
  line or the Xtream account's) after it was removed in Settings, when no other guide is set (`takesPlaylistGuide`, tested).
- 19 Dec (109) — Owner: the two help lines under the side panels (108) are dropped (they cut the last option); the
  marking tick stays drawn above the focused tile.
- 19 Dec (107) — Owner (pictures): while marking several the focused tile keeps its size and takes the green frame
  (`ChannelCard(marking)`); a channel's option rows are lower (36 dp, 15 sp) so all fit the side panel.
- 19 Dec (106) — Owner: the ready lists are dropped altogether (Kids / Sports / My list, Add to list, their rows in
  Live TV); Favourites as before; Select several stays without Add to list. `focusRestorer` removed from the Settings
  page: entering a section's page left the focus nowhere; after a PIN the focus goes to the page's first row again.
- 19 Dec (105) — Owner's batch: (1) Playlist › Edit is a page of its own (Add a playlist and Group by hidden while
  it is open; the video showed the page scrolling and jumping); (2) a channel's options have one "Add to list ›" row
  (side panel only) opening Favorites / Kids / Sports / My list with a tick at the row's end (`ListChoices`); (3)
  "Select several" (Live TV grid): OK marks tiles (green tick), the side panel (`SelectPanel`, face 4) offers Add to
  favorites, Add to list, Lock, Hide (PIN asked once), Tile colour for all; Back or Done ends it; Rename and Search
  logo stay per channel; (4) Up/Down never leave a Settings page (only sideways to the sections).
- 19 Dec (104) — Owner's batch of five: (1) changing the PIN numbers its steps (Current PIN / New PIN / Confirm,
  1/3…3/3, `PinPrompt.changing`, `PinFace.title/step`) and ends on a green tick "PIN changed" in the panel (`PinChanged`);
  (2) the Settings page keeps its last focused row (`focusRestorer`), so coming back from a PIN or a screen lands where it
  was; (3) Left from Group by goes to the sections (only the far end stays); (4) after "Show list" in Parental control the
  focus goes to the hidden channels, no longer lost; (5) three ready lists beside Favourites: Kids, Sports and My list
  (My list behind the PIN, never reopened on start): rows with a ring in a channel's options, shown under Favorites in
  Live TV once they have channels (`ChannelLists`, prefs `list_<name>`).
- 19 Dec (103) — Owner's batch of five: in Settings the PIN pad is pushed into the side panel (`PanelSwap` + `PanelPin`,
  `settingsPin`) instead of the card, the focus going back where it was asked from; Group by in one strip (only the
  chosen filled); a thin line above it and a grey heading; an empty ring before the playlists not playing; backdrops
  Night sky (in Sky's place, 8) and Slate (in Coffee's, 4), darker and easier to watch.
- 19 Dec (102) — Owner (pictures, "less crowded"): Settings › Playlist redone. The playing playlist first, its row
  holds Refresh (two round arrows, `SyncMark`) and Edit after thin lines; names take the room there is, then "…"
  (rename keeps at most 30 letters). The five pills are gone: one "+ Add a playlist" row opens M3U / Xtream / File /
  Phone in the same card (Back returns). Edit lists Rename / Change link / Remove one under the other (`ActionRow`).
  Group by: all four in one row (`ChoiceBox(compact)`). Over three playlists: the focused one kept in the middle, "2 / 24".
- 18 Dec (101) — Owner (pictures of 62/50/45% on a TV): the error card drawn at 64% (`scale(.64f)`), 40% of the
  screen's width; layout unchanged inside.
- 18 Dec (100) — Owner, on (99): the error card is wide and short like a TV screen (600×338 dp, 16:9), Gemini's
  dinosaurs (cut from the owner's pictures, `res/drawable-nodpi/dino_*.png`, `DinoPicture.kt`) on the start side, words
  and two equal 140×44 buttons beside them (focus stays the app's green). A stepped old-game movement three times when the
  card opens, then still (hop + sparks; "?" + snow). The hand-drawn `PixelDino.kt` is gone.
- 18 Dec (99) — Owner (pictures shown): the player's error card has a still green pixel dinosaur (`PixelDino.kt`) and a
  light word. TV offline (no internet network, or not online and the address lookup failed, `tvOffline`): the dinosaur
  bites the cable, «Oops! You're not connected», no reconnect attempts, and the channel starts again by itself when the
  internet returns (NetworkCallback). Otherwise: the dinosaur at a snowy TV, «Oops! Channel not answering». The channel
  name was dropped from the card (as in the picture). Films/series card unchanged. `OfflineTest`.
- 18 Dec (98) — Owner: the channel bar alone closes after 3 s (was 4); on its buttons or menus still 10 s. Also settled
  today, nothing built: no greyscale-only colours ("lifeless"), no floating/glass/shadowed bar buttons, no Settings card
  redesign (same-size card, white glass, colour options and Gemini's layout were all shown and dropped).
- 18 Dec (97) — Owner, on (96) seen on the TV: the faint lines between the side list's rows are removed ("not nice");
  do not bring them back unasked. The quality button stays.
- 18 Dec (96) — Owner (pictures shown, option A): the info bar has a quality button beside EPG (EPG stays at the edge),
  shown once the first frame comes: SD/HD/4K from the picture's real size (`pictureQuality`, ExoPlayer `videoFormat` on
  `onVideoSizeChanged`), not the name; OK opens a card above it (bar grey, flush with the bar's end like the other menus):
  size, then fps · codec and Mb/s only when the stream says them (bitrate is usually the provider's declared figure; the
  owner kept it). Channel name in the bar 5% larger (17.85 sp). Side channel list: a faint line (white 8%) above each row
  from the name to the end, none beside the focused row. `PictureQualityTest` covers the sizes and the card's lines.
- 16 Dec (95) — Owner, on (94) (photo at the end of Favorites: half a row under the name; names too small; too see-through):
  glass 95%; list padding 8 dp top and bottom and row height = (list height − 32 dp) / 9, so nine whole rows at the start,
  the end and with the focus centred (the old 6/22 padding pushed half a row in at the end); name 14 sp, group 11, logo
  30 dp, quality 10. Picture shown first, owner said «طيب».
- 16 Dec (94) — Owner, on (93) (photo: a faded half row under the list's name looked like wasted room): 9 rows in view, so
  the centred focused row has four whole rows on each side; text and logo a little smaller (name 13 sp, group 10, logo
  28 dp, quality 9); no fade at the top any more (rows go under the line below the name), the bottom fade stays.
- 16 Dec (93) — Owner, on (92) seen on the TV (photo) and an Apple TV video: the player's channel list is darker (glass
  90%), shows 8 rows instead of 10 with the earlier, larger text and logo (name 15 sp, group 11, logo 32 dp), and rows melt
  away 36 dp before the list's top/bottom edge, 6 dp clear of it, only on a side that has more rows (DstIn mask, the same
  way as the Movies/Series menu). Separator lines were shown as pictures and not picked. Screen-only, not unit tested.
- 16 Dec (92) — Owner asked (pictures sent, he picked each step): the player's side channel list now looks like the main
  pages' glass panel — same place and size (start 25 dp, 317 × 472 dp, centred +2 dp), corner 14 dp, `PanelGlass` at 85%
  (darker than the main 58% because it sits on video) with `PanelShine` and `PanelEdge`, the panel's thin line under the
  header. Exactly 10 rows in view (row height = list height / 10, whatever the TV's font scale); text, logo (26 dp) and
  header (title 14 sp, count 9 sp, arrows 17 sp) smaller. Header kept as ‹ name › (option A of four shown). Moving,
  focus, CH+/CH− unchanged. Screen-only, not unit tested. Not seen on the TV: open the list while watching.
- 16 Dec (91) — Player's side channel list now moves like the other side lists (owner picked it from a video): the
  focused row stays in the middle, a held arrow steps at the `ListPace` pace and moves the list in the same key press
  (`CentreFocus` and `stepHeld` made internal in MainScreen.kt and called from `ChannelListPage`). CH+/CH− paging and the
  look unchanged. Screen-only, not unit tested. Not seen on the TV: open the list while watching, press and hold Down.
- 16 Dec (90) — Clean-up asked by the owner, nothing the viewer sees changes: 37 texts no screen uses any more were
  removed with their translations in all languages (old Appearance colours, "BY ORIGIN", "NOW PLAYING FROM", "Paste"…),
  30 unused imports and the unused `FocusHues` list. Checked and kept on purpose: the 1 s stall check while a live channel
  plays, the 0.5 s clock of the film bar (only on screen), the update check every 6 h (only on screen), the wiggle while
  arranging Favourites (owner's choice).
- 16 Dec (89) — Owner: the side channel list goes back to how it was before 86 (no more changes to it); (88) reverted whole.
- 16 Dec (87) — Owner tried (86) on the TV and preferred the old list: reverted whole. Do not bring it back unasked (section 7).
- 15 Dec (85) — Owner cancelled (84), the ▸ on big countries opening All / News / Sports / Music / Movies / Family / Other:
  reverted whole (commit 10789d8 and its test). Do not bring it back unasked (see section 7).
- 15 Dec (83) — Owner, on 82: a second pale green row still showed holding an arrow (slow-motion frames: focus moves one
  frame, the list follows the next). Now a held arrow scrolls the list one row inside the key press that moves the focus
  (`stepHeld`, Live TV and Movies/Series lists), so the green row stays in the middle and no frame has it one row off;
  `CentreFocus` only corrects the rest. Single presses unchanged. Screen-only, not unit tested. Not seen on the TV: hold
  Down in Series › Arabic and in Live TV's list; if it still shows, the fallback is hiding the green while an arrow is held.
- 15 Dec (82) — Owner, on 81 (video, 699): holding an arrow in a category list, a second green row showed for a moment.
  Game mode did not change it, so not the TV. Read from his frames: the green row sat one row off ~1 frame in 5. Now a held
  arrow moves the list in the same frame as the focus (`CentreFocus` no longer waits a frame when it snaps), and rows do
  not grow (1.025 scale spring) while an arrow is held (`heldArrow`, back 250 ms after it rests). Screen-only, not unit
  tested. Not seen on the TV: hold Down in Live TV's list; if a double still shows, try Animator duration scale = Off.
- 15 Dec (81) — Owner's 4 videos: moving fast through the category lists (Live TV, Movies, Series) the rows jumped, the
  focus drifted off the middle and bounced. Cause read from the code: every key restarted a 180 ms centring animation.
  One rule now for all three (`ListPace`, tested in `ListPaceTest`): a single press glides 120 ms; a held arrow snaps
  (focus moves again within 150 ms) and steps at most once per 90 ms (Live TV was 125 ms; Movies/Series had no limit).
  Grids, tabs and the rest untouched. Not seen on the TV: try Series › Arabic with the Down key held.
- 15 Dec (80) — Owner's photos: opening Series (a playlist with no series) or Movies, the remote ended on "Add a playlist" /
  in the list without his going down. Cause read from the code: the page is drawn twice ("Loading…", then the lists or the
  empty page), the first tab row is dropped with the focus and the focus falls on the first thing it finds; the refocus
  after OK on a tab ran once. Now each new tab row puts the focus back on the open tab until Down is pressed on the tabs
  or 8 s have passed (`TabMove.refocus`, `TabStrip`). The first list entry stays chosen as before. Not seen on the TV.
- 15 Dec (79) — Owner: OK on a colour applied it at once. Now OK only picks it (the tile shows it, the ring moves) and the
  focus goes to a **Done** button under the colours; Done keeps it, Back puts the old one back. Passing over a colour still
  shows it on the tile; on Done the tile shows the picked one. Not seen on the TV.
- 15 Dec (78) — Owner, finishing 77: (1) **"Remove from history" is gone** from a channel's options (the list
  updates itself, the 20 latest only; `removeFromHistory` removed too), so the options are at most 7 rows and fit the
  panel. (2) **Tile colour is a page in the side panel** (`TileColourPage` in `FlipCard.kt`, pushed across like the
  options): the channel's name, Auto / Light / Dark, then the 8 gradients as small tiles; the channel's own tile beside
  the panel shows the one under the focus (`tilePreview` in `MainScreen`, `TileStyles.map`), OK keeps it and closes,
  Back puts the old colour back and returns to the options (20 s idle closes it, colour back). The "Gradient" cycling
  button and the black card are gone (`nextTileGradient` -> `tileGradient`, tested). (3) **No Tile colour over the video**
  (options card in the player): `CardOptions.tileColour` is true only in the panel (Live TV, Search); the card is 344 dp again.
  Not seen on the TV; the build is the compiler.
- 15 Dec (77) — Owner: a tile colour he can set per channel, because the automatic one is sometimes wrong. Channel options
  (long OK) have "Tile colour" under "Search logo": Auto (the old light/dark rule, untouched), Light, Dark, Gradient (each
  pick goes to the next of 8 ready gradients, `TileGradients` in `Palette.kt`, `nextTileGradient`, tested in
  `TileGradientTest`). Saved per channel key (`channel_tile_styles`, `setTileStyle`), read by `ChannelCard` through
  `TileStyles`. The options card is 390 dp tall (a row more). Not seen on the TV; the build is the compiler.
- 15 Dec (76) — Owner (measured on his prototype video vs TV photo): tab icons 18→15 dp and the glass panel's corner
  22→14 dp (`GlassPanel`), so icon size and corner roundness match the proposal's proportions. Tab squares unchanged. Not seen on the TV.
- 15 Dec (75) — Owner: tab focus and colours. The white focus square now slides from tab to tab with a light stretch
  (leading edge ahead; `TabStrip` in `MainScreen.kt`), and the open-tab colours are cool: Live TV green, Movies teal,
  Series blue, Search indigo, Settings grey (`TabColours`; Search is no longer orange). OK still stretches the tab as before.
  Not seen on the TV; the build is the compiler.
- 15 Dec (74) — Owner: the reminder card appeared silently and the channel then changed by itself after 10 s, so a look
  away missed it. It now plays one short two-note chime (his pick, 3 of 4 samples; `res/raw/reminder_chime.mp3`, 17 KB,
  `playReminderChime` in `MainScreen.kt`, media volume) as the card appears; same conditions as the card. Settings › TV
  guide has a "Reminder sound" row (ring = on, default on; `reminderSound` pref, `setReminderSound`). Not seen on the TV.
- 13 Dec (73) — Owner, tile without a logo (names `nameFace` does not handle): centred; the first word is small only
  when it is not Arabic (OSN) or is "قناة"; other Arabic names are whole and large. Two-word names are still as in (62);
  asked him whether they should become two large centred lines. Not seen on the TV.
- 12 Dec (72) — Owner: the progress line under the buttons started EPG-wide and grew as sound/subtitles appeared. Now
  it is always as wide as three buttons (186 dp) from the start; the buttons keep to the bar's edge above it. Not seen on the TV.
- 12 Dec (71) — Player bar, owner's photo: the programme's progress line moved from beside "what is on" to under the
  buttons, as wide as them edge to edge (only EPG: as wide as EPG; the owner did not answer that question). OK on the
  bar now lands on the button at the edge (EPG), not the first (CC). Not seen on the TV.
- 12 Dec (70) — Player: the guide, sound and subtitle menus open flush with the info bar's end (where EPG sits; its
  left end in Arabic) instead of centred on the button, same size; bar and menus 15% see-through (`BarGrey`, was 25%).
  A logo in the bar was drawn (several places) and dropped by the owner. Not seen on the TV.
- 12 Dec (69) — (1) Back from a channel near a long list's end, the grid opened past its last row and slid back
  (owner's video): `restoreStartIndex` caps the opening row at the last five rows (`RestoreStartTest`). (2) Player bar:
  EPG always last at the edge, sound then subtitles appear to its left as the stream reports them, so it never moves.
  Neither seen on the TV.
- 12 Dec (68) — Owner saw the grey info bar on the TV and liked it; then: no "More" button (options stay on a held OK),
  EPG first, then sound, then CC; the bar 5% shorter (`fillMaxWidth(.6175f)`); the pills' marks dimmed (.78); the
  progress line a little toward the buttons. A channel with no buttons leaves the right side empty: owner said it does
  not matter. Not seen on the TV.
- 12 Dec (67) — Live player info bar redesigned from pictures the owner chose (grey card): flat grey 25% see-through
  (`BarGrey`), 20 dp corners, thin rim lighter below; the number alone in green, a thin line, the name and what is on now
  (the group without a guide) with its progress line; no logo; on the right grey pills of one size (sound + language,
  CC + language, EPG) and "More" (•••, the channel's options, as a held OK) always last at the edge, alone when nothing
  else. Still ×0.9. The sound/subtitle/guide menus take the same grey card. Not seen on the TV.
- 12 Dec (66) — Owner chose to keep the live player's info bar as it is (several redesigns shown in pictures, all
  dropped: do not bring them back unasked), only: drawn 10% smaller (shrunk whole, `graphicsLayer` .9 from the bottom
  centre), and the side panel's glass (`PanelGlass` +10% opacity, `PanelShine`, `PanelEdge`). Not seen on the TV.
- 12 Dec (65) — Owner: the new backdrops were dark like the rest. Aurora and Facets removed; four lighter, coloured ones
  added from pictures he approved: Sky, Sunset, Mint, Lavender (12 in all). Not seen on the TV.
- 12 Dec (64) — Owner's five notes, none seen on the TV: (1) the live player's bar, on its small buttons or their menu,
  closes after 10 s without a key (`TrackIdleMillis`; was: until Back). (2) Settings › Playlist: Reset order in the middle
  under the four choices, smaller, fainter frame (`WhiteButton(quiet)`). (3) Rename channel: "Original name" button for a
  renamed channel. (4) Backgrounds: Aurora (teal/violet slanted bands on navy) and Facets (charcoal triangles), 10 in all.
  (5) Search with nothing typed: the latest 8 channels, 4 films, 4 series only. Player bar redesign: pictures sent
  (two rounds, one in the side panel's style), owner dropped it — do not bring back unasked.
- 12 Dec (63) — Owner: the green ring on every focused tile is gone (he did not like it); only the channel whose options
  are open (long OK) shows it while they are open, so he sees which channel they change (`OptionsMark` in `MainScreen.kt`).
  Not seen on the TV.
- 12 Dec (62) — Owner's six pictures: a tile without a logo writes some names anew (`nameFace` / `FaceLines` in
  `ChannelLogo.kt`, tested in `NameFaceTest`): two long English words, grey over white from the left ("Rashid" /
  "Almajed"); two words, Arabic or one under 4 letters, one line in the middle ("راشد الماجد", "Sky عربية", "BBC News");
  four Arabic pieces, two lines of two ("و" goes with the next word); English then an Arabic word, three centred lines,
  first grey ("BBC" / "News" / "عربية"). Every other name as before. Not seen on the TV.
- 12 Dec (61) — Owner approved the six fixes of the UI review (before/after pictures sent in chat, from the emulator):
  (1) the focused channel tile has a green ring (3 dp, focus green; none while arranging Favourites), and the
  under-grid tip starts 360 dp from the start side, clear of the panel; (2) Down from the Movies/Series tab goes to
  the open section (`TabDown`; it stayed on the tab); (3) on a title page the line over the similar posters says
  "Similar" until the remote is on a poster (it named the first poster); (4) the film player's bottom fade is taller and
  deeper; (5) Settings › Playlist: Edit is a small button inside the playlist row, and M3U/Xtream/File/Phone/Reload sit
  in one frame; (6) Search with nothing typed: an icon and "Start typing to search" in the middle; the field's
  placeholder is brighter while focused. Seen on the emulator after the build (see below), not yet on the TV.
- 12 Dec (60) — Owner: a general pass (bugs, smoothness, clean code). A big file import wrote the screen's state from a
  background thread and could drop a change made meanwhile (a favourite, a hidden channel): now `_state.update`. Removed
  dead code: `StackRow` (unused), a second "move" icon that never drew, two checks that were always true. Nothing changes
  on screen. PR #17 closed unmerged (owner). Merged branches could not be deleted from here (the proxy refuses); the owner
  deletes them on GitHub.
- 12 Dec (59) — Owner: a package puts one picture (Syria Plus) on twenty series channels. "Search logo" has a
  **Remove logo** button: this channel only or all channels with this picture (as picking a logo); the tile then shows
  the name; "Original logo" brings it back. Kept as `NoLogo` ("none") in the picked logos (tested in `PlayingLogoTest`).
  The search card is 640 dp wide (was 560) so four buttons fit. No automatic guess (real networks like ABC/FOX keep
  their one logo). The tile's text layout stays as it is (owner dropped that topic). Not seen on the TV.
- 12 Dec (58) — Owner's photos: (1) the HD/SD badge is always in the tile's first corner; a shared provider picture moves
  beside it. (2) By country, "Other" shows no count. (3) The side panel is 12 dp wider toward the screen's edge (all
  pages); its height and its side by the tiles are unchanged. Not seen on the TV.
- 12 Dec (57) — Owner: the player's channel list and info bar are **back as they were** before (56): notes (3) and (4)
  below are undone. Do not bring them back unasked.
- 12 Dec (56) — Owner's five notes, none seen on the TV yet: (1) By country, opening a region also chooses its first
  country (the tiles showed the old list). (2) Every country code has a region (`everyCountryHasARegion`); Western Sahara
  is under Arab countries. (3) The player's channel list has the side panel's size and place (305 × 472 dp). (4) The
  player's info bar: 70% opaque (was 90%), corners 14 dp (was 28). (5) A playlist added by address or Xtream is saved only
  once it loads (`addPlaylist`); phone takes only .m3u/.m3u8 playlists, answers only its own network, and its page pings
  the TV and says when it is disconnected; the TV's file picker no longer offers every file.
- 11 Dec — PRs #18–#20 (not by this session, merged before (51)): "Enhanced" grouping **removed**; "Group channels by"
  has four choices. This replaces (50). PR #17 is still open.
- 12 Dec (55) — Owner's photo: the Live TV grid's last row was cut at its foot. His own commits of 12 Dec (outside this
  conversation: `b63a844` one 4 dp shadow for every tile, `40c4621` `GridClip`) cut the grid 12 dp short of its block
  (432 of 444 dp) while the last row ends at 436. `GridClip` now cuts at the block's own edge: twenty whole tiles, rows
  still slide across it, the next row (starting at 452 dp) stays hidden at rest. Not seen on the TV: with the focused last
  row (×1.17) check that nothing is cut at the bottom, and that no sixth row shows at rest.
- 11 Dec (54) — Owner's four: (1) the list's order heading is small (`ListHeading`, 9 sp), Live TV, Movies, Series. (2) The
  channel grid reaches past the screen's bottom (56 dp) as 24 dp still cut the shadow. (3) Names under posters centred
  (replaces 9 Dec's start side). (4) A third row of posters is not drawn (fades in when brought up). Not seen on the TV.
- 11 Dec (53) — Owner's four: (1) Live TV grid reaches 24 dp under the block so the last row's shadow fades (rows under it
  are not drawn). (2) Side panel 5% larger (×0.924), grown outward, tiles' side edge unmoved. (3) Backgrounds change on OK
  only, no preview. (4) Every compact side-list row is 36 dp, as Favorites. Not seen on the TV.
- 11 Dec (52) — Owner: the way out of arranging Favourites was not found. While arranging, the tab squares take no focus
  (they caught the arrow from the top row and stopped it, read from the code), so it reaches **Done**; "Or press Back"
  written under Done. Not seen on the TV.
- 11 Dec (51) — Owner: carrying a favourite is a **queue** again, not a swap (replaces 8 Dec (4)): it goes in at the new
  place and the ones between step one place, keeping their order (`withMoved`, tested). Do not bring the swap back.
- 11 Dec (50) — Owner: keep "Enhanced" after all. It is back exactly as in (47)/(48); "Provider" and "Country" stay as
  before PR #16. Not seen on the TV.
- 11 Dec (49) — Owner: cancel "Enhanced" (removed).
- 11 Dec (48) — Owner: "put everything back as it was, keep your update". The wiring of PR #16 into "Provider" and
  "Country" is reverted (provider order again, countries as before); the classifier only serves "Enhanced". Open PR #17
  builds on the reverted wiring: do not merge it.
- 11 Dec (47) — Owner: a fifth "Group channels by" choice, "Enhanced" (محسّن): as "Country", but a package that names no
  country (beIN, OSN) stays whole at the top in the provider's order, folded under its name; a country's packages are
  listed under it (indented, still counted in the country); other categories of no country are under "Other". No moving
  in this mode, only hiding. `byPackage`, tested. Not seen on the TV.
- 10 Dec (not by this session) — PRs #15/#16 merged: a shipped classifier (`data/PlaylistClassification*.kt`,
  `DefaultClassificationRegistry.kt`) now feeds "Provider" (packages ranked first) and "Country". PR #17 is open.
- 10 Dec (46) — Owner's four: (1) the playlist's Rename / Edit link / Remove have room inside their frame
  (`animateContentSize` clipped the focused one). (2) "Group channels by" is two to a row ("Language" was cut).
  (3) Locked tiles use the Parental control section's icon (24 dp); `LockGlyph` removed. (4) The open Edit closes when
  another Settings section is shown, and on OK on the same Edit (rows keyed, so it keeps the focus). Not seen on the TV.
- 10 Dec (45) — Owner: options at the bottom of Settings pages were out of view. Language and Backgrounds are two to a
  row; Parental control: "Change PIN" at the end of the "Locked" row, all shelf tiles 96×60, tighter gaps (about 362 dp
  of a ~365 dp page). Not seen on the TV.
- 10 Dec (44) — Owner's four: (1) the Settings card is scaled to 90% from its middle (`SettingsCard`). (2) The lock on
  locked tiles is half size (15×21 dp); he meant to attach a lock picture for its shape, which did not arrive. (3)
  Favourites in Live TV run left to right in Arabic too (`ChannelGrid(leftToRight)`), so an arranged order does not
  mirror with the language. (4) Search in Arabic: coming in from the keyboard lands beside it, not at the far end.
  Not seen on the TV.
- 10 Dec (43) — Parental control › Locked: the alpha .45 logo dimming is gone; instead a black veil (50%) covers the whole locked tile (logo faint through it) with a white padlock drawn in code on its right side; the name under the tile stays clear. Tile still 96×60 dp. Not seen on the TV.
- 10 Dec (42) — Parental control › Locked: the locked channel's tile is smaller (96×60 dp, was 112×72) with room around it in its row, so its 1.17 focus growth no longer clips at the card's edge; its logo is dimmed (alpha .45 — a real blur needs API 31+, minSdk is 23, and there is no blur dependency), the name under the tile stays. Hidden shelf unchanged. Not seen on the TV.
- 10 Dec (41) — Owner's notes («بلش»): (1) Search's tab colour is his swatch `#FC5506` (was `#F28C28`; `TabColours`).
  (2) **Search results no longer slide up** when the focus comes in from the keyboard: `SearchResults` grid is a focus group
  whose `enter` lands on the row the glide keeps (first row of results, the second once scrolled; panel's side, the
  last of the row in Arabic) — the same idea as `topRowInView` on Movies; tiles and posters carry a requester
  (`requesters`, `tracked`), headings none. (3) **Not changed, not understood:** Arabic Movies/Series, from the side list
  the focus goes to the top-left poster instead of the top-right one. `PosterGrid.topRowInView` already picks the
  last of the top row when `panelOnRight`, so the cause is not found by reading; needs his exact steps (which key,
  first list or inside a language folder). Not seen on the TV.
- 9 Dec (40) — Settings inside the card in Gemini's spirit (owner: "the glass alone is not it; redo the inside"): one soft
  rounded row everywhere (14 dp, light fill, no frames, no capsules): `CardRow` (name, value at the end, ring for the chosen
  one) for **Language** (a list of the ten languages; the wheel and `LanguageWheel` are gone) and **About**
  (`AppUpdate.kt`: version row, available-version row, the check/install row); `FocusPill`, `ChoiceBox`, `CountTab`,
  `PlaylistRow`, `BackdropRow`, `SettingItem` take the same shape and fill; the frames around the M3U/Xtream/File row,
  the playlists, the group-by choices and the TV-guide buttons are gone (8 dp between them instead). Sleep timer's
  timeline and Parental's logo shelves keep their drawing. The Language page opens on its first row, not the chosen
  one (the wheel did). Not seen on the TV.
- 9 Dec (39) — Settings in Gemini's look (owner said "طبق هيك لنشوف"): every Settings page is one glass card
  (`SettingsCard`: the panel's glass, 2 dp from the panel, the same top and bottom as its glass, the section's icon and name
  on top, a faint line, then the page unchanged inside; icons added to `tabIcon`, Language draws the `Globe`). The old
  "page starts level with the first section row" is replaced by the card. Not changed yet: Language is still the wheel,
  Sleep timer the timeline, pages' inner rows as before; no subtitle, no "Press OK" footer. The card's height is
  computed from the panel's drawing (1.056 × page − 21 dp, +1 dp down): if it is not level on the TV, adjust there. Not seen on the TV.
- 9 Dec (38) — Film page: other parts first, oldest first: same saga as before, or in the same provider list the same
  first two words without a leading "The" (owner's photo: Goblet of Fire showed Avengers/Chucky, not Harry Potter;
  `MovieGenres.parts`, tested in `FilmPartsTest`). The rest of the list after them, unchanged. Not seen on the TV.
- 9 Dec (37) — Search, owner's four: (1) by **name only** (not category or country), closest first: same name, starts
  with, a word starts with, inside; then the shorter (`searchRank`/`searchOrder` in `ProviderNames.kt`, tested in
  `SearchRankTest`). (2) Symbols ignored ("go" finds "Go!"; the keys have none), Arabic marks too. (3) The part (Live
  TV / Movies / Series) holding the closest title comes first (`SearchFound.order`). (4) Left on the results' last row
  no longer jumps: `GlideToFocus(lastRowAtBottom = false)` for the mixed grid. Not seen on the TV.
- 9 Dec (36) — Movies/Series in Arabic: the posters' scroll bar goes with ▲ CH ▼ to the screen's side (35 left it by
  the panel); the wider side room follows it.
- 9 Dec (35) — Movies/Series in Arabic: ▲ CH ▼ sat on the panel (the posters' grid is left to right, the panel past
  its bar); now on the screen's side of the grid (`PosterGrid`). English unchanged. Seen: S2026-style year marks under
  posters ("الدحيح S2026") offered to the owner, not asked for yet.
- 9 Dec (34) — Owner's four: (1) Movies/Series "Loading…" sits in the middle of the posters' room with a thin mint line
  filling under it (as the opening, to 90% over 12 s). (2) Live TV: no "All channels" in any list order (country,
  language, genre too; `noAll = true`). (3) Movies/Series side list: focus on the first row (an open language's row,
  Top rated…) scrolls the list to its top; it stayed a little scrolled and the top fade covered that row (photo: half
  faded teal). (4) Lists named in two languages with nothing between ("Lebanese لبنان") show the app's half
  (`sectionHalves`, tested in `SectionHalvesTest`; numbers at the ends stay, clashing halves stay whole); Movies/Series
  only, tiles and Live TV untouched. Not seen on the TV.
- 9 Dec (33) — Posters: a later part is its number ("أشغال شقة 2", "Dark 3"; "الجزء الثاني/3" in the name too;
  `posterTitle`, tested); the name under a poster starts on its language's side, a second line under the first word
  (fillMaxWidth + Start + TextDirection.Content). Not seen on the TV.
- 8 Dec (34) — Owner's four (629+): (1) playlist episodes written "9-1-1 S02 <episode name>" (no number) go under one
  poster per season, numbered in the provider's order (`listed` in `Series.kt`). (2) Title page's posters: two whole
  rows, no third peeking. (3) Side lists' ▸ larger (22 sp). (4) Two names ("Teşkilat - المنظمة الجزء الثالث") under a
  poster: Latin line, Arabic line, the part as a number (`twoNames`); other titles keep "الجزء الثاني" (asked whether
  the number should be everywhere; not answered). Not seen on the TV.
- 8 Dec (33) — Batch of five (owner said «بلش»): (1) coming from the panel into the posters the focus lands on the top
  row in view (`topRowInView`), so the rows no longer slide up. (2) **One poster per season** for episodes listed one
  by one (`Shows.showTitle`, "Dark S02"), also "S01 الحلقة 4"; a series the provider lists once with all its seasons
  stays one poster (its seasons are only known when opened). (3) No picture: `PosterFace`, a colour per title
  (`StvPalette.posters`), the name in the middle over several lines, a small line under it (his pick, from a provider's
  own pictures). (4) **Under posters** the clean name (`posterTitle`, tested in `PosterTitleTest`): no code, [tags], year,
  season mark or what repeats after it; later seasons "الجزء الثاني" / "Part 2"; the title's page keeps the provider's
  name. (5) Episodes: three whole rows, scroll bar, ▲ CH ▼, CH turns a page (`EpisodeGrid`). Not seen on the TV.
- 8 Dec (32) — Batch of seven (owner): (1–3) **Search** works off the screen's thread, 300 ms after typing pauses, a new
  letter cancelling the last search (keys stuck); results in one grid of 20 parts (`SearchResults`): "Live TV" tiles
  (span 5), "Movies" and "Series" posters of a middle size (span 4, five a row); series as one title each
  (`Shows.of`), each capped at a few hundred; a film opens its page under Movies, a series its page under Series
  (never plays at once). (4) Movies/Series: no search box, no "All movies/series"; the first list shows until one is
  chosen (the language folder does not open by itself). (5) Their list heading is "BY PROVIDER" (new string, 9
  languages) above the languages. (6) Live TV in the provider's order: no "All channels"; Favourites, "BY PROVIDER",
  his lists (`GroupMode.Provider.heading`); with no favourites it opens on his first list. (7) `sectionCase`: names
  in capitals get only their first letter large ("Bein Sports HD"), quality marks and capital words of 3 letters or
  fewer stay (MBC); tested. Not seen on the TV.
- 8 Dec (31) — Batch (owner said «اعمل هدول»): (1) **Series grouping:** episode markers read "S08E02", "S08 Episode 2",
  "S02 Ep 5", "Season 3 Episode 12", "الموسم 4 الحلقة 7", "الحلقة 9" (`Shows.episodeOf`); Xtream providers that list each
  episode as its own series ("توب شيف S08 Episode 2" in "Shows Now") become one title "stv-show:group:<name>", whose
  page loads its members 4 at a time (`Shows.members`, `seasons()` in the view model), tested in `ShowsTest`.
  (2) **Side lists:** the focused row's too-long name runs (`basicMarquee`, 1 s wait, slow, loops); others keep "…".
  (3) **Film page:** never shows the film itself (same key or same name), parts then "more" as one list in `PosterGrid`
  (whole rows, scroll bar, ▲ CH ▼; the "Other parts"/"More in" headings are gone, the line above names the focused
  title). Not seen on the TV. 8 Dec (30) needed a build fix (Character.UnicodeScript is API 24; min is 23).
- 8 Dec (30) — **Movies and Series by language** (owner: the provider makes lists for his audience, e.g. "Adel Imam
  films"; our fixed genres mixed Arabic and foreign titles). Side list: All / Top rated / history / favourites, then
  "BY LANGUAGE": the 10 languages with most titles (most first) + "Other"; OK on one opens it at the list's top with
  the provider's own lists in that language, in his order; Back (or OK on it) returns to the languages. A list's
  language: `categoryLanguage` in `ChannelGrouping.kt` (words in its name, "AR |"-style codes, a country, else the
  titles' letters; Latin letters count as English; "مدبلج" = Arabic), tested in `CategoryLanguageTest`. A provider in
  one language shows his plain lists ("BY CATEGORY"). Replaces the fixed 10 genres (Movies) and the origin/genre
  folders (Series; the "Shows" folder of 27 goes with them: programmes are under their provider list). `MovieGenres.group`
  and `TitleOrigins` are no longer used by the pages. Not seen on the TV.
- 8 Dec (29) — Second batch of five (evening): (1) side list rows under BY CATEGORY line up with "All channels" (no
  unseen ▸ kept in front; only region rows have one). (2–3) **Shared provider picture** (OSN on every OSN tile): when
  the label would not fit on one line, the picture goes small top-start and the label is written large and whole
  (`FittedName(whole = true)`); own logos and short labels (Alwan "1", "F1") unchanged; HD/4K badge moves beside the
  small picture. (4) **Opening:** always its own darker grey (`Backdrops.drawOpening`, not the chosen backdrop), a thin
  mint line under the wordmark fills while loading (fast, then slower to 90%, full when ready) instead of the dots
  (the owner had turned a filling line down on 5 Dec; he asked for it now). (5) **Responsiveness:** a section's tile
  names work waits 200 ms (passed-through sections start nothing) and stops at the next group once the section is left
  (`tileNames(checkpoint)`, tested); label/badge regexes made once. Owner's question: the big test file is slow because
  of its size (~300k entries), not because its links are dead. Not seen on the TV.
- 8 Dec (28) — Batch of five (owner's TV notes, evening): (1) CH turns a whole page of 20 (5 rows; was 4 rows), tip
  says 20. (2–3) Settings › Playlist › Phone: the phone's page offers **File / M3U link / Xtream** (fields + Send; a
  link or login is added and loaded like one typed on the TV, `POST /link`, `PhoneSent`), in the **phone's language**
  (Accept-Language, else English); the TV line under the QR says so. (4–5) **Tiles without a logo:** no inner face
  (the name is written on the tile nearly edge to edge) and the name is never cut: one word in the middle; more words
  = the first small and grey, the rest large at the bottom-start (`nameParts`, tested in `NamePartsTest`; owner's pick
  "option 2" from pictures, "Globo" over "NSC Criciuma"); a drawn line that still overflows steps its size down.
  Not seen on the TV. Watch: a quality badge (top-start) may touch the small first word.
- 8 Dec (27) — The temporary Channel names Tidy / As sent switch (25) removed, the owner having compared ("our app keeps
  its quality, it does not bend to the providers' mess"). TitleOrigins: podcasts go to the Series "Shows" folder.
  Checked on his test file: recorded programmes (برامج، مسابقات، Shows) are `/series/` entries, so they are in Series
  under "Shows"; "Watch program" 24/7 streams stay in Live TV.
- 8 Dec (26) — Owner: with the big list, Settings and Back stopped answering after the fast start. `Channel.kind()` is now
  worked out once per channel (`kindCache`, carried over by the logo/name copies; `Channel` marked `@Immutable` so
  Compose still skips) and warmed up off the screen's thread where lists are read (start, file import, local file):
  300 000 `kind()` calls on the screen's thread (Live list, Settings counts) froze it when the full list arrived.
- 8 Dec (25) — (removed in 27) TEMPORARY **Settings › Playlist › Channel names: Tidy / As sent** (`RawNames` in `ProviderNames.kt`,
  SharedPreferences "raw_names"): "As sent" shows tiles with the provider's own names (no tidying, labels or quality
  badges) and, grouped by provider, its categories under their own names, unfolded; order unchanged. The player's bar
  still tidies. For the owner to compare; remove (or keep) when he decides.
- 8 Dec (24) — **Fast start** (owner: "necessary"): the cached playlist's live channels are read first (`ChannelDao.getLive`,
  the `kind` tests in SQL) and shown; the whole list is read after in the background and replaces it if nothing else did
  (`restLoading` in `TvState`; Movies/Series show "Loading…" meanwhile instead of "nothing here"). A playlist with no live
  channels reads the whole list at once, as before. Not yet seen on the TV.
- 8 Dec (23) — Batch of five from the big-data test (`stv-big-test.m3u`, ~300k entries, loaded fine via Phone in ~3 min):
  (1) Movies/Series titles, genres, folders and top rated are worked out on `Dispatchers.Default` (`libraryOf`,
  `Library`, kept per page in `Memo` "library:<kind>"); the page shows the panel and "Loading…" meanwhile — the Series
  tab (267k episodes) froze the TV until Android closed the app. (2) Poster grid: exactly two whole rows in view, names
  included (poster width from the room's height, 16 dp above and below for the focus growth, column gaps take the
  rest); CH turns those two rows; ▲ CH ▼ beside the bar when there is more than one page. (3) A file being imported shows
  as "name · Loading…" above the playlists (`TvState.importing`), not "Loading…" on the playing one.
- 8 Dec (22) — **Settings › Playlist › Phone** (owner's pick B; QR his idea): `PhoneSendScreen` in `InputScreen.kt` listens
  on the home network (port 8080, else any) only while open, shows a QR code (zxing core 3.5.3) and the address; the
  phone's browser gets a one-button page, uploads the file raw (`POST /upload?name=`), the TV saves it to
  cacheDir/phone-upload.m3u and imports it (`importPlaylist(uri, name)`). Strings in 9 languages. "Open with" (20–21)
  did not show STV in BrowseHere's list on his TV. Not yet seen on the TV.
- 8 Dec (21) — "Open with": BrowseHere still did not offer STV on 611. Wider filters: more mpegurl spellings,
  `application/octet-stream` and `text/plain` (download apps' types for an untyped file), and `.m3u` path patterns for
  paths with dots in folder names (Android's pattern stops at the first dot). Not yet confirmed on the TV.
- 8 Dec (20) — **"Open with" STV** for M3U files (owner's TV has no file picker: Settings › File gives the system's "no app
  can do this"): VIEW intent filters (mpegurl types, and `.m3u`/`.m3u8` paths), `launchMode="singleTask"` so the running
  app takes it (`onNewIntent`), `importOpened` names the playlist after the file. For his big-data test file
  `stv-big-test.m3u` (~300k entries, 95 MB, stream addresses blanked to test.invalid; sent in chat, downloaded on the TV
  with BrowseHere). Expect memory trouble on the TV with it (~300 MB of strings); the result is the test.
- 8 Dec (19) — Search: each new search starts its grid at the first row (`key(q)` around its `ChannelGrid`; the lazy
  grid kept its place by the first tile in view, which in the new results sat lower). Owner's video.
- 8 Dec (18) — Owner's batch of three: (1) after a channel's options close (Back, idle, or an option such as favourite,
  lock, rename) the focus is back on that tile, and on the next tile after Hide: `RestoreFocus` retries until the tile
  really has the focus (the panel options' `exit = Cancel` turned the first request down, so it ended on the tabs);
  `backTo`/`hideNext` in `MainScreen`. (2) Parental › Hidden shows nothing of the channels before the PIN (count and a
  "Show list" pill only; the default PIN 0000 stays, owner's choice). (3) Every Settings page starts at one place
  (owner's pick A of 2 pictures): beside the panel, its top level with the "Playlist" row (65 dp), no centring.
- 8 Dec (17) — Backgrounds settled (owner): photos and the red removed (photos "do not suit the app"; the .webp files are
  gone), navy and coffee **waves** added (`waves` in `Backdrops`, drawn); 8 backdrops with names (Grey, Amber, Waves,
  Spotlight, Coffee, Dusk, Clouds, Steel; 9 languages). The section stays and is **live** (owner's pick 4 of 4): a list
  of names with a small swatch; moving over one puts it behind the whole screen, OK keeps it (ring), leaving without OK
  brings back the kept one. A saved number past the list falls back to Grey. Owner turned down: calm plain colours,
  blurs, dots/lines/rays, mountains/hills/dunes layers.
- 8 Dec (16) — Settings › Parental control as shelves (owner's pick 2 of 4 pictures): Change PIN on top, then a row of
  logo tiles for Locked (OK unlocks, asks the PIN), Hidden (dim with a padlock and no names until the PIN; then OK shows
  one again, Restore all beside the heading) and Sections (pills, OK shows again). Replaces the four tabs. Not seen on the TV.
- 8 Dec (14) — Panel as tall as the tiles (owner's photo): the glass runs from the first row's top to the last row's
  bottom, same width (`GlassPanel` lays out 20% taller, still ×0.88); the extra height shows about one more list row.
  Note 1 of the new batch of five.
- 8 Dec (15) — Backgrounds 2, 4, 6, 7 replaced (owner: a strong colour and night photos, my pick): 2 red into black,
  4 snowy mountain under stars, 6 city lights, 7 moonlit sea (Unsplash photos, `drawable-nodpi/backdrop_*.webp`,
  1280×720, drawn cut to fit and darkened 45%; read once from `Backdrops.resources`). Still the temporary section.
- 8 Dec (13) — Depth replaced (owner: the growing and shrinking distracted): every `GlassPanel` is always at the smaller
  size he liked (×0.88, inside its layout) and fades by itself — clear while the focus is in it, 65% while it is beside
  (`focusedIn`, 240 ms) — on all pages (Live, Movies, Series, Search, Settings). Tiles, posters and search results are
  always ×1.06 from the screen's edge toward the panel. The `depth` states are gone.
- 8 Dec (12) — Batch of five (Movies/Series): Down from the tabs skips the search box onto the first section (its
  `canFocus` only while the list has the focus); toward the panel from the posters' edge column goes back to the chosen
  section (`PosterGrid`); posters get the tiles' light shadow (4 dp, 24 focused); a film's similar titles 5 a row so two
  rows with names fit; depth on posters grows from the screen's edge (it grew onto the left edge in Arabic).
- 8 Dec (11) — Batch of five: the tab row (`TabStrip`) takes the focus on the open tab from anywhere (`enter`), Left/Right
  stop at its ends (`exit`), and it cannot be entered while arranging (`Tabs.locked`); the panel-only Up rule of (9) was
  removed. Backgrounds 2–8 and 10 redone, each different (navy night, charcoal+amber, steel→sea green, spotlight,
  emerald, plum, dusk, steel blue); 1 and 9 kept.
- 8 Dec (10) — Batch of five (owner's new rule: apply every five notes): side list opening a region focuses its first
  country (retried a few frames) and closing one (Back or OK on its heading) focuses that heading, brought into view
  (`closeRegion`); Search's tiles start at the top like Live TV's (the line above shows only with no results) and the
  typed words come back after playing a result (`typedSearch` in `MainScreen`; the cause of their loss was not found);
  backgrounds: 1 and 9 kept, 2–8 and 10 new greys/blues (all dark: swatch ink white).
- 8 Dec (9) — Owner's TV notes: (1) back from the side list into a scrolled grid the focus lands on the row the glide
  keeps (second), so the grid no longer slides a row each time (`firstInView`); (2) Reset order takes the focus only by
  Down from "Group channels by" (`canFocus`); (3) Sleep timer at Now: toward the list leaves the line; (4) Up out of any
  panel lands on the open tab (`GlassPanel` exit), Settings' tab colour darker (#5E5E64: it read as a second focus);
  (5) depth: tiles/posters grow ×1.06 from the screen's edge toward the panel, so the scroll bar and ▲ CH ▼ stay put.
- 8 Dec (8) — Owner's notes + cleanup, four commits: (1) the panel's ring is a generic remote (arrows + **OK** in the
  middle, `RemoteRing` in `FlipCard.kt`), also beside the empty Favourites text with a green arc = hold; Settings ›
  Playlist: Left/Right past the "Group channels by" row stay in it, and **Reset order** needs a second OK. (2) Dead code
  removed: Search's `scope` and its poster grid, `TileLabel`, `playlistLabel`, `saveFocusColour`, `PlayerAccent`,
  `backdropBrush`. (3) Release `isShrinkResources`; `tv-material` and `ui-tooling-preview` dropped (unused); the
  launcher activity also has `LAUNCHER`, so boxes without the Android TV home show the icon.
  The branch `fix/player-bar-and-appearance-20261204` is stale (its two changes are already on `main`); the owner may delete it.
- 8 Dec (7) — Arranging: swapping the carried channel with the first tile in view made the grid jump a row (a lazy grid
  keeps its first item by key) and the carried channel vanished. The grid now keeps its place on every step.
- 8 Dec (6) — Depth fixed and extended (owner's video: the panel looked cut): it was scaled outside `GlassPanel`'s own
  layout, so its 5% above and below the tiles was clipped. Now `GlassPanel(depth)` scales the whole panel from its middle
  (same shape, like a zoom) and the tiles grow from their middle. Also on **Movies and Series** (posters).
- 8 Dec (5) — **Depth (trial, owner's pick 3 of 4 ideas):** on Live TV, when the focus goes into the tiles the panel
  steps back (×0.88, dimmer) and the tiles come forward (×1.07); back to the panel, the other way (240 ms, `depth` in
  `LiveContent`). Only Live TV for now. **Favourites always listed**, even empty; an empty Favourites shows the
  typographic empty page explaining the held OK ("Hold OK on any channel…"), button All channels, Back to the list.
- 8 Dec (4) — Owner's video: a channel just put down slid away when the next was brought beside it (each step was an
  insert, a whole row slid; the "make room" slide also looked messy). Carrying is now a **swap** from the order before the
  lift (`withSwapped`, tested in `FavoriteOrderTest`): only the carried tile and the one under it change; no slide.
- 8 Dec (3) — Owner's notes (photos, iPhone video, remote photo): **Move** in Favourites is now an arranging mode like a
  phone's home screen: it stays on; the focused tile wiggles (no green frame); OK lifts it (bigger, on a shadow), arrows
  carry it (since 8 Dec (4) by swapping, see above), OK puts it down, Back cancels that move; Back or
  **Done** in the panel ends it (`ArrangeHelp` in `FlipCard.kt`: a drawing of his remote's ring, lit where to press,
  formal Arabic). The panel's content now **pushes across** sideways instead of fading (`PanelSwap`), and the **PIN**
  asked from the options (lock, hide) is typed **inside the panel** (`PanelPin`), Live TV and Search. Not seen on the TV.
- 8 Dec (2) — Owner's video: the turning card looked different, grew and was not smooth. Now a channel's options are
  drawn **inside** the side panel (`PanelOptions` in `FlipCard.kt`), in the same glass, the content fading over (no turn,
  no card); on Live TV and on Search. PIN and questions still use the card. Search's tab colour is orange (its white was
  the same as a tab in focus).
- 8 Dec — Tabs: the one in focus turns white with a dark icon and lifts on a shadow (owner's pick 4 of 4; the light
  focus was missed). Live TV: a long OK on a tile shows the channel's options in the side panel (first tried as a turning card, see 8 Dec (2)). New
  option **Move**, in Favourites only: the tile lifts (green frame), the arrows carry it, OK places it, Back cancels; the
  panel's other face says so (`MoveHelp`). The order is kept per channel key (`favorite_order`, `inFavoriteOrder`,
  tested); a favourite added later goes last.
- 8 Dec morning — Live TV grid focus (owner's video and photos): Back from the player lands again on the channel
  watched (the `enter` rule sent it to the first tile); toward the side list from the first column (Left, Right in
  Arabic) goes to the chosen entry like Back, not to the row level with the tile or to the tabs.
- 7 Dec night — many TV notes in one night: see section 5c.
- 7 Dec — TV notes on the redesign: every page is one block as tall as 5 rows of tiles (20 tiles, none cut), centred;
  the panel is exactly that tall. Open region heading fixed at the list's top. Open tab in focus grows on a shadow
  (no white frame). Language wheel centred, narrower. Parental: counts always shown, "PIN" short, "Nothing here yet"
  when a tab is empty. Short Settings pages (all but Parental) now sit in the middle of the page (owner picked it). Open: Series tab reported to
  stall, Back not reaching the list and the panel vanishing (not reproduced yet).
- 7 Dec — **Redesign (owner's mockups):** top tab bar removed; every page has a black glass side panel
  (300 dp, right in Arabic) with the five tabs as soft squares at its top (open one stretched in its colour:
  Live green, Movies blue, Series pink, Search white, Settings grey; OK changes page). Grey backdrop lit
  from the middle. Live: an open region takes the list's top (‹ name + count); tiles get a light shadow, 20 in view.
  Movies/Series: focused title's details at the panel's bottom. Search: quiet letters, white focused key.
  Settings: sections in the panel, the page beside them. Clock and STV wordmark gone. Not yet seen on the TV.
- next — Tile live preview dropped (owner, 6 Dec, "all that preview for a small screen"): b0be886, d33662e and 5c4bc83 reverted; tiles are as before. Do not bring it back unasked.
- next — Add M3U / Xtream (and the TV-guide address, same screen) redesigned (owner, 6 Dec): no card, quiet title (17 sp, soft white, "M3U"/"Xtream" bold), link first, fields 44 dp with 12 dp corners and a mint ring on focus, one row Save & load (wide, green) · Clear · Cancel. Paste removed (on a TV the link comes from the phone's keyboard). A phone's ✓ (Google TV app) now moves on to the next field (`onAnyAction`: it sent Done where the field waited for Next). Xtream: server; username | password; name; buttons. `soft = true` on `EntryField`/`EntryButton`; PIN, rename and logo search keep the old look.
- next — Tile names cache: the app version is part of a list's fingerprint, so an update works names, labels and badges out again (the "576p" fix did not show: the TV read the labels the old version had kept on disk). Rule: any change to tile naming reaches the TV only through this.
- next — Tiles: a picture size is never the label under a shared logo ("HBO 576p" showed "576p" beside its SD tag; 576p and 240p were missing from the list): `distinguishingLabels` drops 240…2160 with or without "p". Test in `ProviderNamesTest`.
- next — Settings › Language: back to the wheel (owner, 6 Dec, after trying the list "LD"); undoes cfa265f. Keep the wheel.
- next — Live TV side list: opening a region puts its heading at the top with the first country under it (Africa used to open with Nigeria at the very top, heading gone); going down, the list no longer slides back down to centre a row still above the middle ("All channels" / "By country" came back into view): the focus walks down to the middle, then the list moves (`CentreFocus` knows the direction from the row focused before). Owner to check: Oceania and Africa, OK, then Down several times.
- next — Settings › Parental control redesigned (owner's pick "logos", 6 Dec): one frame of 4 equal tabs like the top bar (Locked n · Hidden n · Sections n in mint · PIN · Set); the focused tab's channels show under it as logo tiles (`ChannelCard`, 5 per row, name under each), OK unlocks (PIN) / shows again; sections stay rows; Back returns to the tab. `CountTab` in `MainScreen.kt`; page 680 dp. Replaces list + details. Owner to check on the TV, also in Arabic.
- next — Live TV: Back from the tiles with the chosen entry in a closed region now opens it and lands on the entry, also for the region's first entry (a closed region lists it only as the heading, so Back did nothing) and in every list order (country regions, "More languages", a provider's country folds). `regionToReveal` in `ChannelGrouping.kt`, tested in `RegionTest`; focus retried a few frames. Owner to check: Americas › USA (first country) and a later one, close the region, tiles, Back.
- next — Settings › Parental control larger and centred (owner): rows 52 dp with 17sp text (`StackRow` text grows when taller than 32 dp), side 300 dp + list 400 dp as one block in the middle of a 760 dp page; the list's room is kept even when empty, so the block does not shift.
- next — Settings › Language: the dark square over the wheel is gone (the system's focus box of `clickable`; now `indication = null`, the middle pill shows the focus).
- next — Top bar back to how it was before the ring (owner, 6 Dec): green focus pill, the open tab a faint flat fill (white .08); no ring, no shrinking pill, no line or glass. `FocusPill`/`TopNavigation` restored from before `71e473e`.
- next — Settings › Parental control is list + details (owner's pick 2, 6 Dec; page 660 dp): four rows in a frame (PIN, Locked, Hidden channels, Hidden sections); the focused row's list shows beside it at once (no "Show list"); OK or Right enters it, Left/Back returns to its own row (`focusProperties.start`); hidden channels need the PIN once per visit ("Show list · PIN"); after Unlock/Show again the focus stays in the list, or goes to its row when empty. `StackRow` got `height` and `onFocus`, sub rows no longer indented. Owner to check on the TV, also in Arabic.
- next — Settings › Language is a wheel (owner's pick 2, 6 Dec; `LanguageWheel`): the focused language stays in a fixed middle pill, neighbours smaller and fainter (5 shown), Up/Down turn it round with wrap-around (160 ms), only OK changes the language; the chosen one carries `RadioMark`. Owner to check on the TV.
- next — Top bar, owner's pick "Underline + glass" (6 Dec): the open tab has a green line under its word (on a new tab its front runs ahead, its end follows, ~240 ms); the focus is a light glass pill gliding between tabs (220 ms, thinner mid-way), drawn once by `TopNavigation` (`TopTab` reports where tabs and words sit). Ring and green pill gone from the bar; `FocusPill` lost its `selected` path. Owner to check on the TV, also in Arabic.
- next — Batch of 6 Dec night (owner's notes): frames no longer clip a focused/pressed pill; Settings' scroll bar only when >48 dp is hidden; changing tabs closes Settings' page and Edit; Settings starts 40 dp under the tabs; **Sleep timer** is a timeline (`SleepTimeline`: now → 180 min, Left/Right ±15 min, "Stops at HH:MM" above, Off below); **Language** and **Parental control** are narrow stacked rows (`StackRow`, 32 dp, page 360 dp wide; lists open under their row, indented).
- next — Top bar: no white ring inside the green pill on the open tab (owner: the pill already says it); the green ring fades in as the pill shrinks into it.
- next — Top bar: the open tab shows the chosen ring (`RadioMark`) beside its word instead of a faint fill; when the focus leaves the open tab, the green pill shrinks into that ring (280 ms, drawn in `FocusPill`'s drawBehind; other tabs lose the pill at once). Behaviour unchanged (OK still keeps the focus on the tab). Settings › Playlist: Edit grows the playlist's own frame (address and Rename / Edit link / Remove inside it, `animateContentSize` 220 ms). Owner to check both on the TV.
- next — Settings, one design language (owner, 6 Dec: "too many separate boxes", "reduce entropy"): a small breadcrumb line above each page, "‹ Settings | Playlist" (replaces the name beside the page of 554; the owner had chosen the breadcrumb); every set of controls sits in **one frame like the tab bar** (Glass .72, pills inside, equal widths): the playlists (rows are pills, **Edit** a word at the row's end), Rename / Edit link / Remove, M3U / Xtream / File / Reload, Group channels by, Sleep timer (3 per row), Language (2 per row), TV guide (Edit link / Reload / Remove). `ChoiceFrame` holds choices; `ChoiceBox` is a 44 dp pill. While a playlist's Edit is open only that playlist shows, with its address and options. Short words: "Rename", "Edit link", "Reset order" (new strings, 9 languages). Parental control and About keep their rows for now.
- next — Settings pages: no big "‹ Section" heading and no "Your playlists" line; the section's name sits small (14sp, Muted) beside the page, set off by a short vertical line (owner's pick "B side"); Settings starts 18 dp under the tabs like Live TV. Settings › Playlist: the button beside every playlist is now **Edit** (was Remove): it opens that playlist's address with Rename / Change link / Remove, for any playlist; OK on a playlist plays it; Back closes the buttons onto Edit (`playlistDetails` now holds the open playlist's URL).
- next — Empty pages (no films / no series / no channels) redesigned, owner's pick "2 typographic": left-aligned beside a thin line, the page's name large and light (54sp ExtraLight), a bold line ("Nothing here in “playlist” yet."), the old explanation in grey, buttons "Add a playlist" (to Settings) and, on Movies/Series when live channels exist, "Watch Live TV". New strings in `ExtraStrings.kt` (9 languages). Movies/Series header: the "N titles" count now stays in its corner.
- next — Channel grid: the scroll bar now sits 22 dp past the last tile column (was at the grid's far edge, ~70 dp away) and ▲ CH ▼ sits just past the bar, at its top (owner's pick "2"); the arrows touch "CH" more closely (text's line room trimmed). Tile size unchanged (owner declined 5 per row).
- next — Batch of 5 Dec night: (1) ▲ CH ▼ arrows 12×8 dp, 1 dp from "CH", hint at the scroll bar's top, its centre ~20 dp from the bar; (2) channel card 264 dp wide (was 288) and, away from the video, aligned to the top right under the tab bar (top 107 dp) instead of centred; (3) Settings › Playlist: Back / Cancel from Rename or Change link returns to the playing playlist's buttons, focus on the button pressed (`settingsPageOpen`, `playlistDetails`, `lastPlaylistEdit` hoisted in `MainScreen` above the edit screen's early return); (4) the playing playlist shows `RadioMark` instead of a mint dot. Owner to check all four; German labels may be cut on the narrower card.
- next — Live TV: the line above the tiles ("CH± 16" and "N channels") is gone; the grid starts a little higher (18 dp under the tabs' gap; the count stays in the side list). A quiet ▲ CH ▼ (`ChannelKeyHint`, 9sp, Muted .7) sits half-way between the last tile column and the scroll bar, at the bar's middle, only when the list is longer than one CH turn (4 rows); it is in `ChannelGrid`, so Search and Favourites show it too. The owner chose this from sketches (no 3D key, nothing eye-catching).
- next — Channel card (held OK on a tile): one fixed size in every language, as tall as its most rows (6, with "Remove from history"); rows 42 dp, text 16sp (`OptionRowHeight`, `OptionsHeight` in `FlipCard.kt`). Away from the video, cards sit under the tab bar (top 107 dp): in Arabic the card had grown over it. Owner to check in Arabic and English, a channel in and out of history.
- next — Tiles no longer change a few seconds after the grid appears: clean names, labels and quality badges of each list are worked out once and kept on disk (`ui/TileNameCache.kt`, cacheDir/tile-names, newest 40 lists; key = fingerprint of keys, names, logos, categories, language; tested in `TileNameCacheTest`). Read at start while the opening dots show; start also waits up to 3 s for the logo index so the first grid matches the kept one. A new list (new playlist, picked logo, other language) still changes once. Owner to check: open All channels twice (restart between), a few sections, change language.
- next — Light/dark tile back to the rule of 534 (owner's choice: Al Arabiya was better before). Undoes 540, e22cb01 and 82eca8e for the tile colour only.
- next — Light/dark tile, third rule of 5 Dec: solid black or blue shapes (eagle, France 2/4, "20", A&E, :24, A1, 13) and Sky's small blue "sky" now get the light tile; white words with a black outline keep the dark one. The 20:09 rule took solid shapes for their own ground. Owner to check on the TV.
- next — Light/dark tile: new outline-contrast rule (see section 5b). Sky and HSE get the light tile; Al Arabiya and BBC stay dark. Owner should check Univision and others.
- next — Quality badge, general rule: versions are found by NAME (clean tile name without quality marks and [tags]), not by logo; badge only when a channel comes in 2+ qualities, never for a single version even if named HD. Reads the clean names ("ʜᴅ" → HD); FHD = HD, UHD = 4K (tested). Owner wants mechanisms, never per-channel fixes.
- next — Labels, general rule (owner wants a mechanism, not one-channel fixes): only words EVERY channel under the logo has are dropped (was: more than half); round-bracket words count like any word; [tags] and picture sizes never show. Tested: arte trio, Sky Germany/Germany 2/Austria, beIN, Alwan, DW. A group with one odd channel may now show longer labels ("Rotana Cinema").
- 542 — Labels: round brackets whole, [tags] never.
- 541 — Tile label under a shared logo sits 6 dp above the tile's edge (was 2). Labels use the words in brackets when the names read the same without them ("arte (France)" / "arte (Germany)", tested). Search's watch history keeps the order it had when Search opened; one watched since comes at the end (owner's choice 1 of 2, taken by default).
- 540 — Light tile: a logo that fills 90%+ of its picture (its own background, e.g. Al Arabiya's navy square, BBC's red square) keeps the dark tile (`LogoTone.plate(filled)`, tested). Owner said to try it and will ask to undo if it looks worse.
- 539 — Settings › Playlist: smaller rows, name cut at ~8 letters, counts with words at the row's end; OK on the playing playlist shows its address + Rename / Change link / Remove (`renamePlaylist`, `relinkPlaylist`); after a removal the focus goes to the playing playlist (a quick second OK removed the next one).
- 537 — Settings › Playlist: names only, box of three, page as wide as the list.
- 536 — Player bar shows the logo picked for a category.
- 535 — Search logo keeps see-through PNGs.
- 534 — Light tile at dark share 0.25; diagnostic numbers removed; Playlist page back to top.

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
- The app can be compiled and tested where the agent runs since 24 Dec, if dl.google.com answers: Android command-line tools in /tmp,
  then `./gradlew testDebugUnitTest lint`.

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
- **For every photo, video or note:** say in a line or two what you understood, ask "anything else?", **change nothing** until he writes «خلص» / «اعمل هدول». Notes come in batches.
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
**Started (9 Dec, 39: the glass card with icon and title on every page; the rest below is still to do):** Settings in the look of Gemini's mockups he sent (4 photos):
each section in the panel shows its value at its end (Playlist "tva", TV guide "Not set", Sleep timer "Off", Language
"English", Parental "Set", Backgrounds "Steel"); every page is one glass card with an icon + title at its top, rows
inside as full-width rounded rows. **Green focus, never blue.** Only our existing options (none of Gemini's invented ones:
age restriction, auto update, update interval, lock adult content). The card sits **closer to the panel** and is
**exactly as tall as it** (top and bottom level). Not yet asked: the small subtitle under the title and the
"Press OK…" footer (they explain the obvious; leave them out unless he wants them).
Show him a picture before building.

Latest push: 8 Dec (34). The night of 8 Dec ended with the big-data test (`stv-big-test.m3u`, ~300k entries, sent from
the phone with Settings › Playlist › Phone): it loads, opens fast on Live TV, Series no longer freezes.
Waiting on the owner for:
- how 618+ behaves with the big list (Settings and Back answering while films and series load);
- whether he wants channels told apart only by a number ordered by number ("2" before "12", e.g. شاهد وثائقية) — asked,
  not clearly answered; not built;
- Settings in one style (section 7) — postponed by him;
- seeing on the TV: posters two whole rows + ▲ CH ▼, the import name with "Loading…", Parental shelves, backgrounds list.

Importing a file streams it into the cache in
batches of 1,000 instead of holding the whole playlist in memory; the import row shows how many
channels are in, and the live channels already read show on screen while the rest imports. A
failed import clears the half-written cache, so the next start loads the saved playlist again.
