package com.afkingtoolkit;

import java.awt.Color;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import net.runelite.api.Skill;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Notification;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(AfkingToolkitConfig.GROUP)
public interface AfkingToolkitConfig extends Config
{
	String GROUP = "afkingtoolkit";

	enum AlertStyle
	{
		FLASH("Flash"), SOLID("Solid");

		private final String label;

		AlertStyle(String label) { this.label = label; }

		@Override
		public String toString() { return label; }
	}

	enum Trigger
	{
		OFF("Off"), ALWAYS("Always"), SUPPLIES("With supplies");

		private final String label;

		Trigger(String label) { this.label = label; }

		@Override
		public String toString() { return label; }
	}

	enum CannonTrigger
	{
		OFF("Off"), ANYWHERE("Anywhere"), NEARBY("Nearby");

		private final String label;

		CannonTrigger(String label) { this.label = label; }

		@Override
		public String toString() { return label; }
	}

	enum CombatStat
	{
		SUPPLIES(null), STRENGTH(Skill.STRENGTH), ATTACK(Skill.ATTACK), DEFENCE(Skill.DEFENCE),
		RANGED(Skill.RANGED), MAGIC(Skill.MAGIC);

		/** Null for {@link #SUPPLIES}, which watches whatever the carried supplies boost. */
		final Skill skill;

		CombatStat(Skill skill) { this.skill = skill; }

		@Override
		public String toString() { return skill == null ? "From supplies" : skill.getName(); }
	}

	@ConfigSection(name = "Display", description = "", position = 0)
	String display = "display";

	@ConfigSection(name = "Combat boost", description = "", position = 1, closedByDefault = true)
	String boost = "boost";

	@ConfigSection(name = "Poison protection", description = "", position = 2, closedByDefault = true)
	String poison = "poison";

	@ConfigSection(name = "Prayer", description = "", position = 3, closedByDefault = true)
	String prayer = "prayer";

	@ConfigSection(name = "Health", description = "", position = 4, closedByDefault = true)
	String health = "health";

	@ConfigSection(name = "Cannon", description = "", position = 5, closedByDefault = true)
	String cannon = "cannon";

	@ConfigSection(name = "Drops", description = "", position = 6, closedByDefault = true)
	String drops = "drops";

	@ConfigSection(name = "Goading potion", description = "", position = 7, closedByDefault = true)
	String goading = "goading";

	@ConfigSection(name = "Prayer regeneration", description = "", position = 8, closedByDefault = true)
	String prayerRegeneration = "prayerRegeneration";

	@ConfigSection(name = "Slayer bracelet", description = "Expeditious bracelet and bracelet of slaughter.", position = 9, closedByDefault = true)
	String bracelet = "bracelet";

	@ConfigSection(name = "Slayer task", description = "", position = 10, closedByDefault = true)
	String slayer = "slayer";

	@ConfigSection(name = "Idle", description = "", position = 11, closedByDefault = true)
	String idle = "idle";

	@ConfigSection(name = "NMZ absorption", description = "", position = 12, closedByDefault = true)
	String absorption = "absorption";

	@ConfigSection(name = "Aggression", description = "", position = 13, closedByDefault = true)
	String aggression = "aggression";

	@ConfigItem(keyName = "dimEnabled", name = "Dim screen", description = "", section = display, position = 0)
	default boolean dimEnabled() { return true; }

	@Range(min = 0, max = 255)
	@ConfigItem(keyName = "dimOpacity", name = "Dim opacity", description = "0 is clear; 255 is opaque.", section = display, position = 1)
	default int dimOpacity() { return 200; }

	@Range(min = 0, max = 255)
	@ConfigItem(keyName = "alertOpacity", name = "Alert opacity", description = "0 is clear; 255 is opaque.", section = display, position = 2)
	default int alertOpacity() { return 100; }

	@Range(min = 300, max = 3000)
	@Units(Units.MILLISECONDS)
	@ConfigItem(keyName = "flashPeriod", name = "Flash interval", description = "Time for one full flash cycle.", section = display, position = 3)
	default int flashPeriod() { return 1200; }

