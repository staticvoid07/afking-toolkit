package com.afkingtoolkit;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import net.runelite.api.NPC;

/**
 * Detects off-task kills by matching the player's kills against decreases in the slayer task count.
 * A kill that no decrease accounts for did not count towards the task.
 */
final class SlayerKills
{
	// A kill is credited to the player if they hit the NPC this recently before it died.
	private static final int CREDIT_TICKS = 20;
	// How far apart a kill and its task count update may arrive.
	private static final int MATCH_BEFORE_TICKS = 5;
	private static final int MATCH_AFTER_TICKS = 3;
	private static final int ALERT_TICKS = 100;

	private final Map<NPC, Integer> damaged = new IdentityHashMap<>();
	private final Deque<Integer> kills = new ArrayDeque<>();
	private final Deque<Integer> decreases = new ArrayDeque<>();
	private int count = -1;
	private int offTaskTick = -1;

	void damaged(NPC npc, int tick) { damaged.put(npc, tick); }

	void despawned(NPC npc, int tick)
	{
		Integer hit = damaged.remove(npc);
		if (hit != null && npc.isDead()) { killed(hit, tick); }
	}

	/** Returns true on the tick the task count reaches zero, whether the task was finished or skipped. */
	boolean tick(int taskCount, int tick)
	{
		boolean ended = count > 0 && taskCount == 0;
		for (Iterator<Map.Entry<NPC, Integer>> it = damaged.entrySet().iterator(); it.hasNext(); )
		{
			Map.Entry<NPC, Integer> entry = it.next();
			if (entry.getKey().isDead())
			{
				int lastHit = entry.getValue();
				it.remove();
				killed(lastHit, tick);
			}
		}
		if (count >= 0 && taskCount < count)
		{
			for (int i = taskCount; i < count; i++) { decreases.add(tick); }
		}
		else if (count >= 0 && taskCount > count)
		{
			// A new task starts a clean slate.
			kills.clear();
			decreases.clear();
			offTaskTick = -1;
		}
		count = taskCount;
		while (!kills.isEmpty() && tick - kills.peek() >= MATCH_AFTER_TICKS)
		{
			int kill = kills.poll();
			while (!decreases.isEmpty() && decreases.peek() < kill - MATCH_BEFORE_TICKS) { decreases.poll(); }
			if (decreases.isEmpty()) { offTaskTick = kill; }
			else
			{
				decreases.poll();
				offTaskTick = -1;
			}
		}
		return ended;
	}

	private void killed(int lastHitTick, int tick)
	{
		if (tick - lastHitTick <= CREDIT_TICKS) { kills.add(tick); }
	}

	boolean isOffTask(int tick) { return offTaskTick >= 0 && tick >= offTaskTick && tick - offTaskTick < ALERT_TICKS; }

	boolean hasTask() { return count > 0; }

	/** Forgets tracked NPCs, which do not survive a scene reload. */
	void forgetNpcs()
	{
		damaged.clear();
		kills.clear();
	}

	void clear()
	{
		damaged.clear();
		kills.clear();
		decreases.clear();
		count = -1;
		offTaskTick = -1;
	}
}
