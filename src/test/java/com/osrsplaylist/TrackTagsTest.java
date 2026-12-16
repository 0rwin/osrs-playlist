package com.osrsplaylist;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import com.google.gson.Gson;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.Test;

public class TrackTagsTest
{
	private TrackTags load(String custom)
	{
		TrackTags tags = new TrackTags(new Gson());
		tags.load(custom);
		return tags;
	}

	private static long count(TrackTags tags, Genre genre)
	{
		return tags.taggedTracks().stream().filter(t -> tags.matches(t, genre)).count();
	}

	@Test
	public void everyGenreFitsInAPlaylist()
	{
		TrackTags tags = load("");
		for (Genre genre : Genre.values())
		{
			if (genre != Genre.NONE)
			{
				long n = count(tags, genre);
				assertTrue(genre + " is empty", n > 0);
				assertTrue(genre + " has " + n + " tracks", n <= Genre.PLAYLIST_LIMIT);
			}
		}
	}

	@Test
	public void matchesIgnoringCaseAndColorTags()
	{
		TrackTags tags = load("");
		assertTrue(tags.matches("<col=ff0000>call of the tlati</col>", Genre.PEACEFUL_CALM));
		assertFalse(tags.matches("Call of the Tlati", Genre.PVP));
		assertFalse(tags.matches("Call of the Tlati", Genre.NONE));
	}

	@Test
	public void matchesIgnoringPunctuation()
	{
		TrackTags tags = load("");
		// The wiki writes "Work Work Work"; the game's name has punctuation
		assertTrue(tags.matches("Work, Work, Work", Genre.PEACEFUL_LIVELY));
		assertTrue(tags.matches("Too Many Cooks", Genre.QUESTING_STORY) || tags.matches("Too Many Cooks", Genre.QUESTING_ACTION));
	}

	@Test
	public void customTagsAcceptLooseGenreNames()
	{
		TrackTags tags = load("Harmony: pvp, Seas and Sailing\nNot a line\nAdventure : RAIDS");
		assertTrue(tags.matches("Harmony", Genre.PVP));
		assertTrue(tags.matches("Harmony", Genre.SEAS_AND_SAILING));
		assertTrue(tags.matches("Adventure", Genre.RAIDS));
	}

	@Test
	public void customTagsCannotPushAGenrePastTheLimit()
	{
		String many = IntStream.range(0, 150).mapToObj(i -> "Fake Track " + i + ": raids")
			.collect(Collectors.joining("\n"));
		TrackTags tags = load(many);
		assertEquals(Genre.PLAYLIST_LIMIT, count(tags, Genre.RAIDS));
		// Built-in raid tracks are kept ahead of custom ones
		assertTrue(tags.matches("Fire in the Deep", Genre.RAIDS));
	}
}
