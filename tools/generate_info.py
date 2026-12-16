"""Builds src/main/resources/com/osrsplaylist/track_info.json: composer, instruments and other
credits for every music track, taken from each track's OSRS Wiki infobox.

Usage:  python tools/generate_info.py [cached_music_page.json] [cache_dir]

The plugin bundles this file, so it never contacts the wiki while you play.
OSRS Wiki content is licensed CC BY-NC-SA 3.0; the plugin credits the wiki when showing it.
"""
import json
import os
import re
import sys
import time
import urllib.parse
import urllib.request

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_tags import ROOT, load_page, parse_tracks  # noqa: E402

OUT = os.path.join(ROOT, "src", "main", "resources", "com", "osrsplaylist", "track_info.json")
API = "https://oldschool.runescape.wiki/api.php"
HEADERS = {"User-Agent": "osrs-playlist-tag-generator/1.0"}
FIELDS = ["composer", "instruments", "album", "release", "hint", "duration", "tempo"]


def fetch_wikitext(pages, cache_dir):
    """Returns {page title: wikitext}, 50 pages per request, following redirects."""
    cache_file = os.path.join(cache_dir, "track_pages.json") if cache_dir else None
    if cache_file and os.path.exists(cache_file):
        with open(cache_file, encoding="utf-8") as f:
            return json.load(f)

    texts = {}
    for i in range(0, len(pages), 50):
        batch = pages[i:i + 50]
        query = urllib.parse.urlencode({
            "action": "query", "prop": "revisions", "rvprop": "content", "rvslots": "main",
            "format": "json", "formatversion": 2, "redirects": 1, "titles": "|".join(batch),
        })
        with urllib.request.urlopen(urllib.request.Request(f"{API}?{query}", headers=HEADERS), timeout=60) as r:
            data = json.load(r)["query"]
        # Map each requested title through normalisation and redirects to the page actually returned
        alias = {}
        for kind in ("normalized", "redirects"):
            for entry in data.get(kind, []):
                alias[entry["from"]] = entry["to"]
        returned = {p["title"]: p["revisions"][0]["slots"]["main"]["content"]
                    for p in data["pages"] if "revisions" in p}
        for title in batch:
            target = title
            while target in alias:
                target = alias[target]
            if target in returned:
                texts[title] = returned[target]
        print(f"fetched {min(i + 50, len(pages))}/{len(pages)}")
        time.sleep(1)  # be polite to the wiki

    if cache_file:
        with open(cache_file, "w", encoding="utf-8") as f:
            json.dump(texts, f, ensure_ascii=False)
    return texts


def strip_markup(value):
    value = re.sub(r"<ref[^>]*/>|<ref[^>]*>.*?</ref>", "", value, flags=re.S)
    value = re.sub(r"<br\s*/?>", ", ", value)
    value = re.sub(r"<[^>]+>", "", value)
    value = re.sub(r"\[\[(?:[^\]|]*\|)?([^\]]*)\]\]", r"\1", value)  # [[link|text]] -> text
    value = re.sub(r"\{\{[^{}]*\}\}", "", value)
    value = value.replace("'''", "").replace("''", "")
    return re.sub(r"\s+", " ", value).strip(" ,")


def parse_infobox(text):
    start = text.find("{{Infobox Music")
    if start < 0:
        return {}
    raw = {}
    for line in text[start:].splitlines()[1:]:
        if line.startswith("}}"):
            break
        m = re.match(r"\|\s*([a-z]+)(\d*)\s*=\s*(.*)", line)
        if m and m.group(1) in FIELDS:
            value = strip_markup(m.group(3))
            # Infoboxes with several versions use composer1, composer2...; keep the first filled one
            if value and m.group(1) not in raw:
                raw[m.group(1)] = value
    return raw


def main():
    tracks = parse_tracks(load_page(sys.argv[1] if len(sys.argv) > 1 else None))
    cache_dir = sys.argv[2] if len(sys.argv) > 2 else None
    texts = fetch_wikitext([t["page"] for t in tracks], cache_dir)

    info, missing = {}, []
    for track in tracks:
        box = parse_infobox(texts.get(track["page"], ""))
        if not box:
            missing.append(track["name"])
            continue
        info[track["name"]] = box

    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        json.dump(info, f, indent="\t", ensure_ascii=False, sort_keys=True)
        f.write("\n")

    with_composer = sum(1 for v in info.values() if "composer" in v)
    with_instruments = sum(1 for v in info.values() if "instruments" in v)
    print(f"{len(info)} tracks with info: {with_composer} with composer, {with_instruments} with instruments")
    if missing:
        print(f"no infobox for {len(missing)}: {missing}")


if __name__ == "__main__":
    main()
