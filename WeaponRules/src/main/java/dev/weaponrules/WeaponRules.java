package dev.weaponrules;

import io.papermc.paper.event.entity.EntityLungeEvent;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class WeaponRules extends JavaPlugin implements Listener {

    private long maceCooldownTicks = 30L * 20L;
    private long lungeCooldownMs = 10_000L;

    private final Map<UUID, Long> lungeReadyAt = new HashMap<>();

    @Override
    public void onEnable() {
        // Creates plugins/WeaponRules/config.yml (and the folder) on first start
        saveDefaultConfig();
        maceCooldownTicks = Math.max(0, getConfig().getInt("mace-cooldown-seconds", 30)) * 20L;
        lungeCooldownMs = Math.max(0, getConfig().getInt("lunge-cooldown-seconds", 10)) * 1000L;
        getServer().getPluginManager().registerEvents(this, this);
    }

    private static boolean isMace(ItemStack item) {
        return item != null && item.getType() == Material.MACE;
    }

    // ---- Mace: no enchanting ----

    @EventHandler
    public void onPrepareEnchant(PrepareItemEnchantEvent event) {
        if (isMace(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEnchant(EnchantItemEvent event) {
        if (isMace(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        ItemStack first = event.getInventory().getFirstItem();
        ItemStack second = event.getInventory().getSecondItem();
        if (isMace(first) || isMace(second)) {
            event.setResult(null);
        }
    }

    // ---- Mace: 30s cooldown after a hit ----

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMaceHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        ItemStack held = player.getInventory().getItemInMainHand();
        if (!isMace(held)) return;

        // Block hits while the mace is on cooldown, otherwise start the cooldown.
        if (player.hasCooldown(held)) {
            event.setCancelled(true);
            return;
        }
        player.setCooldown(held, (int) maceCooldownTicks);
        // Strip any enchantments a mace picked up some other way (commands, loot).
        if (!held.getEnchantments().isEmpty()) {
            for (Enchantment ench : held.getEnchantments().keySet()) {
                held.removeEnchantment(ench);
            }
        }
    }

    // ---- Spear: 10s lunge cooldown ----

    @EventHandler(ignoreCancelled = true)
    public void onLunge(EntityLungeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        long now = System.currentTimeMillis();
        Long readyAt = lungeReadyAt.get(player.getUniqueId());
        if (readyAt != null && readyAt > now) {
            event.setCancelled(true);
            long left = (readyAt - now + 999) / 1000;
            player.sendActionBar(net.kyori.adventure.text.Component.text("Lunge on cooldown: " + left + "s"));
            return;
        }
        lungeReadyAt.put(player.getUniqueId(), now + lungeCooldownMs);
    }
}
