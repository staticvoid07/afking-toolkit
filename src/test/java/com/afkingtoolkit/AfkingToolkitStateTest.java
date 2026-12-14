package com.afkingtoolkit;

import java.util.List;
import java.util.stream.Collectors;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.DynamicObject;
import net.runelite.api.GameObject;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Prayer;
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
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.Notification;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import net.runelite.client.input.KeyManager;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.HotkeyListener;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class AfkingToolkitStateTest
{
	@Mock private Client client;
	@Mock private ClientThread clientThread;
	@Mock(answer = Answers.CALLS_REAL_METHODS) private AfkingToolkitConfig config;
	@Mock private OverlayManager overlayManager;
	@Mock private AfkingToolkitOverlay overlay;
	@Mock private AfkingToolkitTextOverlay textOverlay;
	@Mock private KeyManager keyManager;
	@Mock private ItemManager itemManager;
	@Mock private Notifier notifier;
	@Mock private Player player;
	private int nextItemId = 1000;
	@InjectMocks private AfkingToolkitPlugin plugin;
	private AutoCloseable mocks;

	@Before
	public void setUp()
	{
		mocks = MockitoAnnotations.openMocks(this);
		doAnswer(call -> { call.getArgument(0, Runnable.class).run(); return null; })
			.when(clientThread).invoke(any(Runnable.class));
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getLocalPlayer()).thenReturn(player);
		when(player.getWorldLocation()).thenReturn(new WorldPoint(3200, 3200, 0));
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(99);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(99);
		when(client.getBoostedSkillLevel(Skill.STRENGTH)).thenReturn(118);
		when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(-20);
		when(config.boostMode()).thenReturn(AfkingToolkitConfig.Trigger.ALWAYS);
		when(config.poisonMode()).thenReturn(AfkingToolkitConfig.Trigger.ALWAYS);
		when(config.prayerMode()).thenReturn(AfkingToolkitConfig.Trigger.ALWAYS);
		when(config.cannonMode()).thenReturn(AfkingToolkitConfig.CannonTrigger.ANYWHERE);
		when(config.combatStat()).thenReturn(AfkingToolkitConfig.CombatStat.STRENGTH);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(99);
		plugin.startUp();
	}

	@After
	public void tearDown() throws Exception
	{
		plugin.shutDown();
		mocks.close();
	}

	@Test
	public void boostAlertPersistsUntilTheLevelActuallyRecovers()
	{
		when(client.getBoostedSkillLevel(Skill.STRENGTH)).thenReturn(109);
		tick();
		assertEquals(List.of("Boost strength"), messages());
		tick();
		assertEquals(List.of("Boost strength"), messages());
		when(client.getBoostedSkillLevel(Skill.STRENGTH)).thenReturn(118);
		tick();
		assertTrue(messages().isEmpty());
		assertTrue(plugin.getDisplay().visible);
	}

	@Test
	public void prayerThresholdIsInclusiveAndRestoringClearsIt()
	{
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(30);
		tick();
		assertEquals(List.of("Restore prayer"), messages());
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(31);
		tick();
		assertTrue(messages().isEmpty());
	}

	@Test
	public void healthThresholdIsInclusiveAndHealingClearsItImmediately()
	{
		when(config.healthThreshold()).thenReturn(40);
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(40);
		plugin.onStatChanged(new StatChanged(Skill.HITPOINTS, 0, 99, 40));
		assertEquals(List.of("Restore health"), messages());
		tick();
		assertEquals(List.of("Restore health"), messages());
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(41);
		plugin.onStatChanged(new StatChanged(Skill.HITPOINTS, 0, 99, 41));
		assertTrue(messages().isEmpty());
	}

	@Test
	public void healthCanBeDisabledAndDeathHidesTheOverlay()
	{
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(30);
		tick();
		assertEquals(List.of("Restore health"), messages());
		when(config.healthMode()).thenReturn(AfkingToolkitConfig.Trigger.OFF);
		tick();
		assertTrue(messages().isEmpty());
		when(config.healthMode()).thenReturn(AfkingToolkitConfig.Trigger.ALWAYS);
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(0);
		tick();
		assertFalse(plugin.getDisplay().visible);
	}

	@Test
	public void beingCuredWithoutImmunityStillRequiresAntipoison()
	{
		when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(0);
		tick();
		assertEquals(List.of("Drink anti-poison"), messages());
		when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(-1);
		tick();
		assertTrue(messages().isEmpty());
	}

	@Test
	public void onlyWhenPoisonedIgnoresMissingProtectionAndNamesVenom()
	{
		when(config.poisonOnlyWhenPoisoned()).thenReturn(true);
		when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(0);
		tick();
		assertTrue(messages().isEmpty());
		when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(6);
		tick();
		assertEquals(List.of("Cure poison"), messages());
		when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(1_000_003);
		tick();
		assertEquals(List.of("Cure venom"), messages());
		when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(-5);
		tick();
		assertTrue(messages().isEmpty());
	}

	@Test
	public void cannonOnlyAlertsWhilePlacedAndClearsOnRepairAndReload()
	{
		tick();
		assertTrue(messages().isEmpty());
		when(client.getVarpValue(VarPlayerID.DROPCANNON)).thenReturn(4);
		tick();
		assertEquals(List.of("Reload cannon"), messages());
		when(client.getVarbitValue(VarbitID.MCANNON_DECAYED)).thenReturn(1);
		tick();
		assertEquals(List.of("Repair cannon"), messages());
		when(client.getVarbitValue(VarbitID.MCANNON_DECAYED)).thenReturn(0);
		when(client.getVarpValue(VarPlayerID.ROCKTHROWER)).thenReturn(30);
		tick();
		assertTrue(messages().isEmpty());
		assertEquals(List.of("30"), plugin.getDisplay().status);
		when(client.getVarpValue(VarPlayerID.DROPCANNON)).thenReturn(0);
		tick();
		assertTrue(plugin.getDisplay().status.isEmpty());
	}

	@Test
	public void loadedCannonWarnsUntilItRotatesAndRespectsTheCannonToggle()
	{
		DynamicObject renderable = placeStoppedCannon();
		tick();
		assertTrue(messages().isEmpty());
		when(client.getTickCount()).thenReturn(2);
		tick();
		assertEquals(List.of("Cannon inactive"), messages());
		Animation turn = mock(Animation.class);
		when(turn.getId()).thenReturn(AnimationID.MCANNON_N_TURN);
		when(renderable.getAnimation()).thenReturn(turn);
		tick();
		assertTrue(messages().isEmpty());
		when(client.getTickCount()).thenReturn(100);
		tick();
		assertTrue(messages().isEmpty());
		assertEquals(List.of("30"), plugin.getDisplay().status);
		when(renderable.getAnimation()).thenReturn(null);
		tick();
		when(client.getTickCount()).thenReturn(102);
		tick();
		assertEquals(List.of("Cannon inactive"), messages());
		when(config.cannonMode()).thenReturn(AfkingToolkitConfig.CannonTrigger.OFF);
		tick();
		assertTrue(messages().isEmpty());
	}

	@Test
	public void repairAndReloadTakePrecedenceOverInactivity()
	{
		placeStoppedCannon();
		tick();
		when(client.getTickCount()).thenReturn(2);
		tick();
		assertEquals(List.of("Cannon inactive"), messages());
		when(client.getVarbitValue(VarbitID.MCANNON_DECAYED)).thenReturn(1);
		tick();
		assertEquals(List.of("Repair cannon"), messages());
		when(client.getVarbitValue(VarbitID.MCANNON_DECAYED)).thenReturn(0);
		when(client.getVarpValue(VarPlayerID.ROCKTHROWER)).thenReturn(0);
		tick();
		assertEquals(List.of("Reload cannon"), messages());
		when(client.getVarpValue(VarPlayerID.DROPCANNON)).thenReturn(0);
		tick();
		assertTrue(messages().isEmpty());
	}

	private DynamicObject placeStoppedCannon()
	{
		DynamicObject renderable = mock(DynamicObject.class);
		CannonActivityTest.placeCannon(client, mock(WorldView.class), mock(Tile.class), mock(GameObject.class), renderable);
		when(client.getVarpValue(VarPlayerID.DROPCANNON)).thenReturn(4);
		when(client.getVarpValue(VarPlayerID.ROCKTHROWER)).thenReturn(30);
		return renderable;
	}

	@Test
	public void togglesDisableOnlyTheirOwnAlerts()
	{
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(0);
		when(client.getBoostedSkillLevel(Skill.STRENGTH)).thenReturn(99);
		when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(0);
		tick();
		assertEquals(3, messages().size());
		when(config.prayerMode()).thenReturn(AfkingToolkitConfig.Trigger.OFF);
		when(config.boostMode()).thenReturn(AfkingToolkitConfig.Trigger.OFF);
		tick();
		assertEquals(List.of("Drink anti-poison"), messages());
	}

	@Test
	public void disablingCannonWarningsKeepsItsCount()
	{
		when(client.getVarpValue(VarPlayerID.DROPCANNON)).thenReturn(4);
		when(client.getVarbitValue(VarbitID.MCANNON_DECAYED)).thenReturn(1);
		when(config.cannonRepairAlert()).thenReturn(false);
		when(config.cannonAmmoAlert()).thenReturn(false);
		tick();
		assertTrue(messages().isEmpty());
		assertEquals(List.of("0"), plugin.getDisplay().status);
	}

	@Test
	public void pickupClearsTheVisual()
	{
		ItemSpawned drop = spawnCoins();
		assertEquals(List.of("Pick up Coins"), messages());
		plugin.onItemDespawned(new ItemDespawned(drop.getTile(), drop.getItem()));
		assertTrue(messages().isEmpty());
	}

	@Test
	public void pickupKeepsTheScreenClearForTheConfiguredDelay()
	{
		when(config.pickupDimDelay()).thenReturn(5);
		ItemSpawned drop = spawnCoins();
		long before = System.nanoTime();
		plugin.onItemDespawned(new ItemDespawned(drop.getTile(), drop.getItem()));
		long after = System.nanoTime();
		long deadline = plugin.getDisplay().undimUntilNanos;
		assertTrue(deadline >= before + 5_000_000_000L);
		assertTrue(deadline <= after + 5_000_000_000L);
		assertTrue(messages().isEmpty());
		tick();
		assertEquals(deadline, plugin.getDisplay().undimUntilNanos);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(7);
		tick();
		assertEquals(List.of("Restore prayer"), messages());
	}

	@Test
	public void zeroPickupDelayDimsImmediately()
	{
		when(config.pickupDimDelay()).thenReturn(0);
		ItemSpawned drop = spawnCoins();
		plugin.onItemDespawned(new ItemDespawned(drop.getTile(), drop.getItem()));
		assertEquals(0, plugin.getDisplay().undimUntilNanos);
	}

	@Test
	public void leavingDropRangeDoesNotStartPickupDelay()
	{
		spawnCoins();
		when(player.getWorldLocation()).thenReturn(new WorldPoint(3300, 3300, 0));
		tick();
		assertTrue(messages().isEmpty());
		assertEquals(0, plugin.getDisplay().undimUntilNanos);
	}

	@Test
	public void worldHopClearsPickupDelay()
	{
		ItemSpawned drop = spawnCoins();
		plugin.onItemDespawned(new ItemDespawned(drop.getTile(), drop.getItem()));
		assertTrue(plugin.getDisplay().undimUntilNanos > 0);
		GameStateChanged change = new GameStateChanged();
		change.setGameState(GameState.HOPPING);
		plugin.onGameStateChanged(change);
		tick();
		assertEquals(0, plugin.getDisplay().undimUntilNanos);
	}

	@Test
	public void alertsNotifyOnceWhenTheyStartUsingTheirOwnNotification()
	{
		Notification prayerNotification = Notification.ON.withEnabled(true);
		when(config.prayerNotification()).thenReturn(prayerNotification);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(0);
		tick();
		tick();
		verify(notifier, times(1)).notify(prayerNotification, "Restore prayer");
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(50);
		tick();
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(0);
		tick();
		verify(notifier, times(2)).notify(prayerNotification, "Restore prayer");
	}

	@Test
	public void disabledNotificationsAreNotSent()
	{
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(0);
		tick();
		assertEquals(List.of("Restore prayer"), messages());
		verifyNoInteractions(notifier);
	}

	@Test
	public void dropsNotifyByDefault()
	{
		spawnCoins();
		verify(notifier).notify(Notification.ON, "Pick up Coins");
	}

	@Test
	public void loadingScreensAndPausingDoNotRepeatNotifications()
	{
		when(config.prayerNotification()).thenReturn(Notification.ON);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(0);
		tick();
		GameStateChanged loading = new GameStateChanged();
		loading.setGameState(GameState.LOADING);
		plugin.onGameStateChanged(loading);
		tick();
		ArgumentCaptor<HotkeyListener> listener = ArgumentCaptor.forClass(HotkeyListener.class);
		verify(keyManager).registerKeyListener(listener.capture());
		listener.getValue().hotkeyPressed();
		listener.getValue().hotkeyPressed();
		verify(notifier, times(1)).notify(Notification.ON, "Restore prayer");
	}

	@Test
	public void finishingTheSlayerTaskPausesWhenEnabled()
	{
		when(config.prayerNotification()).thenReturn(Notification.ON);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(0);
		when(client.getVarpValue(VarPlayerID.SLAYER_COUNT)).thenReturn(1);
		tickAt(0);
		when(client.getVarpValue(VarPlayerID.SLAYER_COUNT)).thenReturn(0);
		tickAt(1);
		assertTrue(plugin.getDisplay().visible);
		when(config.slayerPause()).thenReturn(true);
		when(client.getVarpValue(VarPlayerID.SLAYER_COUNT)).thenReturn(5);
		tickAt(2);
		when(client.getVarpValue(VarPlayerID.SLAYER_COUNT)).thenReturn(0);
		tickAt(3);
		assertFalse(plugin.getDisplay().visible);
		tickAt(4);
		assertFalse(plugin.getDisplay().visible);
		ArgumentCaptor<HotkeyListener> listener = ArgumentCaptor.forClass(HotkeyListener.class);
		verify(keyManager).registerKeyListener(listener.capture());
		listener.getValue().hotkeyPressed();
		assertEquals(List.of("Restore prayer"), messages());
	}

	@Test
	public void worldHopDiscardsOldDrops()
	{
		spawnCoins();
		when(client.getGameState()).thenReturn(GameState.HOPPING);
		GameStateChanged change = new GameStateChanged();
		change.setGameState(GameState.HOPPING);
		plugin.onGameStateChanged(change);
		assertFalse(plugin.getDisplay().visible);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		tick();
		assertTrue(messages().isEmpty());
	}

	@Test
	public void hotkeyPausesAlertsAndUnpausingRechecksThem()
	{
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(0);
		tick();
		ArgumentCaptor<HotkeyListener> listener = ArgumentCaptor.forClass(HotkeyListener.class);
		verify(keyManager).registerKeyListener(listener.capture());
		listener.getValue().hotkeyPressed();
		assertFalse(plugin.getDisplay().visible);
		listener.getValue().hotkeyPressed();
		assertEquals(List.of("Restore prayer"), messages());
	}

	@Test
	public void shutdownRemovesOverlays()
	{
		spawnCoins();
		plugin.shutDown();
		assertFalse(plugin.getDisplay().visible);
		verify(overlayManager).remove(overlay);
		verify(overlayManager).remove(textOverlay);
	}

	@Test
	public void supplyModeOnlyAlertsWhileCarryingMatchingItems()
	{
		when(config.boostMode()).thenReturn(AfkingToolkitConfig.Trigger.SUPPLIES);
		when(client.getBoostedSkillLevel(Skill.STRENGTH)).thenReturn(99);
		carry("Ranging potion(4)");
		tick();
		assertTrue(messages().isEmpty());
		carry("Ranging potion(4)", "Super combat potion(2)");
		tick();
		assertEquals(List.of("Boost strength"), messages());
	}

	@Test
	public void boostThresholdIsRelativeToTheBaseLevel()
	{
		when(config.boostLevelsAbove()).thenReturn(5);
		when(client.getRealSkillLevel(Skill.STRENGTH)).thenReturn(70);
		when(client.getBoostedSkillLevel(Skill.STRENGTH)).thenReturn(76);
		tick();
		assertTrue(messages().isEmpty());
		when(client.getBoostedSkillLevel(Skill.STRENGTH)).thenReturn(75);
		tick();
		assertEquals(List.of("Boost strength"), messages());
	}

	@Test
	public void fromSuppliesWatchesEveryStatTheCarriedItemsBoost()
	{
		when(config.combatStat()).thenReturn(AfkingToolkitConfig.CombatStat.SUPPLIES);
		when(config.showBoost()).thenReturn(true);
		when(client.getBoostedSkillLevel(Skill.ATTACK)).thenReturn(118);
		when(client.getBoostedSkillLevel(Skill.STRENGTH)).thenReturn(118);
		when(client.getBoostedSkillLevel(Skill.DEFENCE)).thenReturn(118);
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(99);
		tick();
		assertTrue(messages().isEmpty());
		assertTrue(plugin.getDisplay().status.isEmpty());
		carry("Super combat potion(4)");
		tick();
		assertTrue(messages().isEmpty());
		assertEquals(List.of("Strength: 118", "Attack: 118", "Defence: 118"), plugin.getDisplay().status);
		when(client.getBoostedSkillLevel(Skill.DEFENCE)).thenReturn(105);
		tick();
		assertEquals(List.of("Boost defence"), messages());
		when(client.getBoostedSkillLevel(Skill.ATTACK)).thenReturn(105);
		tick();
		assertEquals(List.of("Boost combat stats"), messages());
		carry("Imbued heart");
		tick();
		assertEquals(List.of("Boost magic"), messages());
	}

	@Test
	public void notedSuppliesDoNotCount()
	{
		when(config.poisonMode()).thenReturn(AfkingToolkitConfig.Trigger.SUPPLIES);
		when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(0);
		ItemComposition noted = composition(nextItemId, "Antidote++(4)");
		when(noted.getNote()).thenReturn(799);
		inventory(new Item(nextItemId++, 10));
		tick();
		assertTrue(messages().isEmpty());
		carry("Antidote++(4)");
		tick();
		assertEquals(List.of("Drink anti-poison"), messages());
	}

	@Test
	public void healthSupplyModeUsesFood()
	{
		when(config.healthMode()).thenReturn(AfkingToolkitConfig.Trigger.SUPPLIES);
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(20);
		tick();
		assertTrue(messages().isEmpty());
		ItemComposition shark = composition(nextItemId, "Shark");
		when(shark.getInventoryActions()).thenReturn(new String[]{"Eat", null, null, "Drop"});
		inventory(new Item(nextItemId++, 1));
		tick();
		assertEquals(List.of("Restore health"), messages());
	}

	@Test
	public void nearbyCannonModeIgnoresADistantCannon()
	{
		when(config.cannonMode()).thenReturn(AfkingToolkitConfig.CannonTrigger.NEARBY);
		when(config.cannonRange()).thenReturn(10);
		when(client.getVarpValue(VarPlayerID.DROPCANNON)).thenReturn(4);
		when(client.getVarpValue(VarPlayerID.OWNEDMCANNON)).thenReturn((3200 << 14) | 3210);
		tick();
		assertEquals(List.of("Reload cannon"), messages());
		when(client.getVarpValue(VarPlayerID.OWNEDMCANNON)).thenReturn((3200 << 14) | 3211);
		tick();
		assertTrue(messages().isEmpty());
		assertTrue(plugin.getDisplay().status.isEmpty());
	}

	@Test
	public void goadingAndPrayerRegenerationAlertWhileTheirTimersAreOff()
	{
		carry("Goading potion(4)", "Prayer regeneration potion(3)");
		tick();
		assertEquals(List.of("Drink goading potion", "Drink prayer regeneration"), messages());
		when(client.getVarbitValue(VarbitID.GOADING_POTION_TIMER)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.PRAYER_REGENERATION_POTION_TIMER)).thenReturn(40);
		tick();
		assertTrue(messages().isEmpty());
		when(config.goadingMode()).thenReturn(AfkingToolkitConfig.Trigger.OFF);
		when(client.getVarbitValue(VarbitID.GOADING_POTION_TIMER)).thenReturn(0);
		tick();
		assertTrue(messages().isEmpty());
	}

	@Test
	public void braceletAlertNamesTheSpareAndClearsOnceWorn()
	{
		carry("Bracelet of slaughter");
		tick();
		assertEquals(List.of("Equip bracelet of slaughter"), messages());
		composition(nextItemId, "Bracelet of slaughter");
		ItemContainer worn = mock(ItemContainer.class);
		when(worn.getItem(EquipmentInventorySlot.GLOVES.getSlotIdx())).thenReturn(new Item(nextItemId++, 1));
		when(client.getItemContainer(InventoryID.WORN)).thenReturn(worn);
		tick();
		assertTrue(messages().isEmpty());
	}

	@Test
	public void idleAlertStartsAfterExperienceStopsAndClearsOnTheNextDrop()
	{
		plugin.onStatChanged(new StatChanged(Skill.FISHING, 1000, 50, 50));
		tick();
		assertTrue(messages().isEmpty());
		plugin.onStatChanged(new StatChanged(Skill.FISHING, 1050, 50, 50));
		when(client.getTickCount()).thenReturn(49);
		tick();
		assertTrue(messages().isEmpty());
		when(client.getTickCount()).thenReturn(50);
		tick();
		assertEquals(List.of("Idle"), messages());
		plugin.onStatChanged(new StatChanged(Skill.FISHING, 1100, 50, 50));
		assertTrue(messages().isEmpty());
	}

	@Test
	public void prayerTimerShowsRemainingDurationOnlyWhenPrayerDisplayIsOnScreen()
	{
		when(config.showPrayer()).thenReturn(true);
		when(config.showPrayerTimer()).thenReturn(true);
		tick();
		assertEquals(List.of("Prayer: 99"), plugin.getDisplay().status);

		when(client.isPrayerActive(Prayer.PROTECT_FROM_MELEE)).thenReturn(true);
		VarbitChanged prayerToggle = new VarbitChanged();
		prayerToggle.setVarbitId(Prayer.PROTECT_FROM_MELEE.getVarbit());
		prayerToggle.setValue(1);
		plugin.onVarbitChanged(prayerToggle);
		assertEquals(List.of("Prayer: 99 (4:57)"), plugin.getDisplay().status);

		ItemEquipmentStats equipStats = ItemEquipmentStats.builder().prayer(30).build();
		ItemStats itemStats = new ItemStats(false, 0, 0, equipStats);
		when(itemManager.getItemStats(10400)).thenReturn(itemStats);
		ItemContainer worn = mock(ItemContainer.class);
		when(worn.getItems()).thenReturn(new Item[] { new Item(10400, 1) });
		when(client.getItemContainer(InventoryID.WORN)).thenReturn(worn);
		plugin.onItemContainerChanged(new ItemContainerChanged(InventoryID.WORN, worn));
		assertEquals(List.of("Prayer: 99 (9:54)"), plugin.getDisplay().status);

		when(config.showPrayer()).thenReturn(false);
		tick();
		assertTrue(plugin.getDisplay().status.isEmpty());

		when(config.showPrayer()).thenReturn(true);
		when(config.prayerMode()).thenReturn(AfkingToolkitConfig.Trigger.OFF);
		tick();
		assertTrue(plugin.getDisplay().status.isEmpty());
	}

	@Test
	public void nmzAbsorptionOnlyTriggersAndDisplaysInsideNightmareZone()
	{
		when(config.showAbsorption()).thenReturn(true);
		carry("Absorption (4)");
		tick();
		assertTrue(messages().isEmpty());
		assertTrue(plugin.getDisplay().status.isEmpty());

		WorldView world = mock(WorldView.class);
		when(world.getMapRegions()).thenReturn(new int[] { 9033 });
		when(client.getTopLevelWorldView()).thenReturn(world);
		// Plane 0 in region 9033 is KBD lair, not NMZ
		tick();
		assertTrue(messages().isEmpty());
		assertTrue(plugin.getDisplay().status.isEmpty());

		when(player.getWorldLocation()).thenReturn(new WorldPoint(2272, 4695, 3));
		when(client.getVarbitValue(VarbitID.NZONE_ABSORB_POTION_EFFECTS)).thenReturn(50);
		tick();
		assertEquals(List.of("Drink absorption"), messages());
		assertEquals(List.of("Absorption: 50"), plugin.getDisplay().status);

		when(client.getVarbitValue(VarbitID.NZONE_ABSORB_POTION_EFFECTS)).thenReturn(250);
		VarbitChanged absorptionChanged = new VarbitChanged();
		absorptionChanged.setVarbitId(VarbitID.NZONE_ABSORB_POTION_EFFECTS);
		absorptionChanged.setValue(250);
		plugin.onVarbitChanged(absorptionChanged);
		assertTrue(messages().isEmpty());
		assertEquals(List.of("Absorption: 250"), plugin.getDisplay().status);

		when(config.absorptionMode()).thenReturn(AfkingToolkitConfig.Trigger.OFF);
		tick();
		assertTrue(messages().isEmpty());
		assertTrue(plugin.getDisplay().status.isEmpty());
	}

	@Test
	public void aggressionTimerAlertsOnExpiryResetsOnMovementAndFiltersNpcs()
	{
		when(config.aggressionEnabled()).thenReturn(true);
		when(config.showAggression()).thenReturn(true);
		tickAt(10);
		assertTrue(messages().isEmpty());
		assertEquals(List.of("Aggro: uncalibrated"), plugin.getDisplay().status);

		// Teleport >40 tiles to calibrate
		when(player.getWorldLocation()).thenReturn(new WorldPoint(3700, 3800, 0));
		tickAt(20);
		assertTrue(messages().isEmpty());
		assertEquals(List.of("Aggro: 10:00"), plugin.getDisplay().status);

		tickAt(1019);
		assertTrue(messages().isEmpty());
		assertEquals(List.of("Aggro: 0:01"), plugin.getDisplay().status);

		tickAt(1020);
		assertEquals(List.of("Reset aggression"), messages());

		// Walk >10 tiles away to reset aggression
		when(player.getWorldLocation()).thenReturn(new WorldPoint(3700, 3812, 0));
		tickAt(1025);
		assertTrue(messages().isEmpty());
		assertEquals(List.of("Aggro: 10:00"), plugin.getDisplay().status);

		// Configure NPC filter: inactive until a matching NPC is present
		when(config.aggressionNpcs()).thenReturn("Ammonite Crab");
		ConfigChanged npcFilterChange = new ConfigChanged();
		npcFilterChange.setGroup(AfkingToolkitConfig.GROUP);
		npcFilterChange.setKey("aggressionNpcs");
		plugin.onConfigChanged(npcFilterChange);
		assertTrue(plugin.getDisplay().status.isEmpty());

		NPC crab = mock(NPC.class);
		when(crab.getName()).thenReturn("Ammonite Crab");
		plugin.onNpcSpawned(new NpcSpawned(crab));
		assertEquals(List.of("Aggro: 10:00"), plugin.getDisplay().status);

		plugin.onNpcDespawned(new NpcDespawned(crab));
		assertTrue(plugin.getDisplay().status.isEmpty());
	}

	private void tickAt(int tick)
	{
		when(client.getTickCount()).thenReturn(tick);
		tick();
	}

	private void carry(String... names)
	{
		Item[] items = new Item[names.length];
		for (int i = 0; i < names.length; i++)
		{
			composition(nextItemId, names[i]);
			items[i] = new Item(nextItemId++, 1);
		}
		inventory(items);
	}

	private ItemComposition composition(int id, String name)
	{
		ItemComposition definition = mock(ItemComposition.class);
		when(definition.getName()).thenReturn(name);
		when(definition.getNote()).thenReturn(-1);
		when(itemManager.getItemComposition(id)).thenReturn(definition);
		return definition;
	}

	private void inventory(Item... items)
	{
		ItemContainer inventory = mock(ItemContainer.class);
		when(inventory.getItems()).thenReturn(items);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
	}

	private ItemSpawned spawnCoins()
	{
		when(config.dropNames()).thenReturn("Coin*");
		ConfigChanged configChange = new ConfigChanged();
		configChange.setGroup(AfkingToolkitConfig.GROUP);
		configChange.setKey("dropNames");
		plugin.onConfigChanged(configChange);
		TileItem item = mock(TileItem.class);
		when(item.getId()).thenReturn(995);
		when(item.getQuantity()).thenReturn(10);
		when(item.getOwnership()).thenReturn(TileItem.OWNERSHIP_SELF);
		Tile tile = mock(Tile.class);
		when(tile.getWorldLocation()).thenReturn(new WorldPoint(3200, 3200, 0));
		ItemComposition definition = mock(ItemComposition.class);
		when(definition.getName()).thenReturn("Coins");
		when(itemManager.getItemComposition(995)).thenReturn(definition);
		ItemSpawned event = new ItemSpawned(tile, item);
		plugin.onItemSpawned(event);
		return event;
	}

	private void tick() { plugin.onGameTick(new GameTick()); }

	private List<String> messages()
	{
		return plugin.getDisplay().alerts.stream().map(alert -> alert.message).collect(Collectors.toList());
	}
}
