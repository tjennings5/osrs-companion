package com.maggotking;

import java.awt.Color;
import java.awt.image.BufferedImage;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.ui.overlay.infobox.InfoBox;

/** An icon showing the protection prayer the player had on most recently. */
class LastPrayerInfoBox extends InfoBox
{
	private final String prayerName;

	LastPrayerInfoBox(BufferedImage image, Plugin plugin, String prayerName)
	{
		super(image, plugin);
		this.prayerName = prayerName;
		setTooltip("Last protection prayer: " + prayerName);
	}

	@Override
	public String getText()
	{
		return null;
	}

	@Override
	public Color getTextColor()
	{
		return Color.WHITE;
	}

	@Override
	public String getName()
	{
		return super.getName() + prayerName;
	}
}
