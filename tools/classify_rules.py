"""First-pass genre rules, based on where a track unlocks and its tempo.

Used by generate_tags.py. Manual corrections live in overrides.py and always win.
"""
import re

BOSS_WORDS = [
    "during the fight", "boss", "throne room", "kree'arra", "general graardor", "k'ril", "commander zilyana",
    "nex", "corporeal beast", "zulrah", "vorkath", "nightmare", "phosani", "kraken", "cerberus", "abyssal sire",
    "thermonuclear", "grotesque guardians", "alchemical hydra", "sarachnis", "hespori", "zalcano", "tempoross",
    "wintertodt", "gauntlet", "inferno", "tzhaar-ket-rak", "fight caves", "jad", "zuk", "chambers of xeric",
    "great olm", "theatre of blood", "verzik", "tombs of amascut", "wardens", "phantom muspah", "duke sucellus",
    "vardorvis", "leviathan", "whisperer", "scurrius", "araxxor", "hueycoatl", "moons of peril", "sol heredit",
    "fortis colosseum", "yama", "doom of mokhaiotl", "royal titans", "amoxliatl", "kalphite queen", "king black dragon",
    "chaos elemental", "vet'ion", "venenatis", "callisto", "scorpia", "giant mole", "dagannoth kings", "barrows",
    "skotizo", "obor", "bryophyta", "mimic", "hydra", "demonic gorilla", "zilyana", "graardor",
]
PVP_WORDS = [
    "wilderness", "bounty hunter", "last man standing", "clan wars", "pvp", "soul wars", "castle wars",
    "ferox enclave", "emir's arena", "duel arena", "deadman",
]
PVM_WORDS = [
    "dungeon", "cave", "cavern", "slayer", "catacomb", "stronghold", "crypt", "tunnel", "lair", "sewer",
    "underground", "dragon", "demon", "lizardman", "chasm", "pit", "nightmare zone", "pest control",
    "barbarian assault", "fight pit", "abyss", "forthos", "karuulm", "tomb",
]
SKILLING_WORDS = [
    "guild", "mine", "mining", "farm", "fishing", "wintertodt", "tempoross", "zalcano", "guardians of the rift",
    "motherlode", "blast furnace", "volcanic mine", "trawler", "forestry", "woodcutting", "agility", "sepulchre",
    "rooftop", "hunter", "birdhouse", "fossil island", "mahogany homes", "giants' foundry", "sailing", "ocean",
    "sea", "port ", "harbour", "dock", "shipyard", "lumber", "allotment", "tithe", "mess hall", "brewery",
    "rainforest", "valley", "lake", "river", "coast", "beach", "island", "forest", "woods", "village",
]
PEACEFUL_WORDS = [
    "village", "town", "forest", "woods", "valley", "lake", "river", "garden", "farm", "meadow", "island",
    "beach", "coast", "rainforest", "grove", "park", "monastery", "church", "temple", "house", "bank",
    "pub", "inn", "elf", "elven", "gnome", "tree", "spirit", "hill", "field", "glade", "bay", "harbour", "port ",
]
HOLIDAY_WORDS = ["christmas", "hallowe", "easter", "holiday", "birthday", "april fool"]


def has(text, words):
    return any(w in text for w in words)


def classify(name, unlock, bpm):
    """Returns a set of genre keys for a track."""
    u = unlock.lower()
    tags = set()
    tempo = float(bpm) if re.match(r"^[\d.]+$", bpm or "") else None

    if has(u, HOLIDAY_WORDS):
        return tags  # holiday tracks stay untagged unless overridden

    if re.search(r"\bquest\b", u) or "during the" in u and "quest" in u:
        tags.add("QUESTING")
    if has(u, BOSS_WORDS):
        tags.add("BOSSING")
    if has(u, PVP_WORDS):
        tags.add("PVP")
    if has(u, PVM_WORDS) and "BOSSING" not in tags:
        tags.add("PVM")

    combat = bool(tags & {"BOSSING", "PVP", "PVM"})
    if not combat:
        if has(u, SKILLING_WORDS):
            tags.add("SKILLING")
        if has(u, PEACEFUL_WORDS) or (tempo is not None and tempo < 95 and "QUESTING" not in tags):
            tags.add("PEACEFUL")
        # Calm overworld tracks double as skilling music
        if "PEACEFUL" in tags and (tempo is None or tempo <= 110) and "QUESTING" not in tags:
            tags.add("SKILLING")
        # Upbeat overworld music with no other home: adventuring through towns, good for skilling too
        if not tags:
            tags.add("SKILLING")
    return tags


# ---------------------------------------------------------------------------
# Splitting the broad tags into playlist-sized genres (an in-game playlist holds 100 tracks)

SEA_WORDS = [
    "ocean", "sea ", "seas", "island", "isle", "port ", "port,", "coast", "beach", "dock", "harbour",
    "shipyard", "atoll", "cove", "conch", "brimhaven", "pandemonium", "barracuda", "fishing platform",
    "piscatoris", "crash island", "lighthouse", "mos le",
]
RAID_WORDS = [
    "theatre of blood", "chambers of xeric", "tombs of amascut", "ver sinhaza", "nex", "great olm", "verzik",
]


def tempo_of(bpm):
    return float(bpm) if re.match(r"^[\d.]+$", bpm or "") else None


def split(tags, unlock, bpm):
    """Maps a track's broad tags to the playlist-sized genres the plugin offers."""
    u = unlock.lower()
    tempo = tempo_of(bpm)
    genres = set()

    if "PEACEFUL" in tags or "SKILLING" in tags:
        if has(u, SEA_WORDS):
            genres.add("SEAS_AND_SAILING")
        elif "PEACEFUL" not in tags:
            genres.add("SKILLING_HOTSPOTS")  # guilds, mines, altars, skilling minigames
        elif tempo is not None and tempo < 100:
            genres.add("PEACEFUL_CALM")
        elif tempo is not None and tempo < 120:
            genres.add("PEACEFUL_EASYGOING")
        else:
            genres.add("PEACEFUL_LIVELY")

    if "QUESTING" in tags:
        if "BOSSING" in tags:
            genres.add("QUEST_BOSSES")
        elif "PVM" in tags or (tempo is not None and tempo >= 120):
            genres.add("QUESTING_ACTION")
        else:
            genres.add("QUESTING_STORY")

    if "BOSSING" in tags and "QUESTING" not in tags:
        genres.add("RAIDS" if has(u, RAID_WORDS) else "BOSSING")

    if "PVM" in tags and "QUESTING" not in tags:
        genres.add("PVM_DARK" if tempo is not None and tempo < 115 else "PVM_INTENSE")

    if "PVP" in tags:
        genres.add("PVP")

    return genres
