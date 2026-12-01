package jp.ribbon.specialcombat.listener;

import jp.ribbon.specialcombat.item.AquariumDanceItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AquariumDanceListener implements Listener {

    private static final double FRONT_RANGE = 5.0;
    private static final double GATHER_RADIUS = 8.0;
    private static final int EFFECT_TICKS = 60;
    private static final long LEFT_COOLDOWN_MILLIS = 2000L;
    private static final long RIGHT_COOLDOWN_MILLIS = 3000L;

    private final AquariumDanceItem aquariumDanceItem;
    private final JavaPlugin plugin;
    private final Map<UUID, Long> leftCooldowns = new HashMap<>();
    private final Map<UUID, Long> rightCooldowns = new HashMap<>();
    private final Map<UUID, BukkitRunnable> gaugeTasks = new HashMap<>();

    public AquariumDanceListener(AquariumDanceItem aquariumDanceItem, JavaPlugin plugin) {
        this.aquariumDanceItem = aquariumDanceItem;
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        if (!aquariumDanceItem.isAquariumDance(player.getInventory().getItemInMainHand())) return;

        Action action = event.getAction();
        boolean left = action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK;
        boolean right = action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK;
        if (!left && !right) return;
        event.setCancelled(true);

        Map<UUID, Long> cooldowns = left ? leftCooldowns : rightCooldowns;
        long total = left ? LEFT_COOLDOWN_MILLIS : RIGHT_COOLDOWN_MILLIS;
        if (remain(cooldowns, player.getUniqueId(), total) > 0) {
            startGauge(player);
            return;
        }
        cooldowns.put(player.getUniqueId(), System.currentTimeMillis());

        if (left) {
            useLeft(player);
        } else {
            useRight(player);
        }
        startGauge(player);
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!aquariumDanceItem.isAquariumDance(player.getInventory().getItemInMainHand())) return;
        event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        BukkitRunnable task = gaugeTasks.remove(uuid);
        if (task != null) task.cancel();
        leftCooldowns.remove(uuid);
        rightCooldowns.remove(uuid);
    }

    private long remain(Map<UUID, Long> cooldowns, UUID uuid, long total) {
        long last = cooldowns.getOrDefault(uuid, 0L);
        return Math.max(0L, total - (System.currentTimeMillis() - last));
    }

    private String bar(long remain, long total) {
        if (remain <= 0) return "■■■■■■■■■■";
        int filled = (int) ((total - remain) * 10 / total);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) sb.append(i < filled ? "■" : "□");
        return sb.toString();
    }

    private void startGauge(Player player) {
        UUID uuid = player.getUniqueId();
        if (gaugeTasks.containsKey(uuid)) return;
        BukkitRunnable task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    gaugeTasks.remove(uuid);
                    cancel();
                    return;
                }
                long leftRemain = remain(leftCooldowns, uuid, LEFT_COOLDOWN_MILLIS);
                long rightRemain = remain(rightCooldowns, uuid, RIGHT_COOLDOWN_MILLIS);
                if (leftRemain <= 0 && rightRemain <= 0) {
                    player.sendActionBar(Component.text("Aquarium Dance  左 ■■■■■■■■■■ OK ｜ 右 ■■■■■■■■■■ OK", NamedTextColor.AQUA));
                    gaugeTasks.remove(uuid);
                    cancel();
                    return;
                }
                String leftText = leftRemain <= 0 ? "OK" : String.format("%.1f秒", leftRemain / 1000.0);
                String rightText = rightRemain <= 0 ? "OK" : String.format("%.1f秒", rightRemain / 1000.0);
                player.sendActionBar(Component.text("左 " + bar(leftRemain, LEFT_COOLDOWN_MILLIS) + " " + leftText + " ｜ 右 " + bar(rightRemain, RIGHT_COOLDOWN_MILLIS) + " " + rightText, NamedTextColor.AQUA));
            }
        };
        gaugeTasks.put(uuid, task);
        task.runTaskTimer(plugin, 0L, 2L);
    }

    private void useLeft(Player player) {
        Vector direction = player.getLocation().getDirection().setY(0).normalize();
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_GENERIC_SPLASH, 1.0f, 1.2f);
        for (int i = 1; i <= (int) FRONT_RANGE; i++) {
            Location loc = player.getEyeLocation().add(direction.clone().multiply(i));
            player.getWorld().spawnParticle(Particle.BUBBLE, loc, 10, 0.5, 0.5, 0.5, 0.02);
            player.getWorld().spawnParticle(Particle.SPLASH, loc, 10, 0.5, 0.5, 0.5, 0.1);
        }
        for (Entity entity : player.getNearbyEntities(FRONT_RANGE, FRONT_RANGE, FRONT_RANGE)) {
            if (!(entity instanceof LivingEntity living) || entity == player) continue;
            Vector to = living.getLocation().toVector().subtract(player.getLocation().toVector()).setY(0);
            if (to.lengthSquared() == 0 || direction.dot(to.normalize()) < 0.5) continue;
            living.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, EFFECT_TICKS, 0));
            living.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, EFFECT_TICKS, 4));
            player.getWorld().spawnParticle(Particle.BUBBLE_POP, living.getLocation().add(0, 1, 0), 20, 0.4, 0.6, 0.4, 0.05);
        }
    }

    private void useRight(Player player) {
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_GENERIC_SPLASH, 1.0f, 0.8f);
        for (int angle = 0; angle < 360; angle += 15) {
            double rad = Math.toRadians(angle);
            Location loc = player.getLocation().add(Math.cos(rad) * GATHER_RADIUS / 2, 0.5, Math.sin(rad) * GATHER_RADIUS / 2);
            player.getWorld().spawnParticle(Particle.BUBBLE, loc, 5, 0.2, 0.4, 0.2, 0.02);
        }
        for (Entity entity : player.getNearbyEntities(GATHER_RADIUS, GATHER_RADIUS, GATHER_RADIUS)) {
            if (!(entity instanceof LivingEntity) || entity == player) continue;
            Vector pull = player.getLocation().toVector().subtract(entity.getLocation().toVector());
            if (pull.lengthSquared() == 0) continue;
            pull.normalize().multiply(1.0).setY(0.3);
            entity.setVelocity(pull);
            player.getWorld().spawnParticle(Particle.SPLASH, entity.getLocation().add(0, 1, 0), 15, 0.4, 0.5, 0.4, 0.1);
        }
    }
}