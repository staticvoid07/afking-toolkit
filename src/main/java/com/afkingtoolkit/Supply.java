package com.afkingtoolkit;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.runelite.api.Skill;

enum Supply
{
	FOOD, PRAYER, ANTIPOISON, ATTACK, STRENGTH, DEFENCE, RANGED, MAGIC,
	GOADING, PRAYER_REGENERATION, ABSORPTION, EXPEDITIOUS_BRACELET, SLAUGHTER_BRACELET;

	private static final Set<String> PRAYER_NAMES = Set.of(
		"prayer potion", "super restore", "blighted super restore", "sanfew serum", "prayer mix",
		"super restore mix", "ancient brew", "forgotten brew");
	private static final Set<String> ATTACK_NAMES = Set.of(
		"attack potion", "super attack", "divine super attack potion", "combat potion", "super combat potion",
		"divine super combat potion", "zamorak brew", "attack mix", "superattack mix", "combat mix", "zamorak mix");
	private static final Set<String> STRENGTH_NAMES = Set.of(
		"strength potion", "super strength", "divine super strength potion", "combat potion", "super combat potion",
		"divine super combat potion", "zamorak brew", "strength mix", "super str. mix", "combat mix", "zamorak mix");
	private static final Set<String> DEFENCE_NAMES = Set.of(
		"defence potion", "super defence", "divine super defence potion", "super combat potion",
		"divine super combat potion", "saradomin brew", "bastion potion", "divine bastion potion", "battlemage potion",
		"divine battlemage potion", "defence mix", "super def. mix");
	private static final Set<String> RANGED_NAMES = Set.of(
		"ranging potion", "divine ranging potion", "bastion potion", "divine bastion potion", "ranging mix");
	private static final Set<String> MAGIC_NAMES = Set.of(
		"magic potion", "divine magic potion", "battlemage potion", "divine battlemage potion", "magic mix",
		"magic essence", "imbued heart", "saturated heart", "ancient brew", "forgotten brew");

	/** The supply that boosts a combat stat, or null for stats no tracked supply boosts. */
	static Supply boostedBy(Skill skill)
	{
		switch (skill)
		{
			case ATTACK: return ATTACK;
			case STRENGTH: return STRENGTH;
			case DEFENCE: return DEFENCE;
			case RANGED: return RANGED;
			case MAGIC: return MAGIC;
			default: return null;
		}
	}

	static Set<Supply> classify(String itemName, String[] actions)
	{
		Set<Supply> supplies = EnumSet.noneOf(Supply.class);
		if (itemName == null) { return supplies; }
		// Potions share a base name across doses, e.g. "Prayer potion(3)".
		String name = itemName.toLowerCase(Locale.ROOT).replaceFirst("\\(\\d+\\)$", "").trim();
		if (hasAction(actions, "Eat") || name.equals("saradomin brew")) { supplies.add(FOOD); }
		if (PRAYER_NAMES.contains(name)) { supplies.add(PRAYER); }
		if (name.contains("antipoison") || name.contains("anti-poison") || name.contains("antidote")
			|| name.contains("anti-venom") || name.equals("sanfew serum"))
		{
			supplies.add(ANTIPOISON);
		}
		if (ATTACK_NAMES.contains(name)) { supplies.add(ATTACK); }
		if (STRENGTH_NAMES.contains(name)) { supplies.add(STRENGTH); }
		if (DEFENCE_NAMES.contains(name)) { supplies.add(DEFENCE); }
		if (RANGED_NAMES.contains(name)) { supplies.add(RANGED); }
		if (MAGIC_NAMES.contains(name)) { supplies.add(MAGIC); }
		if (name.equals("goading potion")) { supplies.add(GOADING); }
		if (name.equals("prayer regeneration potion")) { supplies.add(PRAYER_REGENERATION); }
		if (name.equals("absorption")) { supplies.add(ABSORPTION); }
		if (name.equals("expeditious bracelet")) { supplies.add(EXPEDITIOUS_BRACELET); }
		if (name.equals("bracelet of slaughter")) { supplies.add(SLAUGHTER_BRACELET); }
		return supplies;
	}

	private static boolean hasAction(String[] actions, String action)
	{
		if (actions == null) { return false; }
		for (String candidate : actions)
		{
			if (action.equals(candidate)) { return true; }
		}
		return false;
	}
}
