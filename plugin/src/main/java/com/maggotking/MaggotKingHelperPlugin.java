package com.maggotking;

import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.Prayer;
import net.runelite.api.WorldView;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GraphicsObjectCreated;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.infobox.InfoBoxManager;

/**
 * Maggot King helper: remembers which protection prayer was on last, and highlights the shadows
 * of falling carrion.
 *
 * <p>Local plugin only. Highlighting where a boss attack will land is on the Plugin Hub's
 * forbidden list, so this is never going to be submittable.
 */
@Slf4j
@PluginDescriptor(
	name = "Maggot King Helper",
	description = "Shows your last protection prayer and highlights falling carrion shadows at the Maggot King.",
	tags = {"maggot", "king", "boss", "prayer", "shadow", "carrion", "pvm"}
)
public class MaggotKingHelperPlugin extends Plugin
{
	/**
	 * The falling carrion's shadow. The Maggot King reuses three of the Grotesque Guardians'
	 * debris shadows, which is why the overlay only draws while the Maggot King is in the scene.
	 */
	static final Set<Integer> SHADOW_IDS = Collections.unmodifiableSet(new HashSet<>(
		Arrays.asList(
			SpotanimID.GARGBOSS_DEBRIS_SHADOW_120,
			SpotanimID.GARGBOSS_DEBRIS_SHADOW_60_DARK,
			SpotanimID.GARGBOSS_DEBRIS_SHADOW_90_DARK)));

	enum Protection
	{
		MAGIC("Protect from Magic", SpriteID.Prayeron.PROTECT_FROM_MAGIC),
		MISSILES("Protect from Missiles", SpriteID.Prayeron.PROTECT_FROM_MISSILES);

		final String displayName;
		final int spriteId;

		Protection(String displayName, int spriteId)
		{
			this.displayName = displayName;
			this.spriteId = spriteId;
		}
	}

	@Inject
	private Client client;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private InfoBoxManager infoBoxManager;

	@Inject
	private SpriteManager spriteManager;

	@Inject
	private MaggotKingHelperConfig config;

	@Inject
	private MaggotKingShadowOverlay shadowOverlay;

	/**
	 * Whether the Maggot King is in the scene. Recomputed every tick rather than tracked through
	 * spawn events, so it cannot drift.
	 */
	@Getter
	private boolean inFight;

	/** The protection prayer that was on most recently this kill, or null if neither yet. */
	@Getter
	private Protection lastProtection;

	private LastPrayerInfoBox infoBox;

	/** Ids already written to the log this fight, so each appears once rather than every tick. */
	private final Set<Integer> loggedIds = new HashSet<>();

	@Provides
	MaggotKingHelperConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(MaggotKingHelperConfig.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(shadowOverlay);
		inFight = false;
		lastProtection = null;
		loggedIds.clear();
		log.info("Maggot King Helper started");
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(shadowOverlay);
		removeInfoBox();
		inFight = false;
		lastProtection = null;
		loggedIds.clear();
		log.info("Maggot King Helper stopped");
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		boolean wasInFight = inFight;
		inFight = findBoss() != null;

		if (!inFight)
		{
			if (wasInFight)
			{
				resetKill();
			}
			return;
		}

		// The two protection prayers can't be on together, so at most one of these is true.
		// With neither on (e.g. during a screech) the last one stays remembered.
		Protection active = null;
		if (client.isPrayerActive(Prayer.PROTECT_FROM_MAGIC))
		{
			active = Protection.MAGIC;
		}
		else if (client.isPrayerActive(Prayer.PROTECT_FROM_MISSILES))
		{
			active = Protection.MISSILES;
		}

		if (active != null && active != lastProtection)
		{
			lastProtection = active;
			updateInfoBox();
		}
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (isBoss(event.getActor()))
		{
			resetKill();
		}
	}

	@Subscribe
	public void onGraphicsObjectCreated(GraphicsObjectCreated event)
	{
		int id = event.getGraphicsObject().getId();
		if (inFight && config.logGraphicIds() && loggedIds.add(id))
		{
			log.info("Maggot King Helper: saw graphic id {}{}", id,
				SHADOW_IDS.contains(id) ? " (highlighted)" : "");
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (MaggotKingHelperConfig.GROUP.equals(event.getGroup()))
		{
			updateInfoBox();
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.HOPPING || state == GameState.LOGIN_SCREEN
			|| state == GameState.CONNECTION_LOST)
		{
			inFight = false;
			resetKill();
		}
	}

	/** Forget the last prayer, ready for the next kill. */
	private void resetKill()
	{
		lastProtection = null;
		loggedIds.clear();
		removeInfoBox();
	}

	private void updateInfoBox()
	{
		removeInfoBox();
		Protection protection = lastProtection;
		if (protection == null || !config.showLastPrayer())
		{
			return;
		}

		spriteManager.getSpriteAsync(protection.spriteId, 0, (BufferedImage image) ->
		{
			// The sprite can arrive after the kill was reset or the prayer changed again.
			if (image == null || lastProtection != protection || !config.showLastPrayer())
			{
				return;
			}
			removeInfoBox();
			infoBox = new LastPrayerInfoBox(image, this, protection.displayName);
			infoBoxManager.addInfoBox(infoBox);
		});
	}

	private void removeInfoBox()
	{
		if (infoBox != null)
		{
			infoBoxManager.removeInfoBox(infoBox);
			infoBox = null;
		}
	}

	private NPC findBoss()
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return null;
		}

		WorldView worldView = client.getTopLevelWorldView();
		if (worldView == null)
		{
			return null;
		}

		for (NPC npc : worldView.npcs())
		{
			if (npc.getId() == NpcID.MAGGOT_KING && !npc.isDead())
			{
				return npc;
			}
		}
		return null;
	}

	private static boolean isBoss(Actor actor)
	{
		return actor instanceof NPC && ((NPC) actor).getId() == NpcID.MAGGOT_KING;
	}
}
