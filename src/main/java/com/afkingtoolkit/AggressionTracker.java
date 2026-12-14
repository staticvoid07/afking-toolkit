package com.afkingtoolkit;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.regex.Pattern;
import net.runelite.api.NPC;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.util.Text;

/**
 * Tracks the 10-minute (1000-tick) NPC aggression timer using OSRS's two 21x21 safe-area centers.
 */
final class AggressionTracker
{
	static final int SAFE_RADIUS = 10;
	static final int UNKNOWN_RADIUS = SAFE_RADIUS * 2;
	static final int TELEPORT_THRESHOLD = SAFE_RADIUS * 4;
	static final int AGGRO_TICKS = 1000;

	private final WorldPoint[] safeCenters = new WorldPoint[2];
	private final Set<NPC> matchingNpcs = Collections.newSetFromMap(new IdentityHashMap<>());
	private Pattern npcNames;
	private WorldPoint lastLocation;
	private WorldPoint previousUnknownCenter;
	private int startTick = -1;

	void configure(String text)
	{
		npcNames = GroundDrops.compileNames(text);
		matchingNpcs.clear();
	}

	boolean hasNpcFilter()
	{
		return npcNames != null;
	}

	boolean addNpc(NPC npc, String name)
	{
		if (npcNames == null || npc == null || name == null) { return false; }
		String clean = Text.removeTags(name).trim();
		if (!npcNames.matcher(clean).matches()) { return false; }
		return matchingNpcs.add(npc);
	}

	boolean removeNpc(NPC npc)
	{
		return matchingNpcs.remove(npc);
	}

	void clearNpcs()
	{
		matchingNpcs.clear();
	}

	boolean isActive()
	{
		return npcNames == null || !matchingNpcs.isEmpty();
	}

	void update(WorldPoint location, int tick)
	{
		if (location == null) { return; }

		if (lastLocation != null && safeCenters[1] == null
			&& location.distanceTo2D(lastLocation) > TELEPORT_THRESHOLD)
		{
			safeCenters[0] = null;
			safeCenters[1] = location;
			startTick = tick;
			previousUnknownCenter = lastLocation;
		}

		if (safeCenters[0] == null && previousUnknownCenter != null
			&& previousUnknownCenter.distanceTo2D(location) <= UNKNOWN_RADIUS)
		{
			safeCenters[1] = null;
			startTick = -1;
		}

		if (safeCenters[1] != null && outsideBothCenters(location))
		{
			safeCenters[0] = safeCenters[1];
			safeCenters[1] = location;
			startTick = tick;
			previousUnknownCenter = null;
		}

		lastLocation = location;
	}

	private boolean outsideBothCenters(WorldPoint location)
	{
		for (WorldPoint center : safeCenters)
		{
			if (center != null && location.distanceTo2D(center) <= SAFE_RADIUS)
			{
				return false;
			}
		}
		return true;
	}

	boolean isCalibrated()
	{
		return startTick >= 0;
	}

	int remainingTicks(int tick)
	{
		if (startTick < 0 || tick < startTick) { return -1; }
		return Math.max(0, AGGRO_TICKS - (tick - startTick));
	}

	boolean isExpiring(int tick, int thresholdSeconds)
	{
		int remaining = remainingTicks(tick);
		if (remaining < 0) { return false; }
		int thresholdTicks = thresholdSeconds <= 0 ? 0 : (thresholdSeconds * 1000 + 599) / 600;
		return remaining <= thresholdTicks;
	}

	String status(int tick)
	{
		int remaining = remainingTicks(tick);
		if (remaining < 0) { return "Aggro: uncalibrated"; }
		int seconds = (remaining * 3 + 4) / 5;
		return "Aggro: " + seconds / 60 + ":" + String.format("%02d", seconds % 60);
	}

	void clear()
	{
		safeCenters[0] = null;
		safeCenters[1] = null;
		lastLocation = null;
		previousUnknownCenter = null;
		startTick = -1;
		matchingNpcs.clear();
	}
}
