package com.maggotking;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GraphicsObject;
import net.runelite.api.Perspective;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/**
 * Outlines the tile under every falling carrion's shadow.
 *
 * <p>Reads the live graphics list each frame instead of tracking spawns, so a tile disappears the
 * moment the game removes the shadow and nothing can be left behind.
 */
class MaggotKingShadowOverlay extends Overlay
{
	private final Client client;
	private final MaggotKingHelperConfig config;
	private final MaggotKingHelperPlugin plugin;

	@Inject
	MaggotKingShadowOverlay(Client client, MaggotKingHelperConfig config, MaggotKingHelperPlugin plugin)
	{
		this.client = client;
		this.config = config;
		this.plugin = plugin;
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPosition(OverlayPosition.DYNAMIC);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.highlightShadows() || !plugin.isInFight())
		{
			return null;
		}

		WorldView worldView = client.getTopLevelWorldView();
		if (worldView == null)
		{
			return null;
		}

		Color border = config.shadowColor();
		Color fill = new Color(border.getRed(), border.getGreen(), border.getBlue(),
			config.fillOpacity());
		int size = config.shadowArea();

		for (GraphicsObject graphic : worldView.getGraphicsObjects())
		{
			if (!graphic.finished() && MaggotKingHelperPlugin.SHADOW_IDS.contains(graphic.getId()))
			{
				renderArea(graphics, graphic.getLocation(), size, border, fill);
			}
		}

		return null;
	}

	private void renderArea(Graphics2D graphics, LocalPoint location, int size, Color border, Color fill)
	{
		if (location == null)
		{
			return;
		}
		Polygon poly = Perspective.getCanvasTileAreaPoly(client, location, size);
		if (poly != null)
		{
			OverlayUtil.renderPolygon(graphics, poly, border, fill, new BasicStroke(2));
		}
	}
}
