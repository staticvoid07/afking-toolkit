package com.afkingtoolkit;

import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.ItemSpawned;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.HotkeyListener;
import net.runelite.client.util.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@PluginDescriptor(
	name = "AFKing Toolkit",
	description = "Dims the screen and alerts you when boosts, prayer, health, poison, cannon, drops, slayer bracelets or idling need attention",
	tags = {"afk", "idle", "alt", "combat", "cannon", "slayer", "notifications", "loot"}
)
public class AfkingToolkitPlugin extends Plugin
{
	private static final Logger log = LoggerFactory.getLogger(AfkingToolkitPlugin.class);
	private static final int[] NMZ_MAP_REGION = {9033};

	@Inject private Client client;
	@Inject private ClientThread clientThread;
	@Inject private AfkingToolkitConfig config;
	@Inject private OverlayManager overlayManager;
	@Inject private AfkingToolkitOverlay overlay;
	@Inject private AfkingToolkitTextOverlay textOverlay;
	@Inject private KeyManager keyManager;
	@Inject private ItemManager itemManager;
	@Inject private Notifier notifier;

	private final GroundDrops groundDrops = new GroundDrops();
	private final PoisonProtection poison = new PoisonProtection();
	private final CannonActivity cannonActivity = new CannonActivity();
	private final IdleTracker idle = new IdleTracker();
	private final AggressionTracker aggression = new AggressionTracker();
	private int slayerCount = -1;
	private int prayerBonus;
	private final Map<Integer, Set<Supply>> supplyCache = new HashMap<>();
	private Set<Supply> carried = Set.of();
	private Set<String> notified = Set.of();
	private volatile ToolkitDisplay display = ToolkitDisplay.HIDDEN;
	private volatile boolean running;
	private boolean paused;
	private volatile long alertStartedAt;
	private TileItem alertedDrop;
	private long pickupUndimUntil;

	private final HotkeyListener pauseListener = new HotkeyListener(() -> config.pauseKey())
	{
		@Override
		public void hotkeyPressed()
		{
			clientThread.invoke(() ->
			{
				if (!running) { return; }
				paused = !paused;
				refresh();
			});
		}
	};

	@Provides
	AfkingToolkitConfig provideConfig(ConfigManager manager)
	{
		return manager.getConfig(AfkingToolkitConfig.class);
	}

	@Override
	protected void startUp()
	{
		running = true;
		alertStartedAt = System.nanoTime();
		overlayManager.add(overlay);
		overlayManager.add(textOverlay);
		keyManager.registerKeyListener(pauseListener);
		clientThread.invoke(() ->
		{
			if (!running) { return; }
			paused = false;
			clearPickupDelay();
			poison.clear();
			cannonActivity.clear();
			idle.clear();
			aggression.clear();
			slayerCount = -1;
			prayerBonus = equipmentPrayerBonus(client.getItemContainer(InventoryID.WORN));
			groundDrops.configure(config.dropNames());
			aggression.configure(config.aggressionNpcs());
			scanDrops();
			scanAggressionNpcs();
			Player player = client.getLocalPlayer();
			if (player != null && client.getGameState() == GameState.LOGGED_IN)
			{
				aggression.update(player.getWorldLocation(), client.getTickCount());
			}
			refresh();
		});
	}

