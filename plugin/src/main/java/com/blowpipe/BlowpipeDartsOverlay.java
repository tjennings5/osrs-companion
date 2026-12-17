package com.blowpipe;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.WidgetItemOverlay;
import net.runelite.client.ui.overlay.components.TextComponent;

/**
 * Writes the number of darts along the bottom of each blowpipe in the inventory, equipment and
 * bank, in the colour of the dart type.
 * The top-left corner is left alone, which is where the game draws its own charge text.
 */
class BlowpipeDartsOverlay extends WidgetItemOverlay
{
	private static final Color UNKNOWN = new Color(150, 150, 150);

	private final BlowpipeDartsPlugin plugin;
	private final BlowpipeDartsConfig config;

	@Inject
	BlowpipeDartsOverlay(BlowpipeDartsPlugin plugin, BlowpipeDartsConfig config)
	{
		this.plugin = plugin;
		this.config = config;
		showOnInventory();
		showOnEquipment();
		showOnBank();
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem item)
	{
		Blowpipe blowpipe = Blowpipe.forItem(itemId);
		if (blowpipe == null)
		{
			return;
		}

		String label;
		Color color;
		Loadout loadout = plugin.getLoadout(blowpipe);
		if (loadout == null)
		{
			if (!config.showUnknown())
			{
				return;
			}
			label = "?";
			color = UNKNOWN;
		}
		else
		{
			if (loadout.getType() == DartType.NONE && !config.showEmpty())
			{
				return;
			}
			label = loadout.getCount() == null ? "?" : formatCount(loadout.getCount());
			color = loadout.getType().color;
		}

		graphics.setFont(FontManager.getRunescapeSmallFont());
		Rectangle bounds = item.getCanvasBounds();
		TextComponent text = new TextComponent();
		text.setText(label);
		text.setColor(color);
		text.setPosition(new Point(bounds.x - 1, bounds.y + bounds.height - 1));
		text.render(graphics);
	}

	/** 937, 1.2k, 16k - rounded down so it never shows more darts than there are. */
	static String formatCount(float count)
	{
		int darts = Math.round(count);
		if (darts < 1000)
		{
			return Integer.toString(darts);
		}
		if (darts < 10000)
		{
			int tenths = darts / 100;
			return tenths % 10 == 0 ? (tenths / 10) + "k" : (tenths / 10) + "." + (tenths % 10) + "k";
		}
		return (darts / 1000) + "k";
	}
}
