package com.afkingtoolkit;

import net.runelite.api.NPC;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class SlayerKillsTest
{
	private final SlayerKills slayer = new SlayerKills();

	@Test
	public void taskUpdateArrivingBeforeTheDeathStillCounts()
	{
		slayer.tick(10, 0);
		NPC npc = hit(1);
		slayer.tick(9, 2);
		when(npc.isDead()).thenReturn(true);
		slayer.tick(9, 4);
		slayer.tick(9, 7);
		assertFalse(slayer.isOffTask(7));
	}

	@Test
	public void eachDecreaseCreditsOnlyOneKill()
	{
		slayer.tick(10, 0);
		NPC first = hit(1);
		NPC second = hit(1);
		when(first.isDead()).thenReturn(true);
		when(second.isDead()).thenReturn(true);
		slayer.tick(9, 2);
		slayer.tick(9, 5);
		assertTrue(slayer.isOffTask(5));
	}

	@Test
	public void deathDetectedOnlyAtDespawnStillCounts()
	{
		slayer.tick(10, 0);
		NPC npc = hit(1);
		when(npc.isDead()).thenReturn(true);
		slayer.despawned(npc, 3);
		slayer.tick(10, 3);
		slayer.tick(10, 6);
		assertTrue(slayer.isOffTask(6));
	}

	@Test
	public void killsWithoutRecentDamageAreIgnored()
	{
		slayer.tick(10, 0);
		NPC npc = hit(1);
		when(npc.isDead()).thenReturn(true);
		slayer.tick(10, 40);
		slayer.tick(10, 45);
		assertFalse(slayer.isOffTask(45));
	}

	@Test
	public void alertExpiresAndANewTaskClearsIt()
	{
		slayer.tick(10, 0);
		NPC npc = hit(1);
		when(npc.isDead()).thenReturn(true);
		slayer.tick(10, 2);
		slayer.tick(10, 5);
		assertTrue(slayer.isOffTask(101));
		assertFalse(slayer.isOffTask(102));
		slayer.tick(10, 50);
		slayer.tick(80, 51);
		assertFalse(slayer.isOffTask(52));
	}

	@Test
	public void reportsTheTickTheTaskEnds()
	{
		assertFalse(slayer.tick(0, 0));
		assertFalse(slayer.tick(2, 1));
		assertFalse(slayer.tick(1, 2));
		assertTrue(slayer.tick(0, 3));
		assertFalse(slayer.tick(0, 4));
	}

	private NPC hit(int tick)
	{
		NPC npc = mock(NPC.class);
		slayer.damaged(npc, tick);
		return npc;
	}
}
