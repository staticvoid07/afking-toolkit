package com.afkingtoolkit;

import java.awt.Color;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class ToolkitDisplayTest
{
	@Test
	public void blankPrefixReallyShowsOnlyTheCount()
	{
		assertEquals("30", ToolkitDisplay.cannonText("", 30));
		assertEquals("0", ToolkitDisplay.cannonText("  ", 0));
		assertEquals("Ammo: 60", ToolkitDisplay.cannonText("Ammo:", 60));
	}

	@Test
	public void simultaneousAlertsEachGetAFullTurn()
	{
		ToolkitDisplay.Alert prayer = new ToolkitDisplay.Alert("Restore prayer", Color.CYAN, AfkingToolkitConfig.AlertStyle.FLASH);
		ToolkitDisplay.Alert drop = new ToolkitDisplay.Alert("Pick up Coins", Color.YELLOW, AfkingToolkitConfig.AlertStyle.SOLID);
		ToolkitDisplay display = new ToolkitDisplay(true, List.of(prayer, drop), List.of());
		assertSame(prayer, display.activeAlert(0, 3));
		assertSame(prayer, display.activeAlert(2999, 3));
		assertSame(drop, display.activeAlert(3000, 3));
		assertSame(prayer, display.activeAlert(6000, 3));
		assertNull(ToolkitDisplay.HIDDEN.activeAlert(0, 3));
	}
}
