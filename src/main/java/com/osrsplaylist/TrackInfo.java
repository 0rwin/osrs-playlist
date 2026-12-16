package com.osrsplaylist;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

/**
 * Composer, instruments and other credits for each music track, from the bundled track_info.json
 * (generated from the OSRS Wiki by tools/generate_info.py).
 */
@Slf4j
@Singleton
public class TrackInfo
{
	private static final String RESOURCE = "track_info.json";

	@Data
	static class Entry
	{
		private String composer;
		private String instruments;
		private String album;
		private String release;
		private String hint;
		private String duration;
		private String tempo;
	}

	private final Gson gson;
	private Map<String, Entry> entries = Collections.emptyMap();

	@Inject
	TrackInfo(Gson gson)
	{
		this.gson = gson;
	}

	void load()
	{
		if (!entries.isEmpty())
		{
			return;
		}
		try (InputStream in = TrackInfo.class.getResourceAsStream(RESOURCE))
		{
			if (in == null)
			{
				log.warn("Missing {}", RESOURCE);
				return;
			}
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8))
			{
				Map<String, Entry> byName = gson.fromJson(reader, new TypeToken<Map<String, Entry>>() {}.getType());
				Map<String, Entry> normalized = new HashMap<>();
				byName.forEach((name, entry) -> normalized.put(TrackTags.normalize(name), entry));
				entries = normalized;
			}
		}
		catch (Exception e)
		{
			log.warn("Failed to load {}", RESOURCE, e);
		}
	}

	@Nullable
	Entry get(String trackName)
	{
		return trackName == null ? null : entries.get(TrackTags.normalize(trackName));
	}
}
