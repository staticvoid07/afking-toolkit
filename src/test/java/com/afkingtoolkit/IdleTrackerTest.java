package com.afkingtoolkit;

import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.*;

public class IdleTrackerTest
{
	private final IdleTracker idle = new IdleTracker();

	@Test
	public void loginBaselineIsNotAGain()
	{
		assertFalse(idle.xpChanged(Skill.MINING, 500, 0));
		assertFalse(idle.isIdle(1000, 5));
	}

	@Test
	public void secondsRoundUpToWholeTicks()
	{
		idle.xpChanged(Skill.MINING, 500, 0);
		assertTrue(idle.xpChanged(Skill.MINING, 600, 10));
		assertFalse(idle.isIdle(18, 5));
		assertTrue(idle.isIdle(19, 5));
	}

	@Test
	public void clearingForgetsTheBaseline()
	{
		idle.xpChanged(Skill.MINING, 500, 0);
		idle.xpChanged(Skill.MINING, 600, 1);
		idle.clear();
		assertFalse(idle.isIdle(100, 1));
		assertFalse(idle.xpChanged(Skill.MINING, 700, 101));
	}
}
