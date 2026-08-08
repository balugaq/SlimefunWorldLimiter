package com.balugaq.swl.implementation;

import io.github.thebusybiscuit.slimefun4.api.SlimefunAddon;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.libraries.dough.common.ChatColors;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.text.MessageFormat;
import java.util.List;

@Getter
public class SlimefunWorldLimiter extends JavaPlugin implements Listener, TabExecutor, SlimefunAddon {
    @Getter
    private static SlimefunWorldLimiter instance;
    @Getter
    private final @NotNull String username;
    @Getter
    private final @NotNull String repo;
    @Getter
    private final @NotNull String branch;
    private ConfigManager configManager;

    public SlimefunWorldLimiter() {
        this.username = "balugaq";
        this.repo = "SlimefunWorldLimiter";
        this.branch = "master";
    }

    @Override
    @Nullable
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (sender.isOp() || sender.hasPermission("slimefunworldlimiter.reload")) {
            return List.of("reload");
        }
        return null;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (sender.isOp() || sender.hasPermission("slimefunworldlimiter.reload")) {
                reloadConfig();
                sender.sendMessage(ChatColors.color("&a已重载配置文件"));
                return true;
            }
        }
        return false;
    }

    public static ConfigManager getConfigManager() {
        return getInstance().configManager;
    }

    private boolean enabledConfig;
    private List<String> allowedWorlds;
    private String msg;

    /**
     * Initializes the plugin and sets up all necessary components.
     */
    @Override
    public void onEnable() {
        instance = this;

        getLogger().info("========================");
        getLogger().info("  SlimefunWorldLimiter  ");
        getLogger().info("  限制物品在特定世界的使用  ");
        getLogger().info("  作者: balugaq         ");
        getLogger().info("  QQ: 2793572961       ");
        getLogger().info("========================");

        getLogger().info("正在加载配置文件...");
        saveDefaultConfig();
        this.configManager = new ConfigManager(this);
        this.enabledConfig = getConfig().getBoolean("enabled");
        this.allowedWorlds = getConfig().getStringList("allowed-worlds");
        this.msg = getConfig().getString("message");
        Bukkit.getPluginManager().registerEvents(this, this);

        getCommand("sfwl").setExecutor(this);

        getLogger().info("成功启用 " + getName());
    }

    @Override
    public void onDisable() {
        this.configManager = null;

        this.enabledConfig = false;
        getLogger().info("成功禁用 " + getName());

        // Clear instance
        instance = null;
    }

    @Override
    public @NotNull JavaPlugin getJavaPlugin() {
        return this;
    }

    /**
     * Returns the bug tracker URL for the plugin.
     *
     * @return the bug tracker URL
     */
    @NotNull
    public String getBugTrackerURL() {
        return MessageFormat.format("https://github.com/{0}/{1}/issues/", this.username, this.repo);
    }

    public void checkBlockedWorld(Cancellable event, Player player, @Nullable ItemStack item) {
        if (!enabledConfig) {
            return;
        }
        if (!allowedWorlds.contains(player.getWorld().getName()) && SlimefunItem.getByItem(item) != null) {
            player.sendMessage(ChatColors.color(msg));
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(PlayerInteractEvent event) {
        checkBlockedWorld(event, event.getPlayer(), event.getItem());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(BlockPlaceEvent event) {
        checkBlockedWorld(event, event.getPlayer(), event.getItemInHand());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(PlayerItemConsumeEvent event) {
        checkBlockedWorld(event, event.getPlayer(), event.getItem());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) {
            checkBlockedWorld(event, player, null);
        }
    }
}
