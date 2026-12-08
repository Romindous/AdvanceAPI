package eu.endercentral.crazy_advancements.advancement.serialized;

import eu.endercentral.crazy_advancements.CrazyAdvancementsAPI;

import eu.endercentral.crazy_advancements.advancement.AdvancementFunctionReward;
import net.kyori.adventure.key.Key;

import java.util.List;

public record SerializedAdvancement(Key name, SerializedAdvancementDisplay display, SerializedCriteria criteria,
                                    AdvancementFunctionReward reward, Key parent, float x, float y, List<String> flags) {


    public String toJson() {
        return CrazyAdvancementsAPI.getGson().toJson(this);
    }

}