#!/usr/bin/env python3
"""Makes the app's Arabic TV guide (branch `epg`, guide.xml.gz); run every day by .github/workflows/guide.yml.

The big Arabic guide (github.com/iiMNM/arabic-epg) reads elcinema.com's hours as UTC, but the site shows them in
another time zone and does not say which; its Rotana hours are three hours early. So those channels are read here from
elcinema.com, and the zone is worked out each time from channels whose hours are known (Shahid, OSN). If it cannot be
worked out they are left out: no programme is better than a wrong one. The other channels are passed on as they are.
"""
import collections
import datetime as dt
import gzip
import html
import json
import re
import sys
import time
import urllib.request
import xml.etree.ElementTree as ET

BIG = "https://raw.githubusercontent.com/iimnm/arabic-epg/output/guide.xml.gz"
UTC = dt.timezone.utc
DAY = 24 * 60

# Channels read from elcinema.com/tvguide/<number>/.
CHANNELS = {
    "ERTU1.eg@SD": 1101, "OnDrama.eg@SD": 1134, "AbuDhabiTV.ae@SD": 1136, "ElMehwarChannel.eg@SD": 1145,
    "RotanaDrama.sa@SD": 1147, "RotanaCinemaEgypt.eg@SD": 1148, "RotanaKhalijia.sa@SD": 1149,
    "NileDrama.eg@SD": 1156, "LBCInternational.lb@SD": 1168, "AlKaheraWalNas.eg@SD": 1174,
    "Cima.eg@SD": 1176, "SamaDubai.ae@SD": 1177, "SharjahTV.ae@SD": 1188, "CBCDrama.eg@SD": 1199,
    "OnE.eg@SD": 1203, "iFilmArabic.ir@SD": 1204, "AlJadeed.lb@SD": 1216, "RotanaClassic.sa@SD": 1217,
    "AlNaharDrama.eg@SD": 1223, "SadaElbalad.eg@SD": 1226, "SadaElbaladDrama.eg@SD": 1227,
    "AlKaheraWalNas2.eg@SD": 1252, "AlSharqiyaMinKabla.ae@SD": 1269,
    "TeN.eg@SD": 1280, "DubaiZaman.ae@SD": 1283, "RotanaCinemaKSA.sa@SD": 1289,
    "AmmanTV.jo@SD": 1298, "Alsumaria.iq@SD": 1301, "FujairahTV.ae@SD": 1302, "beINDrama1.qa@SD": 1309,
    "AlAoula.ma@MiddleEast": 1312, "JordanTV.jo@SD": 1314, "beINSeries2.qa@SD": 1328,
    "MasperoZaman.eg@SD": 1336, "AlSaeedah.eg@SD": 1339, "LBC.sa@SD": 1341, "AlIraqia.iq@SD": 1349,
    "RotanaComedy.sa@SD": 1358, "UTV.iq@SD": 1367,
    "MixBelAraby.eg@SD": 1371, "HadhramautTV.ye@SD": 1374, "Althania.sy@SD": 1398, "Masah.sa@SD": 1401,
}

# Channels whose hours the big guide has right, to work out the site's time zone.
KNOWN = {
    "MBC1.ae@SD": 1127, "MBC2.ae@SD": 1128, "MBC4.ae@SD": 1129, "MBCDrama.ae@SD": 1194,
    "MBCMasr.eg@SD": 1239, "MBCMasr2.eg@SD": 1278, "DMC.eg@SD": 1290, "MTV.lb@SD": 1296,
    "RoyaTV.jo@SD": 1299, "OmanTV.om@SD": 1317, "MBCIraq.iq@SD": 1340,
}

# The big guide has another channel's programmes under these (24 Dec 2026): read from elcinema.com as well.
CHANNELS.update({"OSNComedy.ae@SD": 1257, "OSNMoviesHollywood.ae@SD": 1391, "OSNYahala.ae@SD": 1205})

# Channels of foreign films and series: the broadcasters write even "Dune" in Arabic letters, so their titles are
# taken in English (owner, 24 Dec), the stories stay in Arabic. By number on elcinema.com/en, or on Shahid.
ENGLISH_ELCINEMA = {
    "OSNComedy.ae@SD": 1257, "OSNMoviesAction.ae@SD": 1211, "OSNMoviesHollywood.ae@SD": 1391,
    "OSNMoviesPremiere.ae@SD": 1213, "OSNShowcase.ae@SD": 1394,
}
ENGLISH_SHAHID = {"MBC2.ae@SD": 400917, "MBCAction.ae@SD": 400921, "MBCMax.ae@SD": 400924}

