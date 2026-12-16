package com.osrsplaylist;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.google.gson.Gson;
import org.junit.Test;

public class TrackInfoTest
{
	@Test
	public void loadsCreditsFromTheBundledWikiData()
	{
		TrackInfo info = new TrackInfo(new Gson());
		info.load();

		TrackInfo.Entry tlati = info.get("<col=ffffff>Call of the Tlati</col>");
		assertNotNull(tlati);
		assertEquals("Artur Baryshev", tlati.getComposer());
		assertTrue(tlati.getInstruments().contains("Ocarina"));

		assertEquals("Ian Taylor", info.get("Sea Shanty 2").getComposer());
		assertNotNull("non-ASCII names load", info.get("Rage of Ræun"));
		assertNull(info.get("Not a real track"));
	}
}