	@Override
	protected void shutDown()
	{
		running = false;
		display = ToolkitDisplay.HIDDEN;
		overlayManager.remove(overlay);
		overlayManager.remove(textOverlay);
		keyManager.unregisterKeyListener(pauseListener);
		clientThread.invoke(() ->
		{
			if (running) { return; }
			groundDrops.clear();
			poison.clear();
			clearPickupDelay();
			cannonActivity.clear();
			idle.clear();
			aggression.clear();
			slayerCount = -1;
			prayerBonus = 0;
			notified = Set.of();
		});
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!AfkingToolkitConfig.GROUP.equals(event.getGroup())) { return; }
		clientThread.invoke(() ->
		{
			if (!running) { return; }
			if ("dropNames".equals(event.getKey()) || "dropsEnabled".equals(event.getKey()))
			{
				groundDrops.configure(config.dropNames());
				clearPickupDelay();
				scanDrops();
			}
			if ("aggressionNpcs".equals(event.getKey()) || "aggressionEnabled".equals(event.getKey()))
			{
				aggression.configure(config.aggressionNpcs());
				scanAggressionNpcs();
			}
			if ("pickupDimDelay".equals(event.getKey())) { pickupUndimUntil = 0; }
			refresh();
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			prayerBonus = equipmentPrayerBonus(client.getItemContainer(InventoryID.WORN));
			scanDrops();
			scanAggressionNpcs();
			Player player = client.getLocalPlayer();
			if (player != null) { aggression.update(player.getWorldLocation(), client.getTickCount()); }
			refresh();
		}
		else
		{
			display = ToolkitDisplay.HIDDEN;
			groundDrops.clear();
			aggression.clearNpcs();
			cannonActivity.clear();
			clearPickupDelay();
			if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
			{
				poison.clear();
				idle.clear();
				aggression.clear();
				slayerCount = -1;
				prayerBonus = 0;
				notified = Set.of();
			}
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		Player player = client.getLocalPlayer();
		if (player != null && client.getGameState() == GameState.LOGGED_IN)
		{
			aggression.update(player.getWorldLocation(), client.getTickCount());
		}
		// The task count reaches zero when a task is finished or skipped.
		int count = client.getVarpValue(VarPlayerID.SLAYER_COUNT);
		if (slayerCount > 0 && count == 0 && config.slayerPause()) { paused = true; }
		slayerCount = count;
		refresh();
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		boolean gained = idle.xpChanged(event.getSkill(), event.getXp(), client.getTickCount());
		if (gained || event.getSkill() == Skill.HITPOINTS || event.getSkill() == Skill.PRAYER
			|| Supply.boostedBy(event.getSkill()) != null)
		{
			refresh();
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() == InventoryID.WORN)
		{
			prayerBonus = equipmentPrayerBonus(event.getItemContainer());
			refresh();
		}
		else if (event.getContainerId() == InventoryID.INV)
		{
			refresh();
		}
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarpId() == VarPlayerID.POISON || event.getVarpId() == VarPlayerID.DROPCANNON
			|| event.getVarpId() == VarPlayerID.ROCKTHROWER || event.getVarpId() == VarPlayerID.OWNEDMCANNON
			|| event.getVarbitId() == VarbitID.MCANNON_DECAYED
			|| event.getVarbitId() == VarbitID.GOADING_POTION_TIMER
			|| event.getVarbitId() == VarbitID.PRAYER_REGENERATION_POTION_TIMER
			|| event.getVarbitId() == VarbitID.NZONE_ABSORB_POTION_EFFECTS
			|| PrayerDrain.isPrayerVarbit(event.getVarbitId()))
		{
			refresh();
		}
	}

	@Subscribe
	public void onItemSpawned(ItemSpawned event)
	{
		if (config.dropsEnabled() && groundDrops.isConfigured()
			&& groundDrops.add(event.getItem(), event.getTile(), itemName(event.getItem().getId())))
		{
			refresh();
		}
	}

	@Subscribe
	public void onItemDespawned(ItemDespawned event)
	{
		if (!groundDrops.remove(event.getItem())) { return; }
		if (running && !paused && config.dropsEnabled() && event.getItem() == alertedDrop)
		{
			int delay = config.pickupDimDelay();
			pickupUndimUntil = delay <= 0 ? 0 : System.nanoTime() + delay * 1_000_000_000L;
		}
		refresh();
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		if (config.aggressionEnabled() && aggression.hasNpcFilter()
			&& aggression.addNpc(event.getNpc(), npcName(event.getNpc())))
		{
			refresh();
		}
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		if (aggression.removeNpc(event.getNpc()))
		{
			refresh();
		}
	}

	private void clearPickupDelay()
	{
		alertedDrop = null;
		pickupUndimUntil = 0;
	}

	private void scanDrops()
	{
		groundDrops.clear();
		if (!config.dropsEnabled() || !groundDrops.isConfigured() || client.getGameState() != GameState.LOGGED_IN) { return; }
		WorldView world = client.getTopLevelWorldView();
		if (world == null) { return; }
		for (Tile[][] plane : world.getScene().getTiles())
		{
			for (Tile[] column : plane)
			{
				for (Tile tile : column)
				{
					if (tile == null || tile.getGroundItems() == null) { continue; }
					for (TileItem item : tile.getGroundItems()) { groundDrops.add(item, tile, itemName(item.getId())); }
				}
			}
		}
	}

