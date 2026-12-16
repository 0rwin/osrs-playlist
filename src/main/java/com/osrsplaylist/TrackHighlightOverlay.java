package com.osrsplaylist;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Draws a colored box behind matching rows in the music tab, without changing the game's own widgets.
 */
class TrackHighlightOverlay extends Overlay
{
	private final Client client;
	private final OsrsPlaylistPlugin plugin;
	private final OsrsPlaylistConfig config;

	@Inject
	TrackHighlightOverlay(Client client, OsrsPlaylistPlugin plugin, OsrsPlaylistConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.highlightTracks() || plugin.getHighlightedRows().isEmpty())
		{
			return null;
		}

		Widget list = client.getWidget(InterfaceID.Music.SCROLLABLE);
		if (list == null || list.isHidden())
		{
			return null;
		}

		// Only draw inside the visible part of the scrolling list
		Shape oldClip = graphics.getClip();
		graphics.clip(list.getBounds());
		graphics.setColor(config.highlightColor());

		for (Widget row : plugin.getHighlightedRows())
		{
			if (!row.isHidden())
			{
				Rectangle bounds = row.getBounds();
				graphics.fill(bounds);
			}
		}

		graphics.setClip(oldClip);
		return null;
	}
}
