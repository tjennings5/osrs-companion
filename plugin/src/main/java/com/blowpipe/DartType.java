package com.blowpipe;

import java.awt.Color;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The darts a blowpipe can hold, and the colour their count is drawn in. */
enum DartType
{
	BRONZE(new Color(205, 127, 50)),
	IRON(new Color(170, 170, 170)),
	STEEL(new Color(225, 225, 235)),
	BLACK(new Color(110, 110, 110)),
	MITHRIL(new Color(120, 120, 255)),
	ADAMANT(new Color(60, 200, 60)),
	RUNE(new Color(60, 210, 230)),
	AMETHYST(new Color(200, 120, 240)),
	DRAGON(new Color(240, 60, 40)),
	/** Known to be empty, as opposed to never having been seen. */
	NONE(new Color(150, 150, 150));

	private static final String TIERS = "(bronze|iron|steel|black|mithril|adamant|rune|amethyst|dragon)";

	/** "Adamant dart", "rune darts", "Dragon dart(p++)" - the tier is all we keep. */
	private static final Pattern DART = Pattern.compile("(?i)\\b" + TIERS + " darts?\\b");

	/** "Adamant dart x 1,234" (toxic blowpipe Check) or "1,234 adamant darts" / "1,234 x adamant dart". */
	private static final Pattern DART_WITH_COUNT = Pattern.compile(
		"(?i)\\b" + TIERS + " darts?\\s*x\\s*([\\d,]+)|\\b([\\d,]+)\\s*(?:x\\s*)?" + TIERS + " darts?\\b");

	final Color color;

	DartType(Color color)
	{
		this.color = color;
	}

	/** The first dart named in some text (an item name or a chat message), or null. */
	static DartType find(String text)
	{
		Matcher m = DART.matcher(text);
		return m.find() ? valueOf(m.group(1).toUpperCase()) : null;
	}

	/** A dart and how many of them, from a chat message, or null if it doesn't give both. */
	static Loadout findWithCount(String text)
	{
		Matcher m = DART_WITH_COUNT.matcher(text);
		if (!m.find())
		{
			return null;
		}
		String tier = m.group(1) != null ? m.group(1) : m.group(4);
		String count = m.group(1) != null ? m.group(2) : m.group(3);
		return new Loadout(valueOf(tier.toUpperCase()), Float.parseFloat(count.replace(",", "")));
	}

	static DartType fromConfig(String value)
	{
		if (value == null)
		{
			return null;
		}
		try
		{
			return valueOf(value);
		}
		catch (IllegalArgumentException e)
		{
			return null;
		}
	}
}