	@Range(min = 1, max = 10)
	@Units(Units.SECONDS)
	@ConfigItem(keyName = "alertRotation", name = "Cycle alerts every", description = "When more than one alert is active.", section = display, position = 4)
	default int alertRotation() { return 3; }

	@Range(min = 12, max = 48)
	@ConfigItem(keyName = "textSize", name = "Text size", description = "", section = display, position = 5)
	default int textSize() { return 24; }

	@ConfigItem(keyName = "showAlertText", name = "Show alert text", description = "", section = display, position = 6)
	default boolean showAlertText() { return true; }

	@ConfigItem(keyName = "pauseKey", name = "Pause hotkey", description = "Pauses the overlay and notifications.", section = display, position = 7)
	default Keybind pauseKey() { return new Keybind(KeyEvent.VK_D, InputEvent.CTRL_DOWN_MASK | InputEvent.ALT_DOWN_MASK); }

	@ConfigItem(keyName = "boostMode", name = "Alert when", description = "Off, always, or only while you carry potions or hearts that boost the stat.", section = boost, position = 0)
	default Trigger boostMode() { return Trigger.SUPPLIES; }

	@ConfigItem(keyName = "combatStat", name = "Stat", description = "From supplies watches every stat boosted by the potions or hearts you carry.", section = boost, position = 1)
	default CombatStat combatStat() { return CombatStat.SUPPLIES; }

	@Range(min = 0, max = 30)
	@ConfigItem(keyName = "boostLevelsAbove", name = "Alert at or below", description = "Levels above your base level. For example, 5 alerts once the boost has worn down to +5 or less.", section = boost, position = 2)
	default int boostLevelsAbove() { return 10; }

	@ConfigItem(keyName = "boostColor", name = "Colour", description = "", section = boost, position = 3)
	default Color boostColor() { return new Color(60, 210, 100); }

	@ConfigItem(keyName = "boostStyle", name = "Style", description = "", section = boost, position = 4)
	default AlertStyle boostStyle() { return AlertStyle.FLASH; }

	@ConfigItem(keyName = "showBoost", name = "Show current level", description = "", section = boost, position = 5)
	default boolean showBoost() { return false; }

	@ConfigItem(keyName = "poisonMode", name = "Alert when", description = "Off, always, or only while you carry an antipoison, antidote or anti-venom.", section = poison, position = 0)
	default Trigger poisonMode() { return Trigger.SUPPLIES; }

	@ConfigItem(keyName = "poisonOnlyWhenPoisoned", name = "Only when poisoned", description = "Alerts only while you are poisoned or venomed. When off, alerts whenever poison protection is missing.", section = poison, position = 1)
	default boolean poisonOnlyWhenPoisoned() { return false; }

	@ConfigItem(keyName = "poisonColor", name = "Colour", description = "", section = poison, position = 2)
	default Color poisonColor() { return new Color(235, 65, 65); }

	@ConfigItem(keyName = "poisonStyle", name = "Style", description = "", section = poison, position = 3)
	default AlertStyle poisonStyle() { return AlertStyle.FLASH; }

	@ConfigItem(keyName = "showPoison", name = "Show protection timer", description = "An estimate until the next poison-state update is observed.", section = poison, position = 4)
	default boolean showPoison() { return false; }

	@ConfigItem(keyName = "prayerMode", name = "Alert when", description = "Off, always, or only while you carry prayer or super restore potions.", section = prayer, position = 0)
	default Trigger prayerMode() { return Trigger.SUPPLIES; }

	@Range(min = 0, max = 99)
	@ConfigItem(keyName = "prayerThreshold", name = "Alert at or below", description = "", section = prayer, position = 1)
	default int prayerThreshold() { return 30; }

	@ConfigItem(keyName = "prayerColor", name = "Colour", description = "", section = prayer, position = 2)
	default Color prayerColor() { return new Color(60, 200, 240); }

