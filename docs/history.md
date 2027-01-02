# galsa TV: older changes

Moved here from `PROJECT_CONTEXT.md` ("Latest changes") on 2 Jan 2027. Newest first. Files and names may have changed since.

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