# Left out: elcinema.com and another source are one or two hours apart on them (23 Dec 2026), or its hours are the
# big guide's wrong ones.
DOUBTFUL = ["AlDafrahTV.ae@SD", "AlSaudiya.sa@SD", "EgyptianTV.eg@SD", "SBC.sa@SD", "ThikrayatTV.sa@SD",
            # Another channel's programmes under these names (Kill Bill on the children's one), and no other source.
            "OSNKids.ae@SD", "OSNMezze.ae@SD", "OSNYahalaAflam.ae@SD"]


def fetch(url):
    request = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (compatible; stv-guide/1.0)"})
    for attempt in range(3):
        try:
            with urllib.request.urlopen(request, timeout=60) as response:
                return response.read()
        except OSError as error:
            print(f"{url}: {error}", file=sys.stderr)
            time.sleep(3 * (attempt + 1))
    return b""


def text(markup):
    return re.sub(r"\s+", " ", html.unescape(html.unescape(re.sub(r"<[^>]+>", " ", markup)))).strip()


def page_items(page):
    """(minute of the day as the site shows it, minutes long, title, story), in the page's order."""
    items = []
    for block in page.split('<div class="boxed-category')[1:]:
        clock = re.search(r"(\d\d):(\d\d)\s*(صباح|مساء|AM|PM)", block)
        length = re.search(r"\[(\d+)", block)
        title = re.search(r'<ul class="unstyled no-margin">\s*<li>(.*?)</li>', block, re.S)
        if not clock or not length:
            continue
        minute = int(clock[1]) % 12 * 60 + int(clock[2]) + (12 * 60 if clock[3] in ("مساء", "PM") else 0)
        # The story comes after the list of actors, its end behind a "read more".
        story = re.search(r"</ul>\s*</li>\s*<li>(?!.*<li>)(.*?)</li>", block, re.S)
        story = re.sub(r"\s*\.{3}\s*اقرأ المزيد\s*", " ", text(story[1])) if story else ""
        items.append((minute, int(length[1]), text(title[1]) if title else "", story))
    return items


def plain(title):
    title = re.sub("[أإآ]", "ا", re.sub("موسم.*|حلقة.*|برنامج|فيلم|مسلسل", "", title))
    return re.sub(r"[\W\d_]+", "", title).lower()


def zone_shift(known):
    """Minutes to add to the site's hours to get UTC. [known]: (page items, big guide's programmes) per channel."""
    votes = collections.Counter()
    for items, programmes in known:
        shifts = collections.Counter()
        for minute, _, title, _ in items:
            name = plain(title)
            if len(name) > 3:
                shifts.update({(p[0].hour * 60 + p[0].minute - minute) % DAY for p in programmes if plain(p[2]) == name})
        if shifts and shifts.most_common(1)[0][1] >= 5:
            votes[shifts.most_common(1)[0][0]] += 1
    print("Shift votes (minutes: channels):", dict(votes))
    if not votes:
        return None
    shift, agreed = votes.most_common(1)[0]
    # Two in three of the channels must agree, three at least.
    return shift if agreed >= 3 and agreed * 3 >= sum(votes.values()) * 2 else None


def dated(items, shift, now):
    """The page's programmes in UTC. The page starts about now; its dates are left aside (they turn at the site's
    own midnight, not at the one its hours follow), a smaller hour than the one before means the next day."""
    result = []
    if not items:
        return result
    midnight = now.replace(hour=0, minute=0, second=0, microsecond=0)
    first = midnight + dt.timedelta(minutes=(items[0][0] + shift) % DAY)
    start = min((first + dt.timedelta(days=d) for d in (-1, 0, 1)), key=lambda t: abs(t - now))
    before = items[0][0]
    for minute, length, title, story in items:
        start += dt.timedelta(minutes=(minute - before) % DAY)
        before = minute
        result.append([start, start + dt.timedelta(minutes=length), title, story])
    for one, following in zip(result, result[1:]):
        one[1] = min(one[1], following[0])
    return [p for p in result if p[2] and p[1] > p[0]]


def shahid_titles(now):
    """{channel: {start: English title}} of the Shahid channels, for the days the guide covers."""
    titles = collections.defaultdict(dict)
    channels = {number: channel for channel, number in ENGLISH_SHAHID.items()}
    for day in range(3):
        date = (now + dt.timedelta(days=day)).strftime("%Y-%m-%d")
        answer = fetch("https://api2.shahid.net/proxy/v2.1/shahid-epg-api/?csvChannelIds=" + ",".join(map(str, channels))
                       + f"&from={date}T00:00:00.000Z&to={date}T23:59:59.999Z&country=SA&language=en&Accept-Language=en")
        try:
            for channel in json.loads(answer)["items"]:
                for item in channel["items"]:
                    start = dt.datetime.fromisoformat(item["actualFrom"][:19]).replace(tzinfo=UTC)
                    title = re.sub(r"\s+Season (\d+) Episode (\d+)$", r" S\1 E\2", item["title"].strip())
                    # An Arabic programme in Latin letters is no better than a film in Arabic ones.
                    if not re.match(r"Al |Mala'eb", title):
                        titles[channels[int(channel["channelId"])]][start] = title
        except (ValueError, KeyError, TypeError) as error:
            print(f"Shahid {date}: {error}", file=sys.stderr)
    return titles


