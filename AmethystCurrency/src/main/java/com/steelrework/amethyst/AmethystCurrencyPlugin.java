package com.steelrework.amethyst;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.CommandExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class AmethystCurrencyPlugin extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {
    private static final String PREFIX = ChatColor.DARK_PURPLE + "[Аметист] " + ChatColor.RESET;

    @Override public void onEnable() {
        // No bundled default config.yml: saveDefaultConfig() would throw and disable the plugin.
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().severe("Не удалось создать папку данных AmethystCurrency.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(this, this);
        bind("ecoams"); bind("balanceams"); bind("amethyst");
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new AmethystExpansion(this).register();
            getLogger().info("PlaceholderAPI подключён: %amethyst_balance% и %amethyst_balance_raw%.");
        }
        getLogger().info("AmethystCurrency включён.");
    }

    private void bind(String name) {
        if (getCommand(name) != null) {
            getCommand(name).setExecutor(this);
            getCommand(name).setTabCompleter(this);
        }
    }

    @Override public void onDisable() { saveConfig(); }

    @EventHandler public void onPlayerKill(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) return;
        addBalance(killer.getUniqueId(), 1);
        killer.sendMessage(PREFIX + ChatColor.LIGHT_PURPLE + "+1 аметист за убийство. Баланс: " + getBalance(killer.getUniqueId()));
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();
        if (cmd.equals("balanceams")) {
            if (!(sender instanceof Player player)) { sender.sendMessage(PREFIX + "Эта команда доступна игроку."); return true; }
            sender.sendMessage(PREFIX + ChatColor.LIGHT_PURPLE + "Баланс: " + ChatColor.WHITE + getBalance(player.getUniqueId()) + " аметистов");
            return true;
        }
        if (cmd.equals("amethyst")) {
            if (args.length == 0) { sender.sendMessage(ChatColor.YELLOW + "Использование: /amethyst take <ник> <количество>"); return true; }
            if (!args[0].equalsIgnoreCase("take")) { sender.sendMessage(ChatColor.RED + "Неизвестное действие. Используй: take"); return true; }
            return take(sender, args, 1);
        }
        if (cmd.equals("ecoams")) {
            if (args.length == 3 && args[0].equalsIgnoreCase("take")) return take(sender, args, 1);
            if (args.length != 2) { sender.sendMessage(ChatColor.RED + "Использование: /ecoams <ник> <количество> или /ecoams take <ник> <количество>"); return true; }
            if (!sender.hasPermission("amethyst.admin")) { sender.sendMessage(ChatColor.RED + "Недостаточно прав."); return true; }
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
            if (!target.hasPlayedBefore() && !target.isOnline()) { sender.sendMessage(ChatColor.RED + "Игрок не найден."); return true; }
            long amount = parseAmount(sender, args[1]); if (amount <= 0) return true;
            long old = getBalance(target.getUniqueId());
            if (Long.MAX_VALUE - old < amount) { sender.sendMessage(ChatColor.RED + "Слишком большое значение."); return true; }
            setBalance(target.getUniqueId(), old + amount);
            sender.sendMessage(PREFIX + "Выдано " + amount + " аметистов игроку " + target.getName() + ".");
            if (target.isOnline()) target.getPlayer().sendMessage(PREFIX + "Тебе выдано " + amount + " аметистов. Баланс: " + getBalance(target.getUniqueId()));
            return true;
        }
        return false;
    }

    private boolean take(CommandSender sender, String[] args, int nameIndex) {
        if (!(sender instanceof org.bukkit.command.ConsoleCommandSender) && !sender.hasPermission("amethyst.admin")) {
            sender.sendMessage(ChatColor.RED + "Недостаточно прав."); return true;
        }
        if (args.length != nameIndex + 2) { sender.sendMessage(ChatColor.RED + "Использование: /ecoams take <ник> <количество>"); return true; }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[nameIndex]);
        if (!target.hasPlayedBefore() && !target.isOnline()) { sender.sendMessage(ChatColor.RED + "Игрок не найден."); return true; }
        long amount = parseAmount(sender, args[nameIndex + 1]); if (amount <= 0) return true;
        long old = getBalance(target.getUniqueId());
        if (old < amount) { sender.sendMessage(ChatColor.RED + "Недостаточно аметистов у " + target.getName() + ". Баланс: " + old); return true; }
        setBalance(target.getUniqueId(), old - amount);
        sender.sendMessage(PREFIX + "Списано " + amount + " аметистов у " + target.getName() + ". Остаток: " + (old - amount));
        if (target.isOnline()) target.getPlayer().sendMessage(PREFIX + "С покупки списано " + amount + " аметистов. Остаток: " + (old - amount));
        return true;
    }

    private long parseAmount(CommandSender sender, String raw) {
        try { long n = Long.parseLong(raw); if (n <= 0) throw new NumberFormatException(); return n; }
        catch (NumberFormatException ex) { sender.sendMessage(ChatColor.RED + "Количество должно быть целым числом больше нуля."); return -1; }
    }

    public long getBalance(UUID uuid) { return getConfig().getLong("balances." + uuid, 0L); }
    public void setBalance(UUID uuid, long amount) { getConfig().set("balances." + uuid, Math.max(0L, amount)); saveConfig(); }
    private void addBalance(UUID uuid, long amount) { long old = getBalance(uuid); if (Long.MAX_VALUE - old >= amount) setBalance(uuid, old + amount); }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if ((command.getName().equalsIgnoreCase("ecoams") || command.getName().equalsIgnoreCase("amethyst")) && args.length == 1) {
            if ("take".startsWith(args[0].toLowerCase())) out.add("take");
            if (command.getName().equalsIgnoreCase("ecoams")) for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().toLowerCase().startsWith(args[0].toLowerCase())) out.add(p.getName());
        } else if (command.getName().equalsIgnoreCase("ecoams") && args.length == 2 && args[0].equalsIgnoreCase("take")) {
            for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) out.add(p.getName());
        }
        return out;
    }
}