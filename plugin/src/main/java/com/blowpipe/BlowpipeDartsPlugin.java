package com.blowpipe;

import com.google.inject.Provides;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Pattern;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.Player;
import net.runelite.api.Projectile;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ProjectileMoved;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

/**
 * Shows how many darts are in each blowpipe (toxic, drygore, camphor, ironwood, rosewood),
 * coloured by dart type.
 *
 * <p>The game doesn't expose a blowpipe's contents anywhere a plugin can read, so this keeps
 * track of them from what the player does:
 * <ul>
 *   <li><b>Check:</b> the game message names the darts and how many (exact).</li>
 *   <li><b>Loading:</b> using darts on a blowpipe adds however many left the inventory. A refused
 *   load (a different dart type already inside) changes nothing.</li>
 *   <li><b>Firing:</b> every dart projectile the player launches with a blowpipe wielded uses up
 *   the chance of the dart not being saved by the cape (Ava's device, Dizana's quiver...). This is
 *   an estimate, so it drifts slowly; Check resets it.</li>
 *   <li><b>Unloading / running out:</b> the empty version of the item, or the "no darts" messages,
 *   set it to zero.</li>
 * </ul>
 * Everything is saved per account. A blowpipe that hasn't been seen yet shows '?' until it's
 * checked once.
 */
@Slf4j
@PluginDescriptor(
	name = "Blowpipe Darts",
	description = "Shows how many darts are in each blowpipe (toxic, drygore, camphor, ironwood, rosewood), coloured by dart type",
	tags = {"blowpipe", "dart", "darts", "rosewood", "toxic", "ammo", "charges"}
)
public class BlowpipeDartsPlugin extends Plugin
{
	/** Every blowpipe holds at most this many darts. */
	private static final float MAX_DARTS = 16383;

	/** How long a Check click waits for its game message. */
	private static final int CHECK_WINDOW_TICKS = 3;

	/** How long a dart-on-blowpipe use waits for the darts to leave the inventory. */
	private static final int LOAD_WINDOW_TICKS = 50;

	/** Check messages that mean there are no darts loaded. */
	private static final Pattern CHECK_NO_DARTS = Pattern.compile(
		"(?i)darts?:\\s*none|no darts|not loaded|is empty");

	/** Messages from the wielded blowpipe that mean it's out of darts. */
	private static final Pattern OUT_OF_DARTS = Pattern.compile(
		"(?i)blowpipe has run out of (?:scales and )?darts|blowpipe contains no darts"
			+ "|blowpipe has no darts in it|loaded with darts");

	private static final Pattern FULL = Pattern.compile("(?i)can't hold any more darts");

	@Inject
	private Client client;

	@Inject
	private ConfigManager configManager;

	@Inject
	private ItemManager itemManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private BlowpipeDartsOverlay overlay;

	/** Saved contents per blowpipe for the current account. Missing = never seen. */
	private final Map<Blowpipe, Loadout> loadouts = new EnumMap<>(Blowpipe.class);

	/** Projectiles already counted; ProjectileMoved fires more than once per projectile. */
	private final Set<Projectile> countedProjectiles = Collections.newSetFromMap(new WeakHashMap<>());

	private Blowpipe checking;
	private int checkTick;

	private Blowpipe loading;
	private DartType loadingDart;
	private int loadingDartId;
	private int loadingDartCount;
	private int loadingTick;

