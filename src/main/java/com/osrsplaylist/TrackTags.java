package com.osrsplaylist;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.util.Text;

/**
 * Maps music track names to genres, from the bundled track_tags.json plus the user's custom tags.
 * Each genre is capped at {@link Genre#PLAYLIST_LIMIT} tracks so it fits in one in-game playlist.
 */
@Slf4j
@Singleton
public class TrackTags
{
	private static final String RESOURCE = "track_tags.json";

	private final Gson gson;

	/**
	 * Built-in tracks per genre, normalized, in file order.
	 */
	private Map<Genre, List<String>> builtIn = Collections.emptyMap();
	private Map<String, Set<Genre>> tags = Collections.emptyMap();

	@Inject
	TrackTags(Gson gson)
	{
		this.gson = gson;
	}

	void load(String customTags)
	{
		if (builtIn.isEmpty())
		{
			builtIn = loadBuiltIn();
		}

		Map<Genre, List<String>> custom = parseCustom(customTags);
		Map<String, Set<Genre>> merged = new HashMap<>();

		for (Genre genre : Genre.values())
		{
			// Built-in tracks first, then custom ones, so custom tags never push out built-in ones
			Set<String> tracks = new LinkedHashSet<>(builtIn.getOrDefault(genre, Collections.emptyList()));
			tracks.addAll(custom.getOrDefault(genre, Collections.emptyList()));

			List<String> kept = new ArrayList<>(tracks);
			if (kept.size() > Genre.PLAYLIST_LIMIT)
			{
				log.warn("{} has {} tracks; only the first {} are used, dropping {}", genre, kept.size(),
					Genre.PLAYLIST_LIMIT, kept.subList(Genre.PLAYLIST_LIMIT, kept.size()));
				kept = kept.subList(0, Genre.PLAYLIST_LIMIT);
			}

			for (String track : kept)
			{
				merged.computeIfAbsent(track, k -> EnumSet.noneOf(Genre.class)).add(genre);
			}
		}
		tags = merged;
	}

	boolean matches(String trackName, Genre genre)
	{
		if (genre == Genre.NONE || trackName == null)
		{
			return false;
		}
		Set<Genre> genres = tags.get(normalize(trackName));
		return genres != null && genres.contains(genre);
	}

	/**
	 * Every tagged track name, normalized, for checking against the game's real track list.
	 */
	Set<String> taggedTracks()
	{
		return tags.keySet();
	}

	/**
	 * Lowercases a track name and drops color tags, spaces and punctuation, so small spelling
	 * differences between the wiki and the game (e.g. "Work Work Work" vs "Work, Work, Work") still match.
	 * Letters like "æ" are kept.
	 */
	static String normalize(String name)
	{
		return Text.removeTags(name).toLowerCase().replaceAll("[^\\p{L}\\p{N}]", "");
	}

	private Map<Genre, List<String>> loadBuiltIn()
	{
		Map<Genre, List<String>> result = new EnumMap<>(Genre.class);
		try (InputStream in = TrackTags.class.getResourceAsStream(RESOURCE))
		{
			if (in == null)
			{
				log.warn("Missing {}", RESOURCE);
				return result;
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8))
			{
				Map<String, List<String>> byGenre = gson.fromJson(reader,
					new TypeToken<Map<String, List<String>>>() {}.getType());
				byGenre.forEach((genreName, tracks) ->
				{
					Genre genre = parseGenre(genreName);
					if (genre == null)
					{
						log.warn("Unknown genre '{}' in {}", genreName, RESOURCE);
						return;
					}
					List<String> names = result.computeIfAbsent(genre, k -> new ArrayList<>());
					for (String track : tracks)
					{
						names.add(normalize(track));
					}
				});
			}
		}
		catch (Exception e)
		{
			log.warn("Failed to load {}", RESOURCE, e);
		}
		return result;
	}

	/**
	 * Parses lines like "Harmony: peaceful calm, seas and sailing".
	 */
	private static Map<Genre, List<String>> parseCustom(String customTags)
	{
		Map<Genre, List<String>> result = new EnumMap<>(Genre.class);
		if (customTags == null)
		{
			return result;
		}
		for (String line : customTags.split("\\R"))
		{
			int colon = line.lastIndexOf(':');
			if (colon <= 0)
			{
				continue;
			}
			String track = normalize(line.substring(0, colon));
			for (String genreName : line.substring(colon + 1).split(","))
			{
				Genre genre = parseGenre(genreName);
				if (genre != null && !track.isEmpty())
				{
					result.computeIfAbsent(genre, k -> new ArrayList<>()).add(track);
				}
			}
		}
		return result;
	}

	/**
	 * Matches a genre by enum name or display name, ignoring case, spaces and punctuation,
	 * so "PEACEFUL_CALM", "Peaceful – Calm" and "peaceful calm" all work.
	 */
	private static Genre parseGenre(String name)
	{
		String wanted = simplify(name);
		for (Genre genre : Genre.values())
		{
			if (genre != Genre.NONE
				&& (simplify(genre.name()).equals(wanted) || simplify(genre.getDisplayName()).equals(wanted)))
			{
				return genre;
			}
		}
		return null;
	}

	private static String simplify(String s)
	{
		return s.toLowerCase().replace("&", "and").replaceAll("[^a-z0-9]", "");
	}
}
