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
		description = "Draw a '?' on a blowpipe whose darts haven't been seen yet. Click Check on it "
			+ "(or load darts into it) once and the plugin remembers from then on.",
		position = 0
	)
	default boolean showUnknown()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showEmpty",
		name = "Show 'Empty'",
		description = "Label a blowpipe that is known to have no darts in it.",
		position = 1
	)
	default boolean showEmpty()
	{
		return true;
	}
}
