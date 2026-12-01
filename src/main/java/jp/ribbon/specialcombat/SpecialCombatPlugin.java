package jp.ribbon.specialcombat;

import jp.ribbon.specialcombat.item.AquariumDanceItem;
import jp.ribbon.specialcombat.listener.AquariumDanceListener;
import jp.ribbon.specialcombat.listener.DamageNumberListener;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

public class SpecialCombatPlugin extends JavaPlugin {

    private AquariumDanceItem aquariumDanceItem;

    @Override
    public void onEnable() {
        this.aquariumDanceItem = new AquariumDanceItem(this);
        getServer().getPluginManager().registerEvents(new AquariumDanceListener(this.aquariumDanceItem, this), this);
        getServer().getPluginManager().registerEvents(new DamageNumberListener(this), this);
        getLogger().info("SpecialCombatを有効化しました");
    }

    public AquariumDanceItem getAquariumDanceItem() {
        return aquariumDanceItem;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!command.getName().equalsIgnoreCase("specialcombat")) {
            return false;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("プレイヤー専用コマンドです");
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give") && args[1].equalsIgnoreCase("aquariumdance")) {
            player.getInventory().addItem(aquariumDanceItem.createItem());
            player.sendMessage(Component.text("Aquarium Danceを渡しました", NamedTextColor.AQUA));
            return true;
        }
        player.sendMessage(Component.text("使い方: /specialcombat give aquariumdance", NamedTextColor.RED));
        return true;
    }
}