	@ConfigItem(keyName = "prayerStyle", name = "Style", description = "", section = prayer, position = 3)
	default AlertStyle prayerStyle() { return AlertStyle.FLASH; }

	@ConfigItem(keyName = "showPrayer", name = "Show prayer points", description = "", section = prayer, position = 4)
	default boolean showPrayer() { return false; }

	@ConfigItem(keyName = "showPrayerTimer", name = "Show time remaining", description = "Estimated time until prayer points reach 0 while prayer points are shown.", section = prayer, position = 5)
	default boolean showPrayerTimer() { return false; }

	@ConfigItem(keyName = "healthMode", name = "Alert when", description = "Off, always, or only while you carry food.", section = health, position = 0)
	default Trigger healthMode() { return Trigger.ALWAYS; }

	@Range(min = 1, max = 99)
	@ConfigItem(keyName = "healthThreshold", name = "Alert at or below", description = "", section = health, position = 1)
	default int healthThreshold() { return 30; }

	@ConfigItem(keyName = "healthColor", name = "Colour", description = "", section = health, position = 2)
	default Color healthColor() { return new Color(255, 80, 130); }

	@ConfigItem(keyName = "healthStyle", name = "Style", description = "", section = health, position = 3)
	default AlertStyle healthStyle() { return AlertStyle.FLASH; }

	@ConfigItem(keyName = "showHealth", name = "Show hitpoints", description = "", section = health, position = 4)
	default boolean showHealth() { return false; }

	@ConfigItem(keyName = "cannonMode", name = "Alert when", description = "Off, whenever your cannon is placed, or only while it is placed nearby.", section = cannon, position = 0)
	default CannonTrigger cannonMode() { return CannonTrigger.NEARBY; }

	@ConfigItem(keyName = "cannonAmmoAlert", name = "Ammo alert", description = "", section = cannon, position = 1)
	default boolean cannonAmmoAlert() { return true; }

	@Range(min = 0, max = 59)
	@ConfigItem(keyName = "cannonThreshold", name = "Alert at or below", description = "Cannonballs remaining in your cannon.", section = cannon, position = 2)
	default int cannonThreshold() { return 5; }

	@ConfigItem(keyName = "cannonRepairAlert", name = "Repair alert", description = "", section = cannon, position = 3)
	default boolean cannonRepairAlert() { return true; }

	@ConfigItem(keyName = "cannonColor", name = "Colour", description = "", section = cannon, position = 4)
	default Color cannonColor() { return new Color(0x777777); }

	@ConfigItem(keyName = "cannonStyle", name = "Style", description = "", section = cannon, position = 5)
	default AlertStyle cannonStyle() { return AlertStyle.FLASH; }

	@ConfigItem(keyName = "showCannon", name = "Show cannonballs", description = "", section = cannon, position = 6)
	default boolean showCannon() { return true; }

	@ConfigItem(keyName = "cannonPrefix", name = "Prefix", description = "Leave empty to show only the number.", section = cannon, position = 7)
	default String cannonPrefix() { return ""; }

	@Range(min = 1, max = 64)
	@ConfigItem(keyName = "cannonRange", name = "Nearby range", description = "How close your cannon must be when set to 'Nearby'.", section = cannon, position = 8)
	default int cannonRange() { return 15; }

	@ConfigItem(keyName = "dropsEnabled", name = "Enabled", description = "", section = drops, position = 0)
	default boolean dropsEnabled() { return true; }

	@ConfigItem(keyName = "dropNames", name = "Item names", description = "Semicolon-separated item names, not case-sensitive. Use * as a wildcard, e.g. Dragon bones; Clue scroll*; *rune.", section = drops, position = 1)
	default String dropNames() { return ""; }

	@Range(min = 1, max = 64)
	@ConfigItem(keyName = "dropRange", name = "Range in tiles", description = "", section = drops, position = 2)
	default int dropRange() { return 20; }