	private void scanAggressionNpcs()
	{
		aggression.clearNpcs();
		if (!config.aggressionEnabled() || !aggression.hasNpcFilter() || client.getGameState() != GameState.LOGGED_IN) { return; }
		WorldView world = client.getTopLevelWorldView();
		if (world == null || world.npcs() == null) { return; }
		for (NPC npc : world.npcs())
		{
			if (npc != null) { aggression.addNpc(npc, npcName(npc)); }
		}
	}

	private static String npcName(NPC npc)
	{
		NPCComposition comp = npc.getTransformedComposition();
		return comp != null && comp.getName() != null ? comp.getName() : npc.getName();
	}

	private void refresh()
	{
		Player player = client.getLocalPlayer();
		if (!running || client.getGameState() != GameState.LOGGED_IN || player == null
			|| client.getBoostedSkillLevel(Skill.HITPOINTS) <= 0 || paused)
		{
			display = ToolkitDisplay.HIDDEN;
			cannonActivity.clear();
			clearPickupDelay();
			return;
		}

		int tick = client.getTickCount();
		carried = carriedSupplies();
		List<ToolkitDisplay.Alert> alerts = new ArrayList<>();
		List<String> status = new ArrayList<>();
		int health = client.getBoostedSkillLevel(Skill.HITPOINTS);
		if (config.healthMode() != AfkingToolkitConfig.Trigger.OFF)
		{
			if (health <= config.healthThreshold() && triggered(config.healthMode(), Supply.FOOD))
			{
				alerts.add(new ToolkitDisplay.Alert("Restore health", config.healthColor(), config.healthStyle(), config.healthNotification()));
			}
			if (config.showHealth()) { status.add("HP: " + health); }
		}

		int prayer = client.getBoostedSkillLevel(Skill.PRAYER);
		if (config.prayerMode() != AfkingToolkitConfig.Trigger.OFF)
		{
			if (prayer <= config.prayerThreshold() && triggered(config.prayerMode(), Supply.PRAYER))
			{
				alerts.add(new ToolkitDisplay.Alert("Restore prayer", config.prayerColor(), config.prayerStyle(), config.prayerNotification()));
			}
			if (config.showPrayer())
			{
				int drainEffect = config.showPrayerTimer() ? PrayerDrain.drainEffect(client) : 0;
				status.add(PrayerDrain.status(prayer, prayerBonus, drainEffect, config.showPrayerTimer()));
			}
		}

		poison.update(client.getVarpValue(VarPlayerID.POISON), tick);
		if (config.poisonMode() != AfkingToolkitConfig.Trigger.OFF)
		{
			boolean needed = config.poisonOnlyWhenPoisoned() ? poison.isPoisoned() : !poison.isProtected();
			if (needed && triggered(config.poisonMode(), Supply.ANTIPOISON))
			{
				String message = poison.isVenomed() ? "Cure venom" : poison.isPoisoned() ? "Cure poison" : "Drink anti-poison";
				alerts.add(new ToolkitDisplay.Alert(message, config.poisonColor(), config.poisonStyle(), config.poisonNotification()));
			}
			if (config.showPoison()) { status.add(poison.status(tick)); }
		}

		if (config.boostMode() != AfkingToolkitConfig.Trigger.OFF)
		{
			Skill chosen = config.combatStat().skill;
			List<Skill> watched = new ArrayList<>();
			boolean boostTriggered = true;
			if (chosen == null)
			{
				for (AfkingToolkitConfig.CombatStat stat : AfkingToolkitConfig.CombatStat.values())
				{
					if (stat.skill != null && carried.contains(Supply.boostedBy(stat.skill))) { watched.add(stat.skill); }
				}
			}
			else
			{
				watched.add(chosen);
				boostTriggered = triggered(config.boostMode(), Supply.boostedBy(chosen));
			}
			List<Skill> low = new ArrayList<>();
			for (Skill stat : watched)
			{
				int level = client.getBoostedSkillLevel(stat);
				if (level - client.getRealSkillLevel(stat) <= config.boostLevelsAbove()) { low.add(stat); }
				if (config.showBoost()) { status.add(stat.getName() + ": " + level); }
			}
			if (boostTriggered && !low.isEmpty())
			{
				String target = low.size() == 1 ? low.get(0).getName().toLowerCase(Locale.ROOT) : "combat stats";
				alerts.add(new ToolkitDisplay.Alert("Boost " + target,
					config.boostColor(), config.boostStyle(), config.boostNotification()));
			}
		}

		if (client.getVarbitValue(VarbitID.GOADING_POTION_TIMER) <= 0 && triggered(config.goadingMode(), Supply.GOADING))
		{
			alerts.add(new ToolkitDisplay.Alert("Drink goading potion", config.goadingColor(), config.goadingStyle(), config.goadingNotification()));
		}

		if (client.getVarbitValue(VarbitID.PRAYER_REGENERATION_POTION_TIMER) <= 0
			&& triggered(config.prayerRegenerationMode(), Supply.PRAYER_REGENERATION))
		{
			alerts.add(new ToolkitDisplay.Alert("Drink prayer regeneration",
				config.prayerRegenerationColor(), config.prayerRegenerationStyle(), config.prayerRegenerationNotification()));
		}

		if (config.absorptionMode() != AfkingToolkitConfig.Trigger.OFF && isInNightmareZone(player))
		{
			int absorption = client.getVarbitValue(VarbitID.NZONE_ABSORB_POTION_EFFECTS);
			if (absorption <= config.absorptionThreshold() && triggered(config.absorptionMode(), Supply.ABSORPTION))
			{
				alerts.add(new ToolkitDisplay.Alert("Drink absorption", config.absorptionColor(), config.absorptionStyle(), config.absorptionNotification()));
			}
			if (config.showAbsorption()) { status.add("Absorption: " + absorption); }
		}

		Set<Supply> worn = supplies(itemId(client.getItemContainer(InventoryID.WORN), EquipmentInventorySlot.GLOVES.getSlotIdx()));
		if (!worn.contains(Supply.EXPEDITIOUS_BRACELET) && !worn.contains(Supply.SLAUGHTER_BRACELET)
			&& triggered(config.braceletMode(), Supply.EXPEDITIOUS_BRACELET, Supply.SLAUGHTER_BRACELET))
		{
			alerts.add(new ToolkitDisplay.Alert("Equip " + braceletName(), config.braceletColor(), config.braceletStyle(), config.braceletNotification()));
		}

		AfkingToolkitConfig.CannonTrigger cannonMode = config.cannonMode();
		boolean placed = client.getVarpValue(VarPlayerID.DROPCANNON) == 4;
		boolean watched = placed && (cannonMode == AfkingToolkitConfig.CannonTrigger.ANYWHERE
			|| cannonMode == AfkingToolkitConfig.CannonTrigger.NEARBY && player.getWorldLocation().distanceTo(
				WorldPoint.fromCoord(client.getVarpValue(VarPlayerID.OWNEDMCANNON))) <= config.cannonRange());
		int ammo = client.getVarpValue(VarPlayerID.ROCKTHROWER);
		boolean broken = client.getVarbitValue(VarbitID.MCANNON_DECAYED) == 1;
		if (watched)
		{
			if (broken && config.cannonRepairAlert())
			{
				alerts.add(new ToolkitDisplay.Alert("Repair cannon", config.cannonColor(), config.cannonStyle(), config.cannonNotification()));
			}
			else if (config.cannonAmmoAlert() && ammo <= config.cannonThreshold())
			{
				alerts.add(new ToolkitDisplay.Alert("Reload cannon", config.cannonColor(), config.cannonStyle(), config.cannonNotification()));
			}
			else if (!broken && ammo > 0 && cannonActivity.isInactive(client))
			{
				alerts.add(new ToolkitDisplay.Alert("Cannon inactive", config.cannonColor(), config.cannonStyle(), config.cannonNotification()));
			}
			if (config.showCannon()) { status.add(0, ToolkitDisplay.cannonText(config.cannonPrefix(), ammo)); }
		}
		if (!watched || broken || ammo <= 0) { cannonActivity.clear(); }

		if (config.idleEnabled() && idle.isIdle(tick, config.idleSeconds()))
		{
			alerts.add(new ToolkitDisplay.Alert("Idle", config.idleColor(), config.idleStyle(), config.idleNotification()));
		}

		if (config.aggressionEnabled() && aggression.isActive())
		{
			if (aggression.isExpiring(tick, config.aggressionThreshold()))
			{
				alerts.add(new ToolkitDisplay.Alert("Reset aggression", config.aggressionColor(), config.aggressionStyle(), config.aggressionNotification()));
			}
			if (config.showAggression()) { status.add(aggression.status(tick)); }
		}

		TileItem drop = config.dropsEnabled()
			? groundDrops.nearest(player.getWorldLocation(), config.dropRange(), config.ownDropsOnly()) : null;
		alertedDrop = drop;
		if (drop != null)
		{
			alerts.add(0, new ToolkitDisplay.Alert("Pick up " + itemName(drop.getId()), config.dropColor(), config.dropStyle(), config.dropNotification()));
		}
		ToolkitDisplay next = new ToolkitDisplay(true, alerts, status, pickupUndimUntil);
		if (!next.hasSameAlerts(display)) { alertStartedAt = System.nanoTime(); }
		display = next;
		notifyNewAlerts(alerts);
	}

