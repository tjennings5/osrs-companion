package com.wardens;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ThrallCheckTest
{
	private static final int ARCEUUS = ThrallCheck.ARCEUUS_SPELLBOOK;

	private static Map<Integer, Integer> runes(int... idsAndCounts)
	{
		Map<Integer, Integer> runes = new HashMap<>();
		for (int i = 0; i < idsAndCounts.length; i += 2)
		{
			runes.put(idsAndCounts[i], idsAndCounts[i + 1]);
		}
		return runes;
	}

	@Test
	public void readyWithExactlyOneCast()
	{
		assertEquals(Collections.emptyList(), ThrallCheck.findProblems(ARCEUUS, true,
			runes(ItemID.FIRERUNE, 10, ItemID.BLOODRUNE, 5, ItemID.COSMICRUNE, 1), 1));
	}

	@Test
	public void combinationRunesCount()
	{
		assertEquals(Collections.emptyList(), ThrallCheck.findProblems(ARCEUUS, true,
			runes(ItemID.LAVARUNE, 6, ItemID.SUNFIRERUNE, 4, ItemID.BLOODRUNE, 5, ItemID.AETHERRUNE, 1), 1));
	}

	@Test
	public void wrongSpellbookIsReported()
	{
		assertEquals(Collections.singletonList("Not on the Arceuus spellbook"),
			ThrallCheck.findProblems(1, true,
				runes(ItemID.FIRERUNE, 10, ItemID.BLOODRUNE, 5, ItemID.COSMICRUNE, 1), 1));
	}

	@Test
	public void onlyRunesThatAreShortAreNamed()
	{
		assertEquals(Collections.singletonList("Not enough runes: fire, cosmic"),
			ThrallCheck.findProblems(ARCEUUS, true,
				runes(ItemID.FIRERUNE, 9, ItemID.BLOODRUNE, 5), 1));
	}

	@Test
	public void requirementScalesWithCasts()
	{
		Map<Integer, Integer> runes = runes(ItemID.FIRERUNE, 100, ItemID.BLOODRUNE, 49, ItemID.COSMICRUNE, 10);
		assertEquals(Collections.emptyList(), ThrallCheck.findProblems(ARCEUUS, true, runes, 9));
		assertEquals(Collections.singletonList("Not enough runes: blood"),
			ThrallCheck.findProblems(ARCEUUS, true, runes, 10));
	}

	@Test
	public void everythingMissingIsAllReported()
	{
		assertEquals(Arrays.asList("Not on the Arceuus spellbook",
			"Not enough runes: fire, blood, cosmic", "No Book of the Dead"),
			ThrallCheck.findProblems(0, false, Collections.emptyMap(), 1));
	}
}
