package com.afkingtoolkit;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Prayer;
import net.runelite.api.gameval.VarbitID;

/**
 * Estimates remaining prayer duration from active prayers and worn prayer bonus.
 */
final class PrayerDrain
{
	private static final Map<Prayer, Integer> DRAIN_EFFECTS = new EnumMap<>(Prayer.class);
	private static final Set<Integer> VARBITS = new HashSet<>();

	static
	{
		DRAIN_EFFECTS.put(Prayer.THICK_SKIN, 1);
		DRAIN_EFFECTS.put(Prayer.BURST_OF_STRENGTH, 1);
		DRAIN_EFFECTS.put(Prayer.CLARITY_OF_THOUGHT, 1);
		DRAIN_EFFECTS.put(Prayer.SHARP_EYE, 1);
		DRAIN_EFFECTS.put(Prayer.MYSTIC_WILL, 1);
		DRAIN_EFFECTS.put(Prayer.ROCK_SKIN, 6);
		DRAIN_EFFECTS.put(Prayer.SUPERHUMAN_STRENGTH, 6);
		DRAIN_EFFECTS.put(Prayer.IMPROVED_REFLEXES, 6);
		DRAIN_EFFECTS.put(Prayer.RAPID_RESTORE, 1);
		DRAIN_EFFECTS.put(Prayer.RAPID_HEAL, 2);
		DRAIN_EFFECTS.put(Prayer.PROTECT_ITEM, 2);
		DRAIN_EFFECTS.put(Prayer.HAWK_EYE, 6);
		DRAIN_EFFECTS.put(Prayer.MYSTIC_LORE, 6);
		DRAIN_EFFECTS.put(Prayer.STEEL_SKIN, 12);
		DRAIN_EFFECTS.put(Prayer.ULTIMATE_STRENGTH, 12);
		DRAIN_EFFECTS.put(Prayer.INCREDIBLE_REFLEXES, 12);
		DRAIN_EFFECTS.put(Prayer.PROTECT_FROM_MAGIC, 12);
		DRAIN_EFFECTS.put(Prayer.PROTECT_FROM_MISSILES, 12);
		DRAIN_EFFECTS.put(Prayer.PROTECT_FROM_MELEE, 12);
		DRAIN_EFFECTS.put(Prayer.EAGLE_EYE, 12);
		DRAIN_EFFECTS.put(Prayer.MYSTIC_MIGHT, 12);
		DRAIN_EFFECTS.put(Prayer.RETRIBUTION, 3);
		DRAIN_EFFECTS.put(Prayer.REDEMPTION, 6);
		DRAIN_EFFECTS.put(Prayer.SMITE, 18);
		DRAIN_EFFECTS.put(Prayer.PRESERVE, 2);
		DRAIN_EFFECTS.put(Prayer.CHIVALRY, 12);
		DRAIN_EFFECTS.put(Prayer.DEADEYE, 12);
		DRAIN_EFFECTS.put(Prayer.MYSTIC_VIGOUR, 12);
		DRAIN_EFFECTS.put(Prayer.PIETY, 24);
		DRAIN_EFFECTS.put(Prayer.ZEAL, 24);
		DRAIN_EFFECTS.put(Prayer.RIGOUR, 24);
		DRAIN_EFFECTS.put(Prayer.AUGURY, 24);

		DRAIN_EFFECTS.put(Prayer.RP_REJUVENATION, 4);
		DRAIN_EFFECTS.put(Prayer.RP_ANCIENT_STRENGTH, 18);
		DRAIN_EFFECTS.put(Prayer.RP_ANCIENT_SIGHT, 18);
		DRAIN_EFFECTS.put(Prayer.RP_ANCIENT_WILL, 18);
		DRAIN_EFFECTS.put(Prayer.RP_PROTECT_ITEM, 18);
		DRAIN_EFFECTS.put(Prayer.RP_RUINOUS_GRACE, 1);
		DRAIN_EFFECTS.put(Prayer.RP_DAMPEN_MAGIC, 14);
		DRAIN_EFFECTS.put(Prayer.RP_DAMPEN_RANGED, 14);
		DRAIN_EFFECTS.put(Prayer.RP_DAMPEN_MELEE, 14);
		DRAIN_EFFECTS.put(Prayer.RP_TRINITAS, 22);
		DRAIN_EFFECTS.put(Prayer.RP_BERSERKER, 2);
		DRAIN_EFFECTS.put(Prayer.RP_PURGE, 18);
		DRAIN_EFFECTS.put(Prayer.RP_METABOLISE, 12);
		DRAIN_EFFECTS.put(Prayer.RP_REBUKE, 12);
		DRAIN_EFFECTS.put(Prayer.RP_VINDICATION, 9);
		DRAIN_EFFECTS.put(Prayer.RP_DECIMATE, 28);
		DRAIN_EFFECTS.put(Prayer.RP_ANNIHILATE, 28);
		DRAIN_EFFECTS.put(Prayer.RP_VAPORISE, 28);
		DRAIN_EFFECTS.put(Prayer.RP_FUMUS_VOW, 14);
		DRAIN_EFFECTS.put(Prayer.RP_UMBRA_VOW, 14);
		DRAIN_EFFECTS.put(Prayer.RP_CRUORS_VOW, 14);
		DRAIN_EFFECTS.put(Prayer.RP_GLACIES_VOW, 14);
		DRAIN_EFFECTS.put(Prayer.RP_WRATH, 3);
		DRAIN_EFFECTS.put(Prayer.RP_INTENSIFY, 28);

		for (Prayer prayer : Prayer.values())
		{
			VARBITS.add(prayer.getVarbit());
		}
		VARBITS.add(VarbitID.BR_INGAME);
		VARBITS.add(VarbitID.PRAYER_DEADEYE_UNLOCKED);
		VARBITS.add(VarbitID.PRAYER_MYSTIC_VIGOUR_UNLOCKED);
		VARBITS.add(VarbitID.PRAYER_ZEAL_UNLOCKED);
	}

