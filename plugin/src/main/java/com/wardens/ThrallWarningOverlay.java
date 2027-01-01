package com.wardens;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Flashes the whole screen red in the ToA Nexus while thralls can't be cast. */
class ThrallWarningOverlay extends Overlay
{
	private static final Color FLASH = new Color(255, 0, 0, 90);
	private static final Color TEXT = new Color(255, 60, 60);
	private static final float TITLE_SIZE = 48f;
	private static final float DETAIL_SIZE = 32f;

	/** Client cycles (20ms each) the red is on, then off: one slow flash a second. */
	private static final int FLASH_CYCLES = 25;

	private final Client client;
	private final WardensHelperPlugin plugin;

	@Inject
	ThrallWarningOverlay(Client client, WardensHelperPlugin plugin)
	{
		this.client = client;
		this.plugin = plugin;
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPosition(OverlayPosition.DYNAMIC);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		List<String> problems = plugin.getThrallProblems();
		if (problems.isEmpty())
		{
			return null;
		}

		int width = client.getCanvasWidth();
		int height = client.getCanvasHeight();
		if (client.getGameCycle() / FLASH_CYCLES % 2 == 0)
		{
			graphics.setColor(FLASH);
			graphics.fillRect(0, 0, width, height);
		}

		Font priorFont = graphics.getFont();
		Object priorAntialiasing = graphics.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
		graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
			RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		try
		{
			Font font = FontManager.getRunescapeBoldFont();
			int y = height / 4;
			graphics.setFont(font.deriveFont(TITLE_SIZE));
			y += drawCentred(graphics, "THRALLS NOT READY", width, y, TEXT);
			graphics.setFont(font.deriveFont(DETAIL_SIZE));
			for (String problem : problems)
			{
				y += drawCentred(graphics, problem, width, y, Color.WHITE);
			}
		}
		finally
		{
			graphics.setFont(priorFont);
			if (priorAntialiasing != null)
			{
				graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, priorAntialiasing);
			}
		}
		return null;
	}

	/** @return the height of the line drawn */
	private static int drawCentred(Graphics2D graphics, String text, int width, int y, Color color)
	{
		int x = (width - graphics.getFontMetrics().stringWidth(text)) / 2;
		graphics.setColor(Color.BLACK);
		graphics.drawString(text, x + 2, y + 2);
		graphics.setColor(color);
		graphics.drawString(text, x, y);
		return graphics.getFontMetrics().getHeight();
	}
}
