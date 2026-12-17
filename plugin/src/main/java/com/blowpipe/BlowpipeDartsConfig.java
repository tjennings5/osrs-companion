package com.blowpipe;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(BlowpipeDartsConfig.GROUP)
public interface BlowpipeDartsConfig extends Config
{
	String GROUP = "blowpipedarts";

	@ConfigItem(
		keyName = "showUnknown",
		name = "Show '?' when unknown",
		description = "Draw a '?' on a blowpipe whose darts haven't been counted yet. Click Check on "
			+ "it once and the plugin keeps count from then on.",
		position = 0
	)
	default boolean showUnknown()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showEmpty",
		name = "Show 0 when empty",
		description = "Draw a grey 0 on a blowpipe that is known to have no darts in it.",
		position = 1
	)
	default boolean showEmpty()
	{
		return true;
	}
}
