package com.osrsplaylist;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Genres offered in the config. Each holds at most {@link #PLAYLIST_LIMIT} tracks so a whole
 * genre fits in one in-game playlist. Names must match the keys in track_tags.json.
 */
@Getter
@RequiredArgsConstructor
public enum Genre
{
	NONE("None"),
	PEACEFUL_CALM("Peaceful – Calm"),
	PEACEFUL_EASYGOING("Peaceful – Easygoing"),
	PEACEFUL_LIVELY("Peaceful – Lively"),
	SKILLING_HOTSPOTS("Skilling – Hotspots"),
	SEAS_AND_SAILING("Seas & Sailing"),
	QUESTING_STORY("Questing – Story"),
	QUESTING_ACTION("Questing – Action"),
	QUEST_BOSSES("Questing – Bosses"),
	PVM_DARK("PvM – Dark"),
	PVM_INTENSE("PvM – Intense"),
	BOSSING("Bossing"),
	RAIDS("Raids"),
	PVP("PvP");

	/**
	 * The most tracks an in-game playlist can hold.
	 */
	public static final int PLAYLIST_LIMIT = 100;

	private final String displayName;

	@Override
	public String toString()
	{
		return displayName;
	}
}
