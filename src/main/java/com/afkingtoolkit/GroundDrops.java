package com.afkingtoolkit;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.coords.WorldPoint;

final class GroundDrops
{
	private final Map<TileItem, Tile> items = new IdentityHashMap<>();
	private Pattern names;

	/** Takes semicolon-separated item names, where * matches any run of characters. */
	void configure(String text)
	{
		names = compileNames(text);
		clear();
	}

	static Pattern compileNames(String text)
	{
		if (text == null || text.isEmpty()) { return null; }
		List<String> globs = new ArrayList<>();
		for (String token : text.split("[;\\n]"))
		{
			String glob = token.trim();
			if (!glob.isEmpty()) { globs.add(toRegex(glob)); }
		}
		return globs.isEmpty() ? null
			: Pattern.compile(String.join("|", globs), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
	}

	private static String toRegex(String glob)
	{
		String[] parts = glob.split("\\*", -1);
		StringBuilder regex = new StringBuilder("(?:");
		for (int i = 0; i < parts.length; i++)
		{
			if (i > 0) { regex.append(".*"); }
			if (!parts[i].isEmpty()) { regex.append(Pattern.quote(parts[i])); }
		}
		return regex.append(')').toString();
	}

	boolean isConfigured() { return names != null; }

	boolean matches(String name) { return names != null && name != null && names.matcher(name.trim()).matches(); }

	boolean add(TileItem item, Tile tile, String name)
	{
		if (!matches(name)) { return false; }
		items.put(item, tile);
		return true;
	}

	boolean remove(TileItem item) { return items.remove(item) != null; }

	void clear() { items.clear(); }

	TileItem nearest(WorldPoint player, int range, boolean ownOnly)
	{
		TileItem nearest = null;
		int nearestDistance = Integer.MAX_VALUE;
		for (Map.Entry<TileItem, Tile> entry : items.entrySet())
		{
			TileItem item = entry.getKey();
			int owner = item.getOwnership();
			boolean mine = owner == TileItem.OWNERSHIP_SELF || owner == TileItem.OWNERSHIP_GROUP;
			if (item.getQuantity() <= 0 || (ownOnly && !mine) || (item.isPrivate() && !mine)) { continue; }
			int distance = player.distanceTo(entry.getValue().getWorldLocation());
			if (distance <= range && (distance < nearestDistance
				|| (distance == nearestDistance && nearest != null && item.getId() < nearest.getId())))
			{
				nearest = item;
				nearestDistance = distance;
			}
		}
		return nearest;
	}
}
