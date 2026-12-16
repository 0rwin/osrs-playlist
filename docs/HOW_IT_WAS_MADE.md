# How this plugin was made

This plugin was built by me, [0rwin](https://github.com/0rwin), working with [Claude Code](https://claude.com/claude-code), Anthropic's AI coding assistant. Claude Code wrote nearly all of the code and data scripts. I came up with the idea, made the design decisions, tested everything in the game, and decided what was good enough to keep. This page describes that process honestly, including what the AI could and couldn't do.

## The idea

OSRS has nearly 900 music tracks. The music player lets you build three playlists of up to 100 tracks each, but it lists every track alphabetically and tells you nothing about what a track sounds like. To make a "chill skilling" playlist, you'd have to already know which tracks are chill. I wanted a plugin that knows the genres for you, from peaceful and skilling to PvM, bossing, questing and PvP, and makes building a playlist quick.

I also wanted to give the composers credit. Most players never learn who wrote the music they've heard for thousands of hours.

## How the work was split

**What I did**
- Came up with the idea and the genres I wanted.
- Made the design decisions: highlighting tracks, a left-click "Add to playlist", no genre larger than one playlist (100 tracks), the "About track" credits, and the harp icon.
- Pointed Claude at the right sources, such as the OSRS Wiki music list and recent areas like Varlamore and the Auburn Valley.
- Ran the plugin in the game, reported what worked and what didn't, and judged whether the genres felt right.

**What Claude Code did**
- Set up the project from RuneLite's plugin template and wrote the Java code: highlighting, hiding, the menu changes, the chat messages and the tests.
- Read RuneLite's own Music plugin to find a safe way to work with the music tab.
- Checked each feature against RuneLite's Plugin Hub rules.
- Wrote the Python scripts that pull track data from the OSRS Wiki, and classified all 868 tracks.

## Staying within the rules

My first idea was a plugin that switches your music automatically when you start a new activity. Claude pointed out that playing a track means clicking it in the music tab, which sends an action to Jagex's server. A plugin that does that for you is automating gameplay, which RuneLite's rules forbid. So the plugin never acts for you:

- **Left-click add** only reorders the game's own "Add to playlist" option. You still click every track yourself.
- **About track** is a client-side menu option. It prints a chat message and never contacts the game server.
- **No internet:** all track data is bundled with the plugin, so it doesn't contact the wiki or anything else while you play.

## How the genres were decided

**Nobody listened to the tracks.** An AI can't hear audio, and I didn't listen to all 868 tracks either. The genres are educated guesses from data:

1. **Unlock location and context.** The OSRS Wiki records where and how every track unlocks. A track that unlocks during a boss fight is boss music, one from a Wilderness area is PvP music, and one from a quiet forest is peaceful. This was the main signal, and it was my suggestion.
2. **Tempo.** The wiki lists the BPM of almost every track. It's used to split the big groups into calm, easygoing and lively.
3. **A first pass by script, then a full review.** A script (`tools/classify_rules.py`) sorted tracks by keywords in their unlock text. Claude then read through every track's result and wrote 440 hand corrections (`tools/overrides.txt`), using knowledge of the areas and content. For example: Wintertodt, Tempoross and Zalcano are skilling content even though they're "bosses", the Gnome Stronghold is peaceful even though it's called a stronghold, and the new Sailing oceans are peaceful skilling music.
4. **Splitting to fit a playlist.** Peaceful and Skilling each had about 300 tracks, too many for one playlist. At my request every genre was split until none had more than 100, and the generator refuses to produce a genre over the limit.

So some genres will be wrong. A slow track can still be tense, and a few judgement calls will differ from yours. Corrections are welcome.

## Where the "About track" details come from

Every track's page on the OSRS Wiki has an infobox listing its composer, its instruments, album, release date, unlock hint, tempo and length. `tools/generate_info.py` downloads those 868 infoboxes, 50 at a time, and bundles them with the plugin. The instrument names are the MIDI instruments the track was written with ("Ocarina", "String Ensemble 2", "Standard Drum Kit"), which is why some look technical. A few new tracks have no instrument list on the wiki yet, and the plugin says so rather than guessing.

## Testing

Claude Code wrote automated tests for the parts it could check without the game. For example, every genre must stay at 100 tracks or fewer, and the credits must load correctly, including names like "Rage of Ræun". It never logged into the game or controlled it. RuneLite's guidelines forbid automating game input, and only a human can confirm a plugin works in the game, so I tested every feature myself in RuneLite's development client.

The first version's highlighting didn't work at all in the game: it looked for track rows in the wrong place. Claude added logging to show how the music tab is built, fixed it, and I confirmed the fix in the game. That loop of AI writing, me testing and reporting, and AI fixing is how the whole plugin came together.

## Repository guide

| Path | What it is |
|---|---|
| `src/main/java/com/osrsplaylist/` | The plugin |
| `src/main/resources/com/osrsplaylist/track_tags.json` | Generated genre lists |
| `src/main/resources/com/osrsplaylist/track_info.json` | Generated credits from the OSRS Wiki |
| `tools/classify_rules.py` | Rules for the first-pass genres and the split into playlist-sized genres |
| `tools/overrides.txt` | Hand corrections, the easiest file to edit |
| `tools/generate_tags.py`, `tools/generate_info.py` | Rebuild the two data files from the wiki |
| `AGENTS.md` | RuneLite's guidelines for AI coding assistants, which Claude Code followed |
