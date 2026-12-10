# Provider-agnostic playlist classification

## Goal

Build one reusable classification engine for every M3U/M3U8 and Xtream playlist. A playlist is input data, never the source of hard-coded product structure. The 523-group sample is a regression fixture, not a provider-specific configuration.

## Non-negotiable invariants

- Preserve every source entry, source group name, source group identity/order, and stream URL.
- Do not mutate source names or the existing display-name cleanup/normalization pipeline (ProviderNames.kt).
- Classification is metadata layered over source data; it must never rename, merge, delete, or duplicate source groups or channels.
- Unknown or ambiguous names remain unclassified/Other with an explicit confidence/review state. Never force a guess.
- Provider aliases are resolved through a maintainable registry of explicit aliases, not substring/fuzzy matching alone.
- Quality/codec/language/dubbing labels (HD, 4K, HEVC, dubbed, subtitled) are attributes, not providers or countries.
- Regions (Arab world, Gulf, Levant, Europe, Latin America, EX-YU, etc.) are distinct from sovereign countries.
- Country codes are hints only. Resolve conflicts using the full label and context; never trust a two-letter prefix in isolation.

## Classification model

Keep three independent layers:

1. Source — stable source playlist/group/entry identifiers, original names, original order, and original metadata.
2. Classification — zero or more typed facts: provider family, country, region, content domain, genre, event/person, language, quality/codec attributes, confidence, and explanation.
3. Presentation — projections over the same source entries: provider-first, region/country, or original provider order. A projection references source IDs; it does not create copies.

A group can carry multiple facts at once (for example country + provider + sport). Classification must be multi-label, not a single mutually exclusive bucket.

## Content placement

- A continuously playable linear stream belongs in Live TV, even when its title is a film, series, or themed channel.
- A movie or episode available on demand belongs in Movies or Series.
- A series container/season/episode relationship is determined from source/API structure and episode metadata, not merely from the word series in a group title.
- Keep this content-kind decision separate from provider/country/genre classification.

## Resolution pipeline

1. Read source metadata without rewriting it.
2. Apply explicit high-confidence signals first: Xtream endpoint type, structured country/language metadata, known provider alias registry, and known stream/file schemes.
3. Parse country and region names from the full group label using localized dictionaries and conflict checks.
4. Resolve provider aliases only on token/phrase boundaries; retain all matched facts when a label names multiple brands.
5. Extract genre, event, person, language, and technical attributes as separate dimensions.
6. Combine evidence with provenance and confidence. Conflicting evidence produces needsReview, not silent precedence.
7. Produce a presentation projection while retaining source order and stable identity.

## Extensibility

- Provider aliases, country/region names, and genre vocabulary live in data registries that can be extended without changing the resolver algorithm.
- New providers must be addable as registry data; they must not require a provider-specific branch in the core algorithm.
- Keep generic fallback behavior stable when registries do not recognize a new provider.

## Validation

Use the 523-group sample as a regression corpus. Tests must cover:
- provider aliases across Arabic, Latin, and mixed-script labels;
- country + provider and country + genre combinations;
- conflicting/misleading country prefixes;
- multiple providers in one label;
- region versus country distinctions;
- quality/codec/dubbing attributes not becoming providers;
- original group identity/order/name preservation;
- unknown labels remaining reviewable;
- live linear streams versus VOD movies/episodes;
- no duplicate source entries across presentation modes.

## Integration boundary

The first implementation must be additive and isolated. Do not replace ProviderNames.kt, do not alter name cleanup, and do not change the existing grouping UI until the classifier and regression tests are reviewed. Existing channel grouping remains the fallback until the new engine is explicitly integrated.
## Registry and reference set

- `DefaultClassificationRegistry` holds the shipped aliases (providers, countries, regions, genres,
  people, events). It is not wired into the app.
- `app/src/test/resources/classification/groups-523.tsv` holds the 523 group names of the reference
  playlist, verbatim, with the expected providers, countries, regions and person/event/unresolved flag.
- A country prefix is read only from the `XX ⚡` form. It applies when the name gives no country or
  region. A prefix that contradicts the name is reported for review; the name wins, except `CA` and `NL`.
- A provider or country found only inside a longer region, genre, person or event phrase is ignored.

### Where the expected values differ from the reference table

- Beyond Gulf, Levant, Maghreb and Europe, these are regions too: ex-Yugoslavia, Latin America,
  Caribbean, Africa, Asia.
- Italian, French and Spanish movies get a country, as German and Turkish ones do.
- `H265` is a codec, not a provider.
- `LOCAL 4K` / `LOCAL 8K` are beIN: the name says so and the channels are beIN.
- `NETFLİX & MARVEL` keeps both providers; `Watchbox` is Watchbox only; `PLEX Deutschland` is German.
- `TR Sub` (now showing) is Turkish; `NL ⚡NEWZEALAND` is the Netherlands (its channels are Dutch).
