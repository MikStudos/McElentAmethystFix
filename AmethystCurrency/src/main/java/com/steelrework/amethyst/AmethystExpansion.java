package com.steelrework.amethyst;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

public final class AmethystExpansion extends PlaceholderExpansion {
    private final AmethystCurrencyPlugin plugin;
    public AmethystExpansion(AmethystCurrencyPlugin plugin) { this.plugin = plugin; }
    @Override public String getIdentifier() { return "amethyst"; }
    @Override public String getAuthor() { return "Mcelent"; }
    @Override public String getVersion() { return plugin.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }
    @Override public String onRequest(OfflinePlayer player, String params) {
        if (player == null || params == null) return "";
        if (params.equalsIgnoreCase("balance") || params.equalsIgnoreCase("balance_raw"))
            return Long.toString(plugin.getBalance(player.getUniqueId()));
        return null;
    }
}