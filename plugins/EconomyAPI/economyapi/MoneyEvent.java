// SPDX-License-Identifier: GPL-3.0-or-later
// EconomyAPI, Copyright (C) 2013-2015 onebone (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package economyapi;

import org.bukkit.event.*;

/** Somebody's money is about to change. Cancel it to stop it. */
public final class MoneyEvent extends Event implements Cancellable {
    public enum Type { ADD, REDUCE, SET }
    private static final HandlerList ALL = new HandlerList();
    private final String player, issuer;
    private final Type type;
    private final double amount;
    private boolean cancelled;

    MoneyEvent(String player, Type type, double amount, String issuer) { this.player = player; this.type = type; this.amount = amount; this.issuer = issuer; }

    public String getPlayer() { return player; }
    public Type getType() { return type; }
    public double getAmount() { return amount; }
    /** Who changes it: a command or a plugin. */
    public String getIssuer() { return issuer; }
    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean c) { cancelled = c; }
    @Override public HandlerList getHandlers() { return ALL; }
    public static HandlerList getHandlerList() { return ALL; }
}
