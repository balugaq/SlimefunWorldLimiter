package com.balugaq.swl.implementation;

import io.github.thebusybiscuit.slimefun4.api.SlimefunAddon;
import io.github.thebusybiscuit.slimefun4.api.events.ExplosiveToolBreakBlocksEvent;
import io.github.thebusybiscuit.slimefun4.api.events.PlayerRightClickEvent;
import io.github.thebusybiscuit.slimefun4.api.events.SlimefunGuideOpenEvent;
import io.github.thebusybiscuit.slimefun4.api.events.WaypointCreateEvent;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.libraries.dough.common.ChatColors;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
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

    public boolean isBlockedWorld(@NotNull HumanEntity player) {
        return !allowedWorlds.contains(player.getWorld().getName());
    }

    public void sendMessage(@NotNull HumanEntity player) {
        player.sendMessage(ChatColors.color(msg));
    }

    public void checkBlockedWorld(Event event, HumanEntity player, @Nullable ItemStack item) {
        if (!enabledConfig) return;
        if (isBlockedWorld(player)) {
            if (SlimefunItem.getByItem(item) != null || SlimefunItem.getByItem(player.getInventory().getItemInMainHand()) != null) {
                sendMessage(player);
                if (event instanceof Cancellable c) {
                    c.setCancelled(true);
                } else if (event instanceof PlayerRightClickEvent e) {
                    e.cancel();
                } else {
                    getLogger().warning("无法拦截事件: " + event.getEventName());
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(PlayerInteractEvent event) {
        checkBlockedWorld(event, event.getPlayer(), event.getItem());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(PlayerInteractEntityEvent event) {
        checkBlockedWorld(event, event.getPlayer(), null);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(PlayerInteractAtEntityEvent event) {
        checkBlockedWorld(event, event.getPlayer(), null);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(PlayerBucketEntityEvent event) {
        checkBlockedWorld(event, event.getPlayer(), event.getOriginalBucket());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(PlayerBucketEmptyEvent event) {
        checkBlockedWorld(event, event.getPlayer(), event.getItemStack());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(PlayerBucketFillEvent event) {
        checkBlockedWorld(event, event.getPlayer(), event.getItemStack());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(BlockPlaceEvent event) {
        checkBlockedWorld(event, event.getPlayer(), event.getItemInHand());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(PlayerRightClickEvent event) {
        checkBlockedWorld(event, event.getPlayer(), event.getItem());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(BlockBreakEvent event) {
        checkBlockedWorld(event, event.getPlayer(), null);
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

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(InventoryClickEvent event) {
        checkBlockedWorld(event, event.getWhoClicked(), event.getCurrentItem());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(ExplosiveToolBreakBlocksEvent event) {
        checkBlockedWorld(event, event.getPlayer(), event.getItemInHand());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(SlimefunGuideOpenEvent event) {
        if (isBlockedWorld(event.getPlayer())) {
            sendMessage(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEvent(WaypointCreateEvent event) {
        checkBlockedWorld(event, event.getPlayer(), null);
    }
}
