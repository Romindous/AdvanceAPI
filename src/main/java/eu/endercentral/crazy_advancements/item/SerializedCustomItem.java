package eu.endercentral.crazy_advancements.item;


import eu.endercentral.crazy_advancements.CrazyAdvancementsAPI;
import net.kyori.adventure.key.Key;

public record SerializedCustomItem(String item, Key model) {

    public CustomItem deserialize(Key name) {
        return new CustomItem(name, CrazyAdvancementsAPI.item(name), model);
    }

}