# OSRS Playlist

A RuneLite plugin that sorts Old School RuneScape's music into genres, so building the in-game playlists is easy, and that credits the people who made each track.

## Why it exists

OSRS has nearly 900 music tracks, and the music player lists them alphabetically. If you want a playlist of calm skilling music or intense boss themes, you have to know what every track sounds like or scroll through hundreds of names. This plugin does the sorting for you.

## Features

- **Genres:** choose a genre in the plugin settings and matching tracks are highlighted in the music tab.
- **Hide other tracks:** optionally show only the tracks in the chosen genre.
- **Left-click "Add to playlist":** on highlighted tracks, the game's own "Add to playlist 1/2/3" option becomes the left-click option, so you can build a playlist with one click per track. The plugin never clicks for you and never adds new server actions; it only reorders an option the game already shows.
- **"About track":** right-click any track to see who composed it, which instruments it uses, its album, release date, unlock hint, tempo and length in your chat box. The details come from the [OSRS Wiki](https://oldschool.runescape.wiki/w/Music). Nothing is sent to any server.
- **Custom tags:** add your own, one per line, such as `Harmony: peaceful calm, seas and sailing`.

### Genres

An in-game playlist holds 100 tracks, so no genre has more than 100.

| Genre | What's in it |
|---|---|
| Peaceful – Calm | Slow overworld music: forests, Varlamore, the Auburn Valley |
| Peaceful – Easygoing | Mid-tempo towns and countryside |
| Peaceful – Lively | Upbeat overworld music: jungles, desert, festive towns |
| Skilling – Hotspots | Guilds, mines, runecrafting altars, skilling minigames |
| Seas & Sailing | Oceans, ports, islands and coasts |
| Questing – Story | Cutscenes and slower quest music |
| Questing – Action | Quest fights and fast quest music |
| Questing – Bosses | Quest boss fights |
| PvM – Dark | Slow, atmospheric dungeons |
| PvM – Intense | Fast combat areas, Slayer dungeons, combat minigames |
| Bossing | Boss fights outside quests and raids |
| Raids | Chambers of Xeric, Theatre of Blood, Tombs of Amascut, Nex |
| PvP | The Wilderness and PvP minigames |

Holiday tracks, random-event tracks and organ music aren't in any genre.

## How tracks are classified

Nobody listened to all 868 tracks to sort them. Each track's genre comes from **where it unlocks and what you're doing there** (a boss room, a quest cutscene, a fishing spot, the open sea), plus its **tempo** from the OSRS Wiki. A script made a first pass, and every track was then reviewed by hand. That's explained in [How this plugin was made](docs/HOW_IT_WAS_MADE.md).

Some calls are judgement calls. If a track feels like it's in the wrong genre, open an issue, or change it in [`tools/overrides.txt`](tools/overrides.txt) and send a pull request.

## Credits

- **Composers:** OSRS music was written by many composers over more than twenty years, including Ian Taylor, Adam Bond, Julian Surma, Ashleigh Bridges, Artur Baryshev, Grace Docksey, James Downie and others. "About track" names the composer of each track.
- **Data:** track details, instruments, composers and tempos come from the [Old School RuneScape Wiki](https://oldschool.runescape.wiki/), used under [CC BY-NC-SA 3.0](https://creativecommons.org/licenses/by-nc-sa/3.0/).
- **Icon:** the harp from the game's music tab. Old School RuneScape and its assets belong to Jagex Ltd.
- **Built with:** [Claude Code](https://claude.com/claude-code). See [How this plugin was made](docs/HOW_IT_WAS_MADE.md).

## Development

You need JDK 11 or newer.

```
./gradlew build    # compile and run the tests
./gradlew run      # start a RuneLite development client with the plugin
```

Logging into the development client with a Jagex account needs a one-time setup: see [Using Jagex Accounts](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).

To refresh the bundled data after new music is released (needs Python 3):

```
python tools/generate_tags.py   # genres  -> src/main/resources/com/osrsplaylist/track_tags.json
python tools/generate_info.py   # credits -> src/main/resources/com/osrsplaylist/track_info.json
```

`generate_tags.py` stops with an error if a genre goes over 100 tracks. New tracks get genres from the rules in `tools/classify_rules.py`; check them and add corrections to `tools/overrides.txt`.

## License

BSD 2-Clause. See [LICENSE](LICENSE).