	@ConfigItem(keyName = "ownDropsOnly", name = "Only my drops", description = "Includes group-owned drops.", section = drops, position = 3)
	default boolean ownDropsOnly() { return false; }

	@ConfigItem(keyName = "dropColor", name = "Colour", description = "", section = drops, position = 4)
	default Color dropColor() { return new Color(255, 220, 50); }

	@ConfigItem(keyName = "dropStyle", name = "Style", description = "", section = drops, position = 5)
	default AlertStyle dropStyle() { return AlertStyle.FLASH; }

	@Range(min = 0, max = 30)
	@Units(Units.SECONDS)
	@ConfigItem(keyName = "pickupDimDelay", name = "Pickup dim delay", description = "Time to reposition after picking up a tracked drop. Set to 0 to dim immediately.", section = drops, position = 9)
	default int pickupDimDelay() { return 3; }

	@ConfigItem(keyName = "goadingMode", name = "Alert when", description = "Off, always, or only while you carry goading potions.", section = goading, position = 0)
	default Trigger goadingMode() { return Trigger.SUPPLIES; }

	@ConfigItem(keyName = "goadingColor", name = "Colour", description = "", section = goading, position = 1)
	default Color goadingColor() { return new Color(200, 120, 40); }

	@ConfigItem(keyName = "goadingStyle", name = "Style", description = "", section = goading, position = 2)
	default AlertStyle goadingStyle() { return AlertStyle.FLASH; }

	@ConfigItem(keyName = "prayerRegenerationMode", name = "Alert when", description = "Off, always, or only while you carry prayer regeneration potions.", section = prayerRegeneration, position = 0)
	default Trigger prayerRegenerationMode() { return Trigger.SUPPLIES; }

	@ConfigItem(keyName = "prayerRegenerationColor", name = "Colour", description = "", section = prayerRegeneration, position = 1)
	default Color prayerRegenerationColor() { return new Color(150, 110, 230); }

	@ConfigItem(keyName = "prayerRegenerationStyle", name = "Style", description = "", section = prayerRegeneration, position = 2)
	default AlertStyle prayerRegenerationStyle() { return AlertStyle.FLASH; }

	@ConfigItem(keyName = "braceletMode", name = "Alert when", description = "Alerts while you are not wearing one. Off, always, or only while you carry a spare.", section = bracelet, position = 0)
	default Trigger braceletMode() { return Trigger.SUPPLIES; }

	@ConfigItem(keyName = "braceletColor", name = "Colour", description = "", section = bracelet, position = 1)
	default Color braceletColor() { return new Color(170, 60, 60); }

	@ConfigItem(keyName = "braceletStyle", name = "Style", description = "", section = bracelet, position = 2)
	default AlertStyle braceletStyle() { return AlertStyle.FLASH; }

	@ConfigItem(keyName = "slayerPause", name = "Pause when task ends", description = "Pauses the overlay and notifications when your task count reaches zero, whether you finished or skipped the task. Press the pause hotkey to resume.", section = slayer, position = 0)
	default boolean slayerPause() { return false; }

	@ConfigItem(keyName = "idleEnabled", name = "Enabled", description = "Alerts when you stop gaining experience. Waits for your first experience drop after logging in.", section = idle, position = 0)
	default boolean idleEnabled() { return true; }

	@Range(min = 1, max = 600)
	@Units(Units.SECONDS)
	@ConfigItem(keyName = "idleSeconds", name = "Alert after", description = "Time without gaining any experience.", section = idle, position = 1)
	default int idleSeconds() { return 30; }

	@ConfigItem(keyName = "idleColor", name = "Colour", description = "", section = idle, position = 2)
	default Color idleColor() { return new Color(240, 240, 240); }

	@ConfigItem(keyName = "idleStyle", name = "Style", description = "", section = idle, position = 3)
	default AlertStyle idleStyle() { return AlertStyle.FLASH; }

	@ConfigItem(keyName = "absorptionMode", name = "Alert when", description = "Off, always, or only while you carry absorption potions in Nightmare Zone.", section = absorption, position = 0)
	default Trigger absorptionMode() { return Trigger.SUPPLIES; }

