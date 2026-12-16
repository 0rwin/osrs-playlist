package com.osrsplaylist;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(OsrsPlaylistConfig.GROUP)
public interface OsrsPlaylistConfig extends Config
{
	String GROUP = "osrsplaylist";

	@ConfigItem(
		keyName = "activeGenre",
		name = "Genre",
		description = "The genre of tracks to highlight in the music tab",
		position = 0
	)
	default Genre activeGenre()
	{
		return Genre.NONE;
	}

	@ConfigItem(
		keyName = "highlightTracks",
		name = "Highlight tracks",
		description = "Highlight tracks in the music tab that match the selected genre",
		position = 1
	)
	default boolean highlightTracks()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "highlightColor",
		name = "Highlight color",
		description = "Color used to highlight matching tracks",
		position = 2
	)
	default Color highlightColor()
	{
		return new Color(255, 200, 0, 70);
	}

	@ConfigItem(
		keyName = "hideOtherTracks",
		name = "Hide other tracks",
		description = "Only show tracks that match the selected genre in the music tab",
		position = 3
	)
	default boolean hideOtherTracks()
	{
		return false;
	}

	@ConfigItem(
		keyName = "leftClickAdd",
		name = "Left-click add to playlist",
		description = "Make 'Add to playlist' the left-click option on matching tracks",
		position = 4
	)
	default boolean leftClickAdd()
	{
		return true;
	}

	@ConfigItem(
		keyName = "targetPlaylist",
		name = "Target playlist",
		description = "Which in-game playlist the left-click option adds to",
		position = 5
	)
	default PlaylistSlot targetPlaylist()
	{
		return PlaylistSlot.ONE;
	}

	@ConfigItem(
		keyName = "aboutTrack",
		name = "'About track' option",
		description = "Right-click a music track to see its composer, instruments and other credits in chat (from the OSRS Wiki)",
		position = 6
	)
	default boolean aboutTrack()
	{
		return true;
	}

	@ConfigItem(
		keyName = "customTags",
		name = "Custom tags",
		description = "One track per line, e.g. 'Harmony: peaceful calm, seas and sailing'. Adds to the built-in tags; each genre holds at most 100 tracks.",
		position = 7
	)
	default String customTags()
	{
		return "";
	}
}