	private boolean isInNightmareZone(Player player)
	{
		if (player.getWorldLocation().getPlane() <= 0) { return false; }
		WorldView world = client.getTopLevelWorldView();
		return world != null && Arrays.equals(world.getMapRegions(), NMZ_MAP_REGION);
	}

	private boolean triggered(AfkingToolkitConfig.Trigger trigger, Supply... wanted)
	{
		switch (trigger)
		{
			case ALWAYS:
				return true;
			case SUPPLIES:
				for (Supply supply : wanted)
				{
					if (carried.contains(supply)) { return true; }
				}
				return false;
			default:
				return false;
		}
	}

	private String braceletName()
	{
		boolean expeditious = carried.contains(Supply.EXPEDITIOUS_BRACELET);
		boolean slaughter = carried.contains(Supply.SLAUGHTER_BRACELET);
		if (expeditious == slaughter) { return "slayer bracelet"; }
		return expeditious ? "expeditious bracelet" : "bracelet of slaughter";
	}

	private String itemName(int itemId)
	{
		ItemComposition item = itemManager.getItemComposition(itemId);
		return item == null ? null : Text.removeTags(item.getName());
	}

	private int equipmentPrayerBonus(ItemContainer worn)
	{
		if (worn == null) { return 0; }
		int total = 0;
		for (Item item : worn.getItems())
		{
			if (item.getId() <= 0) { continue; }
			ItemStats stats = itemManager.getItemStats(item.getId());
			if (stats != null && stats.getEquipment() != null)
			{
				total += stats.getEquipment().getPrayer();
			}
		}
		return total;
	}