	@Range(min = 0, max = 1000)
	@ConfigItem(keyName = "absorptionThreshold", name = "Alert at or below", description = "Absorption points remaining.", section = absorption, position = 1)
	default int absorptionThreshold() { return 50; }

	@ConfigItem(keyName = "absorptionColor", name = "Colour", description = "", section = absorption, position = 2)
	default Color absorptionColor() { return new Color(170, 210, 230); }

	@ConfigItem(keyName = "absorptionStyle", name = "Style", description = "", section = absorption, position = 3)
	default AlertStyle absorptionStyle() { return AlertStyle.FLASH; }

	@ConfigItem(keyName = "showAbsorption", name = "Show absorption", description = "", section = absorption, position = 4)
	default boolean showAbsorption() { return false; }

	@ConfigItem(keyName = "aggressionEnabled", name = "Enabled", description = "Alerts when the 10-minute NPC aggression timer expires. Teleport or enter a new area to calibrate.", section = aggression, position = 0)
	default boolean aggressionEnabled() { return false; }

	@ConfigItem(keyName = "aggressionNpcs", name = "NPC names", description = "Optional semicolon-separated NPC names, not case-sensitive. Use * as a wildcard, e.g. Ammonite Crab; *crab.", section = aggression, position = 1)
	default String aggressionNpcs() { return ""; }

	@Range(min = 0, max = 300)
	@Units(Units.SECONDS)
	@ConfigItem(keyName = "aggressionThreshold", name = "Alert at or below", description = "Seconds remaining before aggression expires. Set to 0 to alert once it expires.", section = aggression, position = 2)
	default int aggressionThreshold() { return 0; }

	@ConfigItem(keyName = "aggressionColor", name = "Colour", description = "", section = aggression, position = 3)
	default Color aggressionColor() { return new Color(255, 140, 50); }

	@ConfigItem(keyName = "aggressionStyle", name = "Style", description = "", section = aggression, position = 4)
	default AlertStyle aggressionStyle() { return AlertStyle.FLASH; }

	@ConfigItem(keyName = "showAggression", name = "Show timer", description = "", section = aggression, position = 5)
	default boolean showAggression() { return false; }

	@ConfigItem(keyName = "healthNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = health, position = 99)
	default Notification healthNotification() { return Notification.OFF; }

	@ConfigItem(keyName = "prayerNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = prayer, position = 99)
	default Notification prayerNotification() { return Notification.OFF; }

	@ConfigItem(keyName = "poisonNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = poison, position = 99)
	default Notification poisonNotification() { return Notification.OFF; }

	@ConfigItem(keyName = "boostNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = boost, position = 99)
	default Notification boostNotification() { return Notification.OFF; }

	@ConfigItem(keyName = "cannonNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = cannon, position = 99)
	default Notification cannonNotification() { return Notification.OFF; }

	@ConfigItem(keyName = "dropNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = drops, position = 99)
	default Notification dropNotification() { return Notification.ON; }

	@ConfigItem(keyName = "goadingNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = goading, position = 99)
	default Notification goadingNotification() { return Notification.OFF; }

	@ConfigItem(keyName = "prayerRegenerationNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = prayerRegeneration, position = 99)
	default Notification prayerRegenerationNotification() { return Notification.OFF; }

	@ConfigItem(keyName = "braceletNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = bracelet, position = 99)
	default Notification braceletNotification() { return Notification.OFF; }

	@ConfigItem(keyName = "idleNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = idle, position = 99)
	default Notification idleNotification() { return Notification.OFF; }

	@ConfigItem(keyName = "absorptionNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = absorption, position = 99)
	default Notification absorptionNotification() { return Notification.OFF; }

	@ConfigItem(keyName = "aggressionNotification", name = "Notify", description = "Sends a notification when this alert starts.", section = aggression, position = 99)
	default Notification aggressionNotification() { return Notification.OFF; }
}
