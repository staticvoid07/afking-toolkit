# AFKing Toolkit

Dims the screen while nothing needs your attention, then tints it and shows a short message when something does. Built for AFK and alt-account combat: you can leave the client in the corner of your screen and only look at it when it changes colour.

When several alerts are active they take turns on screen. Press **Ctrl+Alt+D** to pause everything, and hold **Alt** to move the message.

## Alerts

| Alert | Triggers when |
|---|---|
| Health | Hitpoints are at or below a threshold (default 30) |
| Prayer | Prayer points are at or below a threshold (default 30) |
| Poison protection | You have no poison protection, or optionally only while you are poisoned or venomed |
| Combat boost | A stat's boost has worn down to N levels above your base level (default 10) |
| Goading potion | Your goading potion has run out |
| Prayer regeneration | Your prayer regeneration potion has run out |
| NMZ absorption | Absorption points are at or below a threshold (default 50) inside Nightmare Zone |
| Aggression | The 10-minute NPC aggression timer expires (once calibrated by teleporting or entering a new area) |
| Slayer bracelet | You are not wearing an expeditious bracelet or bracelet of slaughter |
| Cannon | Your cannon is broken, low on cannonballs (default 5 or fewer) or has stopped turning |
| Idle | You have not gained any experience for a set time (default 30 seconds) |
| Drops | A listed item appears on the ground within range |

### When alerts trigger

Most alerts have an **Alert when** setting:

- **Off**
- **Always**
- **With supplies**: only while you carry something that fixes it, such as food for health, prayer or super restore potions for prayer, an antipoison for poison, a goading potion for goading, or a spare bracelet for the bracelet alert.

The cannon alert can instead be set to **Anywhere** or **Nearby**, so a cannon you left behind does not keep alerting.

For combat boosts, set **Stat** to **From supplies** to watch every stat that the potions or hearts in your inventory boost (for example, attack, strength and defence for a super combat potion).

### Drops

List item names separated by semicolons. Matching is not case-sensitive, and `*` matches anything:

```
Dragon bones; Clue scroll*; *rune
```

### Notifications

Every alert has its own **Notify** setting using RuneLite's notification options (sound, tray, flash and so on). A notification is sent when an alert starts, not on every tick it stays active.

### Slayer

**Pause when task ends** pauses the overlay and notifications as soon as your task count reaches zero. Press the pause hotkey to resume.

## Credits

Based on [Alting Toolbox](https://github.com/rang-rs/Alting-Toolbox) by Rang (BSD 2-Clause).
