package com.afkingtoolkit;

import net.runelite.api.NPC;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class AggressionTrackerTest
{
	@Test
	public void calibratesOnTeleportAndUncalibratesIfReturningBeforeSecondCenter()
	{
		AggressionTracker tracker = new AggressionTracker();
		tracker.update(new WorldPoint(3200, 3200, 0), 10);
		assertFalse(tracker.isCalibrated());
		assertEquals("Aggro: uncalibrated", tracker.status(10));

		// Walking 15 tiles does not calibrate while centers are unknown.
		tracker.update(new WorldPoint(3215, 3200, 0), 20);
		assertFalse(tracker.isCalibrated());

		// Teleporting >40 tiles calibrates and starts the 10-minute timer.
		tracker.update(new WorldPoint(3700, 3800, 0), 30);
		assertTrue(tracker.isCalibrated());
		assertEquals("Aggro: 10:00", tracker.status(30));

		// Teleporting back within 20 tiles of the previous unknown center uncalibrates.
		tracker.update(new WorldPoint(3210, 3200, 0), 40);
		assertFalse(tracker.isCalibrated());
	}

	@Test
	public void twoCenterBoxResetsWhenLeavingBothCenters()
	{
		AggressionTracker tracker = new AggressionTracker();
		tracker.update(new WorldPoint(3200, 3200, 0), 0);
		tracker.update(new WorldPoint(3700, 3800, 0), 10);
		assertEquals(1000, tracker.remainingTicks(10));

		// Stepping 12 tiles north leaves center1 -> shifts center0 = (3700,3800), center1 = (3700,3812) and resets.
		tracker.update(new WorldPoint(3700, 3812, 0), 510);
		assertEquals("Aggro: 10:00", tracker.status(510));

		// Returning to (3700, 3800) stays inside center0, so timer continues counting down.
		tracker.update(new WorldPoint(3700, 3800, 0), 610);
		assertEquals(900, tracker.remainingTicks(610));
		assertEquals("Aggro: 9:00", tracker.status(610));

		// Running south >10 tiles from both centers resets the timer again.
		tracker.update(new WorldPoint(3700, 3789, 0), 710);
		assertEquals(1000, tracker.remainingTicks(710));
	}

	@Test
	public void expirationHonorsThresholdAndNpcFilter()
	{
		AggressionTracker tracker = new AggressionTracker();
		tracker.update(new WorldPoint(3200, 3200, 0), 0);
		tracker.update(new WorldPoint(3700, 3800, 0), 100);

		assertFalse(tracker.isExpiring(1049, 30));
		assertTrue(tracker.isExpiring(1050, 30));
		assertFalse(tracker.isExpiring(1099, 0));
		assertTrue(tracker.isExpiring(1100, 0));

		tracker.configure("Ammonite Crab; *bandit*");
		assertFalse(tracker.isActive());
		NPC crab = mock(NPC.class);
		NPC goblin = mock(NPC.class);
		assertFalse(tracker.addNpc(goblin, "Goblin"));
		assertTrue(tracker.addNpc(crab, "Ammonite Crab"));
		assertTrue(tracker.isActive());
		assertTrue(tracker.removeNpc(crab));
		assertFalse(tracker.isActive());
	}
}
