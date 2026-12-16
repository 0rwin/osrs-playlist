package com.osrsplaylist;

import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.PostMenuSort;
import net.runelite.api.events.ScriptCallbackEvent;
import net.runelite.api.gameval.DBTableID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetUtil;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "OSRS Playlist",
	description = "Tags music tracks by genre to make building playlists easier",
	tags = {"music", "playlist", "songs", "genre"}
)
public class OsrsPlaylistPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private OsrsPlaylistConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private TrackHighlightOverlay overlay;

	@Inject
	private TrackTags trackTags;

	@Inject
	private TrackInfo trackInfo;

	@Inject
	private ChatMessageManager chatMessageManager;

	/**
	 * Rows in the music tab that match the selected genre. Rebuilt each game tick.
	 */
	@Getter
	private List<Widget> highlightedRows = Collections.emptyList();

	private static final String ABOUT_OPTION = "About track";

	private boolean checkedTrackNames;

	@Override
	protected void startUp()
	{
		trackTags.load(config.customTags());
		trackInfo.load();
		overlayManager.add(overlay);
		checkedTrackNames = false;
		clientThread.invokeLater(this::redrawMusicList);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		highlightedRows = Collections.emptyList();
		clientThread.invokeLater(this::redrawMusicList);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!OsrsPlaylistConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		if ("customTags".equals(event.getKey()))
		{
			trackTags.load(config.customTags());
			checkedTrackNames = false;
		}
		clientThread.invokeLater(() ->
		{
			redrawMusicList();
			updateHighlightedRows();
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN && !checkedTrackNames)
		{
			checkedTrackNames = true;
			warnAboutUnknownTracks();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		updateHighlightedRows();
	}

	/**
	 * The game asks this hook, once per track, whether to show it in the music list.
	 * It runs after RuneLite's Music plugin (lower priority) and only ever hides tracks,
	 * so that plugin's search and locked/unlocked filter keep working.
	 */
	@Subscribe(priority = -1)
	public void onScriptCallbackEvent(ScriptCallbackEvent event)
	{
		if (!"musicTrackFilter".equals(event.getEventName())
			|| !config.hideOtherTracks()
			|| config.activeGenre() == Genre.NONE)
		{
			return;
		}

		int[] stack = client.getIntStack();
		int size = client.getIntStackSize();
		int dbRow = stack[size - 2];
		Object[] name = client.getDBTableField(dbRow, DBTableID.Music.COL_DISPLAYNAME, 0);
		if (name.length > 0 && !trackTags.matches((String) name[0], config.activeGenre()))
		{
			stack[size - 3] = 0; // hide
		}
	}

	/**
	 * Moves the game's own "Add to playlist N" option to the left-click spot for matching tracks.
	 * No new menu entries are created; tracks already in the playlist don't have the option.
	 */
	@Subscribe
	public void onPostMenuSort(PostMenuSort event)
	{
		if (!config.leftClickAdd() || config.activeGenre() == Genre.NONE || client.isMenuOpen())
		{
			return;
		}

		Menu menu = client.getMenu();
		MenuEntry[] entries = menu.getMenuEntries();
		String wanted = config.targetPlaylist().menuOption();

		for (int i = 0; i < entries.length - 1; i++)
		{
			MenuEntry entry = entries[i];
			if (WidgetUtil.componentToInterface(entry.getParam1()) == InterfaceID.MUSIC
				&& wanted.equalsIgnoreCase(Text.removeTags(entry.getOption()).trim())
				&& trackTags.matches(entry.getTarget(), config.activeGenre()))
			{
				// The last entry is the left-click option
				entries[i] = entries[entries.length - 1];
				entries[entries.length - 1] = entry;
				menu.setMenuEntries(entries);
				return;
			}
		}
	}

	/**
	 * Adds a client-side "About track" option to music tracks. It only prints credits to the chat;
	 * nothing is sent to the game server.
	 */
	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		MenuEntry added = event.getMenuEntry();
		if (!config.aboutTrack() || WidgetUtil.componentToInterface(added.getParam1()) != InterfaceID.MUSIC)
		{
			return;
		}

		String target = added.getTarget();
		TrackInfo.Entry info = trackInfo.get(target);
		if (info == null)
		{
			return;
		}

		// A track has several options; add ours only once per menu
		for (MenuEntry entry : client.getMenu().getMenuEntries())
		{
			if (ABOUT_OPTION.equals(entry.getOption()) && target.equals(entry.getTarget()))
			{
				return;
			}
		}

		String name = Text.removeTags(target);
		client.getMenu().createMenuEntry(1) // just above "Cancel", never the left-click option
			.setOption(ABOUT_OPTION)
			.setTarget(target)
			.setType(MenuAction.RUNELITE)
			.onClick(e -> showAbout(name, info));
	}

	private void showAbout(String name, TrackInfo.Entry info)
	{
		ChatMessageBuilder credits = new ChatMessageBuilder()
			.append(ChatColorType.HIGHLIGHT).append(name)
			.append(ChatColorType.NORMAL).append(" - composed by ")
			.append(ChatColorType.HIGHLIGHT).append(orUnknown(info.getComposer()))
			.append(ChatColorType.NORMAL);
		if (info.getAlbum() != null)
		{
			credits.append(", from " + info.getAlbum());
		}
		if (info.getRelease() != null)
		{
			credits.append(" (released " + info.getRelease() + ")");
		}
		sendChat(credits.append(".").build());

		sendChat(new ChatMessageBuilder()
			.append(ChatColorType.NORMAL).append("Instruments: ")
			.append(ChatColorType.HIGHLIGHT)
			.append(info.getInstruments() != null ? info.getInstruments() : "not yet listed on the OSRS Wiki")
			.build());

		StringBuilder details = new StringBuilder();
		if (info.getHint() != null)
		{
			details.append(info.getHint()).append(' ');
		}
		if (info.getTempo() != null)
		{
			details.append("Tempo ").append(info.getTempo()).append(". ");
		}
		if (info.getDuration() != null)
		{
			details.append("Length ").append(info.getDuration()).append(". ");
		}
		sendChat(new ChatMessageBuilder()
			.append(ChatColorType.NORMAL).append(details.toString())
			.append("Source: OSRS Wiki.")
			.build());
	}

	private void sendChat(String message)
	{
		chatMessageManager.queue(QueuedMessage.builder()
			.type(ChatMessageType.GAMEMESSAGE)
			.runeLiteFormattedMessage(message)
			.build());
	}

	private static String orUnknown(String value)
	{
		return value != null ? value : "an unknown composer";
	}

	private void updateHighlightedRows()
	{
		Genre genre = config.activeGenre();
		Widget list = client.getWidget(InterfaceID.Music.SCROLLABLE);
		if (!config.highlightTracks() || genre == Genre.NONE || list == null || list.isHidden())
		{
			highlightedRows = Collections.emptyList();
			return;
		}

		Widget root = client.getWidget(InterfaceID.Music.UNIVERSE);
		List<Widget> rows = new ArrayList<>();
		collectMatchingRows(root, genre, rows);
		if (rows.size() != highlightedRows.size())
		{
			log.debug("Found {} matching rows for {}", rows.size(), genre);
		}
		highlightedRows = rows;
	}

	private void collectMatchingRows(Widget widget, Genre genre, List<Widget> into)
	{
		if (widget == null || widget.isHidden())
		{
			return;
		}
		if (trackTags.matches(widget.getText(), genre) || trackTags.matches(widget.getName(), genre))
		{
			into.add(widget);
		}
		for (Widget[] children : childGroups(widget))
		{
			if (children != null)
			{
				for (Widget child : children)
				{
					collectMatchingRows(child, genre, into);
				}
			}
		}
	}

	private static Widget[][] childGroups(Widget widget)
	{
		return new Widget[][]{widget.getStaticChildren(), widget.getDynamicChildren(), widget.getNestedChildren()};
	}

	/**
	 * Re-runs the music tab's own list-building script so filter changes show up immediately.
	 */
	private void redrawMusicList()
	{
		Widget inner = client.getWidget(InterfaceID.Music.INNER);
		if (inner != null && inner.getOnVarTransmitListener() != null)
		{
			client.runScript(inner.getOnVarTransmitListener());
		}
	}

	/**
	 * Logs any tagged track name that doesn't match a real track, to catch typos in the tag data.
	 */
	private void warnAboutUnknownTracks()
	{
		Set<String> realNames = new HashSet<>();
		for (int row : client.getDBTableRows(DBTableID.Music.ID))
		{
			Object[] name = client.getDBTableField(row, DBTableID.Music.COL_DISPLAYNAME, 0);
			if (name.length > 0)
			{
				realNames.add(TrackTags.normalize((String) name[0]));
			}
		}

		for (String tagged : trackTags.taggedTracks())
		{
			if (!realNames.contains(tagged))
			{
				log.warn("Tagged track '{}' doesn't match any music track", tagged);
			}
		}
		log.debug("Checked {} tagged tracks against {} music tracks", trackTags.taggedTracks().size(), realNames.size());
	}

	@Provides
	OsrsPlaylistConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(OsrsPlaylistConfig.class);
	}
}
