package com.maggotking;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup(MaggotKingHelperConfig.GROUP)
public interface MaggotKingHelperConfig extends Config
{
	String GROUP = "maggotkinghelper";

	@ConfigItem(
		keyName = "showLastPrayer",
		name = "Show last protection prayer",
		description = "Show an icon for whichever of Protect from Magic or Protect from Missiles "
			+ "you had on most recently, so you know which one to turn back on after a screech. "
			+ "Clears when the Maggot King dies.",
		position = 0
	)
	default boolean showLastPrayer()
	{
		return true;
	}

	@ConfigItem(
		keyName = "highlightShadows",
		name = "Highlight falling shadows",
		description = "Mark the tile under each falling carrion's shadow until it lands.",
		position = 1
	)
	default boolean highlightShadows()
	{
		return true;
	}

	@ConfigItem(
		keyName = "shadowArea",
		name = "Shadow highlight size",
		description = "1 marks only the shadow's tile. 3 also marks the tiles around it.",
		position = 2
	)
	@Range(min = 1, max = 3)
	default int shadowArea()
	{
		return 1;
	}

	@Alpha
	@ConfigItem(
		keyName = "shadowColor",
		name = "Shadow colour",
		description = "Outline colour of a tile a carrion is about to land on.",
		position = 3
	)
	default Color shadowColor()
	{
		return new Color(255, 0, 0);
	}

	@ConfigItem(
		keyName = "fillOpacity",
		name = "Fill opacity",
		description = "How solid the inside of the tile is, from 0 (outline only) to 255.",
		position = 4
	)
	@Range(min = 0, max = 255)
	default int fillOpacity()
	{
		return 60;
	}

	@ConfigItem(
		keyName = "logGraphicIds",
		name = "Log graphic ids",
		description = "Write each new graphic id seen during the fight to the RuneLite log. "
			+ "Used to find the right id if shadows are not being highlighted.",
		position = 5
	)
	default boolean logGraphicIds()
	{
		return false;
	}
}
