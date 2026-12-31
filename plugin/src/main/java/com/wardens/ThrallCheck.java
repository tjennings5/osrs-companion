package com.wardens;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.gameval.ItemID;

/**
 * Works out what is stopping the player from summoning a greater thrall. All three greater
 * thralls (ghost, skeleton, zombie) cost the same runes.
 */
final class ThrallCheck
{
	/** Value of the spellbook varbit while on the Arceuus spellbook. */
	static final int ARCEUUS_SPELLBOOK = 3;

	private static final int FIRE_PER_CAST = 10;
	private static final int BLOOD_PER_CAST = 5;
	private static final int COSMIC_PER_CAST = 1;

	// Combination runes count as each of the runes they are made from.
	private static final Set<Integer> FIRE = runes(ItemID.FIRERUNE, ItemID.LAVARUNE,
		ItemID.STEAMRUNE, ItemID.SMOKERUNE, ItemID.SUNFIRERUNE);
	private static final Set<Integer> BLOOD = runes(ItemID.BLOODRUNE);
	private static final Set<Integer> COSMIC = runes(ItemID.COSMICRUNE, ItemID.AETHERRUNE);

	private ThrallCheck()
	{
	}

	/**
	 * @param spellbook value of the spellbook varbit
	 * @param hasBook whether the Book of the Dead is carried or worn
	 * @param carriedRunes quantity of each rune the player can cast with, by item id
	 * @param casts how many casts there should be runes for
	 * @return one line per problem, empty if thralls are ready
	 */
	static List<String> findProblems(int spellbook, boolean hasBook, Map<Integer, Integer> carriedRunes,
		int casts)
	{
		List<String> problems = new ArrayList<>();
		if (spellbook != ARCEUUS_SPELLBOOK)
		{
			problems.add("Not on the Arceuus spellbook");
		}

		List<String> missingRunes = new ArrayList<>();
		if (count(carriedRunes, FIRE) < FIRE_PER_CAST * casts)
		{
			missingRunes.add("fire");
		}
		if (count(carriedRunes, BLOOD) < BLOOD_PER_CAST * casts)
		{
			missingRunes.add("blood");
		}
		if (count(carriedRunes, COSMIC) < COSMIC_PER_CAST * casts)
		{
			missingRunes.add("cosmic");
		}
		if (!missingRunes.isEmpty())
		{
			problems.add("Not enough runes: " + String.join(", ", missingRunes));
		}

		if (!hasBook)
		{
			problems.add("No Book of the Dead");
		}
		return problems;
	}

	private static int count(Map<Integer, Integer> carriedRunes, Set<Integer> accepted)
	{
		int total = 0;
		for (int id : accepted)
		{
			total += carriedRunes.getOrDefault(id, 0);
		}
		return total;
	}

	private static Set<Integer> runes(Integer... ids)
	{
		return Collections.unmodifiableSet(new HashSet<>(Arrays.asList(ids)));
	}
}
