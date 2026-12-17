package com.blowpipe;

import com.google.inject.Provides;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Pattern;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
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
 * Labels every blowpipe (toxic, drygore, camphor, ironwood, rosewood) with the type of dart
 * loaded in it.
 *
 * <p>The game doesn't expose a blowpipe's dart type anywhere a plugin can read it, so this keeps
 * track of it from what the player does:
 * <ul>
 *   <li><b>Loading:</b> using darts on a blowpipe (or the blowpipe on darts). The type is only
 *   saved once those darts actually leave the inventory, so a refused load (a different dart
 *   type already inside) changes nothing.</li>
 *   <li><b>Check:</b> the game message that follows "Check" names the darts, or says there are
 *   none.</li>
 *   <li><b>Unloading:</b> when the empty version of a blowpipe shows up in the inventory or
 *   equipment, it's marked empty.</li>
 * </ul>
 * The result is saved per account, so it survives restarts. A blowpipe that hasn't been seen
 * yet shows '?' until it's checked or loaded once.
 */
@Slf4j
@PluginDescriptor(
	name = "Blowpipe Darts",
	description = "Shows which darts are loaded in each blowpipe (toxic, drygore, camphor, ironwood, rosewood) on the item",
	tags = {"blowpipe", "dart", "darts", "rosewood", "toxic", "ammo", "charges"}
)
public class BlowpipeDartsPlugin extends Plugin
{
	/** How long a Check click waits for its game message. */
	private static final int CHECK_WINDOW_TICKS = 3;

	/** How long a dart-on-blowpipe use waits for the darts to leave the inventory. */
	private static final int LOAD_WINDOW_TICKS = 50;

	/** Check messages that mean there are no darts loaded. */
	private static final Pattern NO_DARTS = Pattern.compile(
		"(?i)darts?:\\s*none|no darts|not loaded|is empty");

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

	/** Saved dart type per blowpipe for the current account. Read by the overlay. */
	private final Map<Blowpipe, DartType> darts = new EnumMap<>(Blowpipe.class);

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
		darts.clear();
		checking = null;
		loading = null;
	}

	DartType getDart(Blowpipe blowpipe)
	{
		return darts.get(blowpipe);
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
		if (loading != null && id == InventoryID.INV && container.count(loadingDartId) < loadingDartCount)
		{
			save(loading, loadingDart);
			loading = null;
		}

		for (Item item : container.getItems())
		{
			Blowpipe empty = Blowpipe.forEmptyItem(item.getId());
			if (empty != null)
			{
				save(empty, DartType.NONE);
				continue;
			}
			// Loaded again after being empty, but not through a load we saw: type unknown.
			Blowpipe loaded = Blowpipe.forItem(item.getId());
			if (loaded != null && darts.get(loaded) == DartType.NONE)
			{
				save(loaded, null);
			}
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (checking == null)
		{
			return;
		}
		if (client.getTickCount() - checkTick > CHECK_WINDOW_TICKS)
		{
			checking = null;
			return;
		}
		ChatMessageType type = event.getType();
		if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM
			&& type != ChatMessageType.MESBOX)
		{
			return;
		}

		String message = Text.removeTags(event.getMessage());
		DartType dart = DartType.find(message);
		if (dart == null && NO_DARTS.matcher(message).find())
		{
			dart = DartType.NONE;
		}
		if (dart != null)
		{
			save(checking, dart);
			checking = null;
		}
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
		darts.clear();
		for (Blowpipe blowpipe : Blowpipe.values())
		{
			DartType dart = DartType.fromConfig(
				configManager.getRSProfileConfiguration(BlowpipeDartsConfig.GROUP, blowpipe.configKey()));
			if (dart != null)
			{
				darts.put(blowpipe, dart);
			}
		}
	}

	private void save(Blowpipe blowpipe, DartType dart)
	{
		if (darts.get(blowpipe) == dart)
		{
			return;
		}
		if (dart == null)
		{
			darts.remove(blowpipe);
			configManager.unsetRSProfileConfiguration(BlowpipeDartsConfig.GROUP, blowpipe.configKey());
		}
		else
		{
			darts.put(blowpipe, dart);
			configManager.setRSProfileConfiguration(BlowpipeDartsConfig.GROUP, blowpipe.configKey(), dart.name());
		}
		log.debug("{} blowpipe: {}", blowpipe, dart);
	}
}
