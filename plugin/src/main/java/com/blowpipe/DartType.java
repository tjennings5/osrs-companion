package com.blowpipe;

import java.awt.Color;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The darts a blowpipe can hold, with the short label and colour drawn on the item. */
enum DartType
{
	BRONZE("Brz", new Color(205, 127, 50)),
	IRON("Iron", new Color(170, 170, 170)),
	STEEL("Stl", new Color(225, 225, 235)),
	BLACK("Blk", new Color(120, 120, 120)),
	MITHRIL("Mith", new Color(120, 120, 255)),
	ADAMANT("Addy", new Color(60, 200, 60)),
	RUNE("Rune", new Color(60, 210, 230)),
	AMETHYST("Ame", new Color(200, 120, 240)),
	DRAGON("Dra", new Color(240, 60, 40)),
	/** Known to be empty, as opposed to never having been seen. */
	NONE("Empty", new Color(150, 150, 150));

	/** "Adamant dart", "rune darts", "Dragon dart(p++)" - the tier is all we keep. */
	private static final Pattern DART = Pattern.compile(
		"(?i)\\b(bronze|iron|steel|black|mithril|adamant|rune|amethyst|dragon) darts?\\b");

	final String label;
	final Color color;

	DartType(String label, Color color)
	{
		this.label = label;
		this.color = color;
	}

	/** The first dart named in some text (an item name or a chat message), or null. */
	static DartType find(String text)
	{
		Matcher m = DART.matcher(text);
		return m.find() ? valueOf(m.group(1).toUpperCase()) : null;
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