	private PrayerDrain() { }

	static boolean isPrayerVarbit(int varbitId)
	{
		return VARBITS.contains(varbitId);
	}

	static int drainEffect(Client client)
	{
		boolean inLms = client.getVarbitValue(VarbitID.BR_INGAME) != 0;
		boolean deadeyeEnabled = !inLms && client.getVarbitValue(VarbitID.PRAYER_DEADEYE_UNLOCKED) != 0;
		boolean mysticVigourEnabled = !inLms && client.getVarbitValue(VarbitID.PRAYER_MYSTIC_VIGOUR_UNLOCKED) != 0;
		boolean zealEnabled = inLms || client.getVarbitValue(VarbitID.PRAYER_ZEAL_UNLOCKED) != 0;

		int total = 0;
		for (Prayer prayer : Prayer.values())
		{
			if (client.isPrayerActive(prayer) && isEnabled(prayer, deadeyeEnabled, mysticVigourEnabled, zealEnabled))
			{
				total += DRAIN_EFFECTS.getOrDefault(prayer, 0);
			}
		}
		return total;
	}

	private static boolean isEnabled(Prayer prayer, boolean deadeyeEnabled, boolean mysticVigourEnabled, boolean zealEnabled)
	{
		switch (prayer)
		{
			case EAGLE_EYE:
				return !deadeyeEnabled;
			case DEADEYE:
				return deadeyeEnabled;
			case MYSTIC_MIGHT:
				return !mysticVigourEnabled;
			case MYSTIC_VIGOUR:
				return mysticVigourEnabled;
			case PIETY:
				return !zealEnabled;
			case ZEAL:
				return zealEnabled;
			default:
				return true;
		}
	}

	static String status(int prayerPoints, int prayerBonus, int drainEffect, boolean showTimer)
	{
		if (!showTimer || drainEffect <= 0)
		{
			return "Prayer: " + prayerPoints;
		}
		return "Prayer: " + prayerPoints + " (" + formatTimeRemaining(prayerPoints, prayerBonus, drainEffect) + ")";
	}

	static String formatTimeRemaining(int prayerPoints, int prayerBonus, int drainEffect)
	{
		if (drainEffect <= 0)
		{
			return null;
		}
		int drainResistance = Math.max(1, 2 * prayerBonus + 60);
		double secondsLeft = Math.max(0, prayerPoints) * 0.6 * ((double) drainResistance / drainEffect);
		long totalSeconds = Math.max(0L, (long) secondsLeft);
		long hours = totalSeconds / 3600;
		long minutes = (totalSeconds % 3600) / 60;
		long seconds = totalSeconds % 60;
		if (hours > 0)
		{
			return String.format("%d:%02d:%02d", hours, minutes, seconds);
		}
		return String.format("%d:%02d", minutes, seconds);
	}
}
