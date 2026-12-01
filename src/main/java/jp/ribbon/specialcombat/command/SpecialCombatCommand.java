package jp.ribbon.specialcombat.command;

import jp.ribbon.specialcombat.item.AquariumDanceItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class SpecialCombatCommand implements CommandExecutor {

    private final AquariumDanceItem aquariumDanceItem;

    public SpecialCombatCommand(AquariumDanceItem aquariumDanceItem) {
        this.aquariumDanceItem = aquariumDanceItem;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("プレイヤーのみ実行できます", NamedTextColor.RED));
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")
                && args[1].equalsIgnoreCase("aquariumdance")) {
            player.getInventory().addItem(aquariumDanceItem.createItem());
            player.sendMessage(Component.text("Aquarium Danceを渡しました", NamedTextColor.AQUA));
            return true;
        }
        player.sendMessage(Component.text("使い方: /specialcombat give aquariumdance", NamedTextColor.YELLOW));
        return true;
    }
}