"""Builds src/main/resources/com/osrsplaylist/track_tags.json from the OSRS Wiki music table.

Usage:  python tools/generate_tags.py [cached_music_page.json]

Without an argument it downloads the wiki's Music page. Each track gets genres from
classify_rules.py (unlock location, quest/boss mentions, tempo), then overrides.txt
replaces those for any track listed there. split() then sorts the broad tags into
playlist-sized genres; the script fails if any genre has more than 100 tracks.
"""
import html
import json
import os
import re
import sys
import urllib.parse
import urllib.request

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from classify_rules import classify, split  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "com", "osrsplaylist", "track_tags.json")
OVERRIDES = os.path.join(ROOT, "tools", "overrides.txt")
WIKI_URL = ("https://oldschool.runescape.wiki/api.php?action=parse&page=Music"
            "&prop=text&format=json&formatversion=2")
CODES = {"Pe": "PEACEFUL", "Sk": "SKILLING", "Q": "QUESTING", "M": "PVM", "B": "BOSSING", "P": "PVP"}
# Must match the Genre enum in the plugin
GENRE_ORDER = [
    "PEACEFUL_CALM", "PEACEFUL_EASYGOING", "PEACEFUL_LIVELY", "SKILLING_HOTSPOTS", "SEAS_AND_SAILING",
    "QUESTING_STORY", "QUESTING_ACTION", "QUEST_BOSSES", "PVM_DARK", "PVM_INTENSE", "BOSSING", "RAIDS", "PVP",
]
PLAYLIST_LIMIT = 100


def load_page(path):
    if path:
        with open(path, encoding="utf-8") as f:
            return json.load(f)["parse"]["text"]
    req = urllib.request.Request(WIKI_URL, headers={"User-Agent": "osrs-playlist-tag-generator/1.0"})
    with urllib.request.urlopen(req, timeout=60) as resp:
        return json.load(resp)["parse"]["text"]


def clean(fragment):
    return html.unescape(re.sub(r"<[^>]+>", "", fragment)).strip()


def parse_tracks(page):
    start = page.find("music-tracks sticky-header")
    table = page[start:page.find("</table>", start)]
    tracks = []
    for attr_name, body in re.findall(r'<tr data-music-track-name="([^"]*)">(.*?)</tr>', table, re.S):
        cells = re.findall(r"<td[^>]*>(.*?)</td>", body, re.S)
        name = html.unescape(attr_name)
        if "�" in name:
            # The wiki mangles some characters (e.g. "æ") in the attribute; the link URL has them right
            href = re.search(r'href="/w/([^"]+)"', cells[0])
            name = urllib.parse.unquote(href.group(1)).replace("_", " ")
            name = re.sub(r" \(music track\)$", "", name)
        page = urllib.parse.unquote(re.search(r'href="/w/([^"]+)"', cells[0]).group(1)).replace("_", " ")
        tracks.append({"name": name, "page": page, "unlock": clean(cells[1]), "bpm": clean(cells[3])})
    return tracks


def load_overrides():
    overrides = {}
    with open(OVERRIDES, encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            name, _, codes = line.rpartition("=")
            codes = codes.strip()
            overrides[name.strip()] = set() if codes == "-" else {CODES[c.strip()] for c in codes.split(",")}
    return overrides


def main():
    tracks = parse_tracks(load_page(sys.argv[1] if len(sys.argv) > 1 else None))
    overrides = load_overrides()
    names = {t["name"] for t in tracks}

    for missing in sorted(set(overrides) - names):
        print(f"WARNING: override for unknown track '{missing}'")

    by_genre = {g: [] for g in GENRE_ORDER}
    rule_only = []
    for track in tracks:
        if track["name"] in overrides:
            tags = overrides[track["name"]]
        else:
            tags = classify(track["name"], track["unlock"], track["bpm"])
            rule_only.append(track["name"])
        for genre in split(tags, track["unlock"], track["bpm"]):
            by_genre[genre].append(track["name"])

    too_big = {g: len(t) for g, t in by_genre.items() if len(t) > PLAYLIST_LIMIT}
    if too_big:
        sys.exit(f"ERROR: genres over the {PLAYLIST_LIMIT}-track playlist limit, split them further: {too_big}")

    for genre in by_genre:
        by_genre[genre].sort(key=str.lower)

    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        json.dump(by_genre, f, indent="\t", ensure_ascii=False)
        f.write("\n")

    print(f"{len(tracks)} tracks, {len(overrides)} manual, {len(rule_only)} rule-based")
    for genre in GENRE_ORDER:
        print(f"  {genre}: {len(by_genre[genre])}")


if __name__ == "__main__":
    main()