	@Provides
	BlowpipeDartsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(BlowpipeDartsConfig.class);
	}

	@Override
	protected void startUp()
	{
		loadSaved();
		overlayManager.add(overlay);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		loadouts.clear();
		countedProjectiles.clear();
		checking = null;
		loading = null;
	}

	Loadout getLoadout(Blowpipe blowpipe)
	{
		return loadouts.get(blowpipe);
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		loadSaved();
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		int tick = client.getTickCount();

		if ("Check".equals(event.getMenuOption()))
		{
			Blowpipe blowpipe = Blowpipe.forItem(clickedItemId(event));
			if (blowpipe != null)
			{
				checking = blowpipe;
				checkTick = tick;
			}
			return;
		}

		if (event.getMenuAction() != MenuAction.WIDGET_TARGET_ON_WIDGET || !client.isWidgetSelected())
		{
			return;
		}
		Widget selected = client.getSelectedWidget();
		if (selected == null)
		{
			return;
		}

		// Either way round: darts used on the blowpipe, or the blowpipe used on darts.
		int a = selected.getItemId();
		int b = clickedItemId(event);
		Blowpipe blowpipe = Blowpipe.forItem(a);
		int dartId = b;
		if (blowpipe == null)
		{
			blowpipe = Blowpipe.forItem(b);
			dartId = a;
		}
		if (blowpipe == null || dartId <= 0)
		{
			return;
		}
		DartType dart = DartType.find(itemManager.getItemComposition(dartId).getName());
		if (dart == null)
		{
			return;
		}

		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		loading = blowpipe;
		loadingDart = dart;
		loadingDartId = dartId;
		loadingDartCount = inventory == null ? 0 : inventory.count(dartId);
		loadingTick = tick;
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		int id = event.getContainerId();
		if (id != InventoryID.INV && id != InventoryID.WORN)
		{
			return;
		}
		ItemContainer container = event.getItemContainer();

		if (loading != null && client.getTickCount() - loadingTick > LOAD_WINDOW_TICKS)
		{
			loading = null;
		}
		if (loading != null && id == InventoryID.INV)
		{
			int added = loadingDartCount - container.count(loadingDartId);
			if (added > 0)
			{
				Loadout before = loadouts.get(loading);
				Float count = null;
				if (before != null && before.getCount() != null
					&& (before.getType() == loadingDart || before.getType() == DartType.NONE))
				{
					count = Math.min(MAX_DARTS, before.getCount() + added);
				}
				save(loading, new Loadout(loadingDart, count));
				loading = null;
			}
		}

		for (Item item : container.getItems())
		{
			Blowpipe empty = Blowpipe.forEmptyItem(item.getId());
			if (empty != null)
			{
				save(empty, Loadout.EMPTY);
				continue;
			}
			// Loaded again after being empty, but not through a load we saw: contents unknown.
			Blowpipe loaded = Blowpipe.forItem(item.getId());
			if (loaded != null && loading != loaded && Loadout.EMPTY.equals(loadouts.get(loaded)))
			{
				save(loaded, null);
			}
		}
	}

	@Subscribe
	public void onProjectileMoved(ProjectileMoved event)
	{
		Projectile projectile = event.getProjectile();
		Player player = client.getLocalPlayer();
		if (player == null || projectile.getSourceActor() != player || !countedProjectiles.add(projectile))
		{
			return;
		}

		Blowpipe blowpipe = wieldedBlowpipe();
		if (blowpipe == null)
		{
			return;
		}
		Loadout loadout = loadouts.get(blowpipe);
		if (loadout == null || loadout.getCount() == null || loadout.getType() == DartType.NONE)
		{
			return;
		}
		float left = Math.max(0, loadout.getCount() - dartLossChance());
		save(blowpipe, new Loadout(loadout.getType(), left), false);
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		ChatMessageType type = event.getType();
		if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM
			&& type != ChatMessageType.MESBOX)
		{
			return;
		}
		String message = Text.removeTags(event.getMessage());

		if (checking != null && client.getTickCount() - checkTick > CHECK_WINDOW_TICKS)
		{
			checking = null;
		}
		if (checking != null && readCheckMessage(checking, message))
		{
			checking = null;
			return;
		}

		if (FULL.matcher(message).find() && loading != null)
		{
			save(loading, new Loadout(loadingDart, MAX_DARTS));
			return;
		}

		if (OUT_OF_DARTS.matcher(message).find())
		{
			Blowpipe blowpipe = wieldedBlowpipe();
			if (blowpipe != null)
			{
				save(blowpipe, Loadout.EMPTY);
			}
		}
	}

	/** Reads a Check message. Returns true if it said what's in the blowpipe. */
	private boolean readCheckMessage(Blowpipe blowpipe, String message)
	{
		Loadout exact = DartType.findWithCount(message);
		if (exact != null)
		{
			save(blowpipe, exact);
			return true;
		}
		if (CHECK_NO_DARTS.matcher(message).find())
		{
			save(blowpipe, Loadout.EMPTY);
			return true;
		}
		// Names the darts but not how many: keep the count if it's the same dart.
		DartType dart = DartType.find(message);
		if (dart != null)
		{
			Loadout before = loadouts.get(blowpipe);
			Float count = before != null && before.getType() == dart ? before.getCount() : null;
			save(blowpipe, new Loadout(dart, count));
			return true;
		}
		return false;
	}

	private Blowpipe wieldedBlowpipe()
	{
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		if (worn == null)
		{
			return null;
		}
		Item weapon = worn.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
		return weapon == null ? null : Blowpipe.forItem(weapon.getId());
	}

	/**
	 * The chance a fired dart is used up rather than saved, going by the cape slot. Matched by name
	 * so every variant (trimmed, locked, max cape, Masori) is covered. Ranging/max capes assume
	 * the Vorkath's head upgrade, which almost everyone wearing one for this has.
	 */
	private float dartLossChance()
	{
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		Item cape = worn == null ? null : worn.getItem(EquipmentInventorySlot.CAPE.getSlotIdx());
		if (cape == null || cape.getId() <= 0)
		{
			return 1f;
		}
		String name = itemManager.getItemComposition(cape.getId()).getName().toLowerCase();
		if (name.contains("assembler") || name.contains("dizana") || name.contains("ranging cape")
			|| name.equals("max cape"))
		{
			return 0.2f;
		}
		if (name.contains("accumulator"))
		{
			return 0.28f;
		}
		if (name.contains("attractor"))
		{
			return 0.4f;
		}
		return 1f;
	}

	/** The item a menu entry was on. Equipment slots don't always fill in the entry's item id. */
	private static int clickedItemId(MenuOptionClicked event)
	{
		int itemId = event.getItemId();
		if (itemId <= 0 && event.getWidget() != null)
		{
			itemId = event.getWidget().getItemId();
		}
		return itemId;
	}

	private void loadSaved()
	{
		loadouts.clear();
		for (Blowpipe blowpipe : Blowpipe.values())
		{
			DartType type = DartType.fromConfig(
				configManager.getRSProfileConfiguration(BlowpipeDartsConfig.GROUP, blowpipe.typeKey()));
			if (type == null)
			{
				continue;
			}
			Float count = null;
			String saved = configManager.getRSProfileConfiguration(BlowpipeDartsConfig.GROUP, blowpipe.countKey());
			if (saved != null)
			{
				try
				{
					count = Float.parseFloat(saved);
				}
				catch (NumberFormatException ignored)
				{
				}
			}
			loadouts.put(blowpipe, type == DartType.NONE ? Loadout.EMPTY : new Loadout(type, count));
		}
	}

	private void save(Blowpipe blowpipe, Loadout loadout)
	{
		save(blowpipe, loadout, true);
	}

	private void save(Blowpipe blowpipe, Loadout loadout, boolean logChange)
	{
		if (Objects.equals(loadouts.get(blowpipe), loadout))
		{
			return;
		}
		if (loadout == null)
		{
			loadouts.remove(blowpipe);
			configManager.unsetRSProfileConfiguration(BlowpipeDartsConfig.GROUP, blowpipe.typeKey());
			configManager.unsetRSProfileConfiguration(BlowpipeDartsConfig.GROUP, blowpipe.countKey());
		}
		else
		{
			if (loadout.getType() == DartType.NONE)
			{
				loadout = Loadout.EMPTY;
			}
			loadouts.put(blowpipe, loadout);
			configManager.setRSProfileConfiguration(BlowpipeDartsConfig.GROUP, blowpipe.typeKey(), loadout.getType().name());
			if (loadout.getCount() == null)
			{
				configManager.unsetRSProfileConfiguration(BlowpipeDartsConfig.GROUP, blowpipe.countKey());
			}
			else
			{
				configManager.setRSProfileConfiguration(BlowpipeDartsConfig.GROUP, blowpipe.countKey(), loadout.getCount());
			}
		}
		if (logChange)
		{
			log.debug("{} blowpipe: {}", blowpipe, loadout);
		}
	}
}
