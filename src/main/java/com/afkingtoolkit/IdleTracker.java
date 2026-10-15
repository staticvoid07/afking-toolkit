package com.afkingtoolkit;

import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.Skill;

final class IdleTracker
{
	private final Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
	private int lastGainTick = -1;

	boolean xpChanged(Skill skill, int value, int tick)
	{
		Integer previous = xp.put(skill, value);
		// The first value seen for a skill after login is a baseline, not a gain.
		if (previous == null || value <= previous) { return false; }
		lastGainTick = tick;
		return true;
	}

	boolean isIdle(int tick, int seconds)
	{
		if (lastGainTick < 0 || tick < lastGainTick) { return false; }
		int ticks = (Math.max(1, seconds) * 1000 + 599) / 600;
		return tick - lastGainTick >= ticks;
	}

	void clear()
	{
		xp.clear();
		lastGainTick = -1;
	}
}
