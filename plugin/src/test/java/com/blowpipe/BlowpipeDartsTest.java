package com.blowpipe;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class BlowpipeDartsTest
{
	@Test
	public void readsToxicCheckMessage()
	{
		Loadout l = DartType.findWithCount("Darts: Adamant dart x 16,383. Scales: 16,383 (100.0%).");
		assertEquals(DartType.ADAMANT, l.getType());
		assertEquals(16383f, l.getCount(), 0);
		assertNull(DartType.findWithCount("Darts: None. Scales: 99 (0.6%)."));
	}

	@Test
	public void readsCountBeforeName()
	{
		Loadout l = DartType.findWithCount("Your blowpipe contains 1,234 rune darts.");
		assertEquals(DartType.RUNE, l.getType());
		assertEquals(1234f, l.getCount(), 0);
	}

	@Test
	public void findsDartInItemName()
	{
		assertEquals(DartType.DRAGON, DartType.find("Dragon dart(p++)"));
		assertEquals(DartType.AMETHYST, DartType.find("Amethyst dart"));
		assertNull(DartType.find("Toxic blowpipe"));
	}

	@Test
	public void abbreviatesCounts()
	{
		assertEquals("0", BlowpipeDartsOverlay.formatCount(0));
		assertEquals("937", BlowpipeDartsOverlay.formatCount(936.7f));
		assertEquals("1k", BlowpipeDartsOverlay.formatCount(1049));
		assertEquals("1.2k", BlowpipeDartsOverlay.formatCount(1299));
		assertEquals("9.9k", BlowpipeDartsOverlay.formatCount(9999));
		assertEquals("16k", BlowpipeDartsOverlay.formatCount(16383));
	}
}
