package com.blowpipe;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.gameval.ItemID;

/**
 * Every blowpipe that holds darts. Each one has a "loaded" item and an "empty" item; the game
 * swaps between them as darts go in and out. The toxic blowpipe and its ornament version share a
 * single entry, since you only ever own one of them.
 */
enum Blowpipe
{
	TOXIC(new int[]{ItemID.TOXIC_BLOWPIPE, ItemID.TOXIC_BLOWPIPE_ORNAMENT},
		ItemID.TOXIC_BLOWPIPE_LOADED, ItemID.TOXIC_BLOWPIPE_LOADED_ORNAMENT),
	DRYGORE(new int[]{ItemID.DRYGORE_BLOWPIPE}, ItemID.DRYGORE_BLOWPIPE_LOADED),
	CAMPHOR(new int[]{ItemID.CAMPHOR_BLOWPIPE_EMPTY}, ItemID.CAMPHOR_BLOWPIPE),
	IRONWOOD(new int[]{ItemID.IRONWOOD_BLOWPIPE_EMPTY}, ItemID.IRONWOOD_BLOWPIPE),
	ROSEWOOD(new int[]{ItemID.ROSEWOOD_BLOWPIPE_EMPTY}, ItemID.ROSEWOOD_BLOWPIPE);

	private static final Map<Integer, Blowpipe> BY_ID = new HashMap<>();
	private static final Map<Integer, Blowpipe> EMPTY_BY_ID = new HashMap<>();

	static
	{
		for (Blowpipe b : values())
		{
			for (int id : b.emptyIds)
			{
				BY_ID.put(id, b);
				EMPTY_BY_ID.put(id, b);
			}
			for (int id : b.loadedIds)
			{
				BY_ID.put(id, b);
			}
		}
	}

	private final int[] emptyIds;
	private final int[] loadedIds;

	Blowpipe(int[] emptyIds, int... loadedIds)
	{
		this.emptyIds = emptyIds;
		this.loadedIds = loadedIds;
	}

	/** The blowpipe this item is, loaded or empty, or null if it isn't one. */
	static Blowpipe forItem(int itemId)
	{
		return BY_ID.get(itemId);
	}

	/** The blowpipe this item is if it's the empty (no darts) version, otherwise null. */
	static Blowpipe forEmptyItem(int itemId)
	{
		return EMPTY_BY_ID.get(itemId);
	}

	String typeKey()
	{
		return "dart_" + name().toLowerCase();
	}

	String countKey()
	{
		return "count_" + name().toLowerCase();
	}
}