def in_english(programmes, english):
    """Gives [programmes] the titles of [english] (start: title) at the same minute, and the same title elsewhere on the
    channel. Left alone when fewer than half agree on their starts: it is then not the same schedule."""
    inside = [p for p in programmes if english and min(english) <= p[0] <= max(english)]
    same = [p for p in inside if english.get(p[0])]
    if not same or len(same) * 2 < len(inside):
        return 0
    known = collections.defaultdict(collections.Counter)
    for programme in same:
        known[programme[2]][english[programme[0]]] += 1
    changed = 0
    for programme in programmes:
        # Its own at that minute; for an episode shown again at an hour the other schedule lacks, the usual one.
        title = english.get(programme[0]) or (known[programme[2]].most_common(1)[0][0] if programme[2] in known else "")
        if title:
            programme[2] = title
            changed += 1
    return changed


def read_time(value):
    return dt.datetime.strptime(value.strip(), "%Y%m%d%H%M%S %z").astimezone(UTC)


def main(out):
    now = dt.datetime.now(UTC)
    names, guide = {}, collections.defaultdict(list)
    for element in ET.fromstring(gzip.decompress(fetch(BIG))):
        if element.tag == "channel":
            names[element.get("id")] = [n.text or "" for n in element.findall("display-name")]
        elif element.tag == "programme":
            guide[element.get("channel")].append([read_time(element.get("start")), read_time(element.get("stop")),
                                                  element.findtext("title") or "", element.findtext("desc") or ""])

    pages = {}
    for channel, number in {**KNOWN, **CHANNELS}.items():
        pages[channel] = page_items(fetch(f"https://elcinema.com/tvguide/{number}/").decode("utf-8", "replace"))
        time.sleep(0.5)
    shift = zone_shift([(pages[c], guide.get(c, [])) for c in KNOWN])
    print("Shift:", shift)
    for channel in CHANNELS:
        guide[channel] = [] if shift is None else dated(pages[channel], shift, now)

    english = shahid_titles(now)
    for channel, number in ENGLISH_ELCINEMA.items():
        items = page_items(fetch(f"https://elcinema.com/en/tvguide/{number}/").decode("utf-8", "replace"))
        # Without the season's number at the end ("Avenue 5 S2"): the title may serve another season's episode.
        english[channel] = {} if shift is None else {p[0]: re.sub(r"\s+S\d+$", "", p[2]) for p in dated(items, shift, now)}
        time.sleep(0.5)
    for channel, titles in english.items():
        guide[channel] = [p for p in guide[channel] if "not available" not in titles.get(p[0], "")]
        print(f"{channel}: {in_english(guide[channel], titles)} of {len(guide[channel])} titles in English")

    guide = {c: p for c, p in guide.items() if c not in DOUBTFUL and any(end > now for _, end, _, _ in p)}
    playing = sum(any(start <= now < end for start, end, _, _ in p) for p in guide.values())
    print(f"{len(guide)} channels, {playing} with a programme now, {sum(c in guide for c in CHANNELS)} from elcinema.com")
    if playing < 150:
        sys.exit("Too few channels: the guide already published is kept")

    # "MBC1.ae" serves every feed of a playlist (@SD, @HD); the feed stays only where the guide has two of one channel.
    feeds = collections.Counter(c.split("@")[0] for c in guide)
    alone = {c: c.split("@")[0] for c in guide if feeds[c.split("@")[0]] == 1}
    guide = {alone.get(c, c): p for c, p in guide.items()}
    names = {alone.get(c, c): n for c, n in names.items()}

    tv = ET.Element("tv", {"generator-info-name": "galsa TV guide; sources: elcinema.com, github.com/iiMNM/arabic-epg"})
    for channel in sorted(guide):
        element = ET.SubElement(tv, "channel", id=channel)
        for name in names.get(channel) or [channel]:
            ET.SubElement(element, "display-name").text = name
    for channel in sorted(guide):
        for start, end, title, story in sorted(guide[channel], key=lambda p: p[0]):
            element = ET.SubElement(tv, "programme", start=start.strftime("%Y%m%d%H%M%S +0000"),
                                    stop=end.strftime("%Y%m%d%H%M%S +0000"), channel=channel)
            ET.SubElement(element, "title").text = title
            if story:
                ET.SubElement(element, "desc").text = story
    with gzip.open(out, "wb") as file:
        ET.ElementTree(tv).write(file, encoding="utf-8", xml_declaration=True)


if __name__ == "__main__":
    main(sys.argv[1])
