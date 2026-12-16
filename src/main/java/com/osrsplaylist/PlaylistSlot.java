package com.osrsplaylist;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PlaylistSlot
{
	ONE(1),
	TWO(2),
	THREE(3);

	private final int number;

	/**
	 * The right-click option the game shows on a music track for this playlist.
	 */
	public String menuOption()
	{
		return "Add to playlist " + number;
	}

	@Override
	public String toString()
	{
		return "Playlist " + number;
	}
}
