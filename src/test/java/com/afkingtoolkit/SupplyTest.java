package com.afkingtoolkit;

import java.util.EnumSet;
import java.util.Set;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.*;

public class SupplyTest
{
	@Test
	public void dosesShareTheirBaseName()
	{
		assertEquals(Set.of(Supply.PRAYER), Supply.classify("Prayer potion(1)", null));
		assertEquals(Set.of(Supply.PRAYER), Supply.classify("Super restore(4)", null));
		assertEquals(Set.of(Supply.GOADING), Supply.classify("Goading potion(2)", null));
		assertEquals(Set.of(Supply.PRAYER_REGENERATION), Supply.classify("Prayer regeneration potion(4)", null));
		assertEquals(Set.of(Supply.ABSORPTION), Supply.classify("Absorption (3)", null));
	}

	@Test
	public void everyPoisonCureCounts()
	{
		for (String name : new String[]{"Antipoison(4)", "Superantipoison(3)", "Antidote+(2)", "Antidote++(1)",
			"Anti-venom(4)", "Anti-venom+(4)", "Extended anti-venom+(4)", "Anti-poison supermix(2)"})
		{
			assertTrue(name, Supply.classify(name, null).contains(Supply.ANTIPOISON));
		}
		assertTrue(Supply.classify("Sanfew serum(4)", null).containsAll(Set.of(Supply.ANTIPOISON, Supply.PRAYER)));
		assertTrue(Supply.classify("Antifire potion(4)", null).isEmpty());
	}

	@Test
	public void boostsMatchTheStatsTheyRaise()
	{
		assertEquals(EnumSet.of(Supply.ATTACK, Supply.STRENGTH, Supply.DEFENCE),
			Supply.classify("Divine super combat potion(4)", null));
		assertEquals(EnumSet.of(Supply.RANGED, Supply.DEFENCE), Supply.classify("Bastion potion(4)", null));
		assertEquals(Set.of(Supply.MAGIC), Supply.classify("Imbued heart", null));
		assertEquals(Set.of(Supply.MAGIC), Supply.classify("Saturated heart", null));
		assertEquals(Supply.MAGIC, Supply.boostedBy(Skill.MAGIC));
		assertEquals(Supply.STRENGTH, Supply.boostedBy(Skill.STRENGTH));
		assertNull(Supply.boostedBy(Skill.HITPOINTS));
	}

	@Test
	public void foodIsAnythingYouCanEat()
	{
		assertEquals(Set.of(Supply.FOOD), Supply.classify("Shark", new String[]{"Eat", null, null, null, "Drop"}));
		assertTrue(Supply.classify("Saradomin brew(4)", null).contains(Supply.FOOD));
		assertTrue(Supply.classify("Raw shark", new String[]{null, null, null, null, "Drop"}).isEmpty());
	}

	@Test
	public void recognisesSlayerBracelets()
	{
		assertEquals(Set.of(Supply.EXPEDITIOUS_BRACELET), Supply.classify("Expeditious bracelet", null));
		assertEquals(Set.of(Supply.SLAUGHTER_BRACELET), Supply.classify("Bracelet of slaughter", null));
	}
}