	private Set<Supply> carriedSupplies()
	{
		Set<Supply> result = EnumSet.noneOf(Supply.class);
		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		if (inventory == null) { return result; }
		for (Item item : inventory.getItems()) { result.addAll(supplies(item.getId())); }
		return result;
	}

	private static int itemId(ItemContainer container, int slot)
	{
		Item item = container == null ? null : container.getItem(slot);
		return item == null ? -1 : item.getId();
	}

	private Set<Supply> supplies(int itemId)
	{
		if (itemId <= 0) { return Set.of(); }
		return supplyCache.computeIfAbsent(itemId, id ->
		{
			ItemComposition item = itemManager.getItemComposition(id);
			// Noted items cannot be eaten, drunk or worn.
			if (item == null || item.getNote() != -1) { return Set.of(); }
			return Supply.classify(item.getName(), item.getInventoryActions());
		});
	}

	private void notifyNewAlerts(List<ToolkitDisplay.Alert> alerts)
	{
		// Notifications are sent when an alert starts, not on every tick it stays active.
		Set<String> active = new HashSet<>();
		for (ToolkitDisplay.Alert alert : alerts)
		{
			if (active.add(alert.message) && !notified.contains(alert.message) && alert.notification.isEnabled())
			{
				notifier.notify(alert.notification, alert.message);
			}
		}
		notified = active;
	}

	ToolkitDisplay getDisplay() { return display; }

	long elapsedMillis() { return (System.nanoTime() - alertStartedAt) / 1_000_000; }
}
