// PurePerms, by 64FF00 and ProjectInfinity (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package pureperms;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** The group of a player, or what a group says, is not the same any more. */
public final class PPGroupChangedEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final String player, group;

    PPGroupChangedEvent(String player, String group) { this.player = player; this.group = group; }

    public String getPlayerName() { return player; }
    public String getGroup() { return group; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
