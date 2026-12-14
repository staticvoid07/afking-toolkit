package com.afkingtoolkit;

import net.runelite.api.Client;
import net.runelite.api.Prayer;
import net.runelite.api.gameval.VarbitID;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class PrayerDrainTest
{
	@Test
	public void formatsMinutesAndHoursFromPrayerBonusAndDrainEffect()
	{
		assertNull(PrayerDrain.formatTimeRemaining(99, 0, 0));
		assertEquals("4:57", PrayerDrain.formatTimeRemaining(99, 0, 12));
		assertEquals("9:54", PrayerDrain.formatTimeRemaining(99, 30, 12));
		assertEquals("1:58:48", PrayerDrain.formatTimeRemaining(99, 30, 1));
		assertEquals("0:00", PrayerDrain.formatTimeRemaining(0, 0, 12));
	}

	@Test
	public void statusOnlyIncludesTimerWhenEnabledAndDraining()
	{
		assertEquals("Prayer: 99", PrayerDrain.status(99, 0, 12, false));
		assertEquals("Prayer: 99", PrayerDrain.status(99, 0, 0, true));
		assertEquals("Prayer: 99 (4:57)", PrayerDrain.status(99, 0, 12, true));
	}

	@Test
	public void drainEffectSumsActivePrayersAndHandlesMutuallyExclusiveReplacements()
	{
		Client client = mock(Client.class);
		when(client.isPrayerActive(Prayer.PROTECT_FROM_MELEE)).thenReturn(true);
		when(client.isPrayerActive(Prayer.PIETY)).thenReturn(true);
		assertEquals(36, PrayerDrain.drainEffect(client));

		when(client.isPrayerActive(Prayer.DEADEYE)).thenReturn(true);
		when(client.isPrayerActive(Prayer.EAGLE_EYE)).thenReturn(true);
		assertEquals(48, PrayerDrain.drainEffect(client));

		when(client.getVarbitValue(VarbitID.PRAYER_DEADEYE_UNLOCKED)).thenReturn(1);
		assertEquals(48, PrayerDrain.drainEffect(client));

		when(client.getVarbitValue(VarbitID.BR_INGAME)).thenReturn(1);
		assertEquals(24, PrayerDrain.drainEffect(client));
	}
}
