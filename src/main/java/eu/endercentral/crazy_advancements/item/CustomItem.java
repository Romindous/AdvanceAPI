package eu.endercentral.crazy_advancements.item;


import net.kyori.adventure.key.Key;
import org.bukkit.inventory.ItemType;

public record CustomItem(Key name, ItemType type, Key model) {

    public CustomItem {
        if (name == null) throw new RuntimeException("Custom Item Name may not be null");
        if (type == null) throw new RuntimeException("Custom Item Type may not be null");
    }

    public SerializedCustomItem serialize() {
        return new SerializedCustomItem(type.key().asMinimalString(), model);
    }

}