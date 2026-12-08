package eu.endercentral.crazy_advancements.advancement;

import eu.endercentral.crazy_advancements.CrazyAdvancementsAPI;
import eu.endercentral.crazy_advancements.advancement.AdvancementDisplay.AdvancementFrame;
import eu.endercentral.crazy_advancements.advancement.criteria.Criteria;
import eu.endercentral.crazy_advancements.advancement.progress.AdvancementProgress;
import eu.endercentral.crazy_advancements.packet.ToastPacket;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;

/**
 * Represents a Toast Notification
 *
 * @author Axel
 *
 */
public record ToastNotification(ItemStack icon, Component message, AdvancementFrame frame) {

    public static final Key NOTIFICATION_NAME = Key.key(CrazyAdvancementsAPI.API_NAMESPACE, "notification");
    public static final Criteria NOTIFICATION_CRITERIA = new Criteria(1);
    public static final AdvancementProgress NOTIFICATION_PROGRESS = new AdvancementProgress(NOTIFICATION_CRITERIA.getRequirements());

    static {
        NOTIFICATION_PROGRESS.setCriteriaProgress(1);
    }

    /**
     * Constructor for creating Toast Notifications
     *
     * @param icon    The displayed Icon
     * @param message The displayed Message
     * @param frame   Determines the displayed Title and Sound Effect (evaluated client-side and modifiable via resource packs)
     */
    public ToastNotification(ItemType icon, String message, AdvancementFrame frame) {
        this(icon.createItemStack(), CrazyAdvancementsAPI.msg.deserialize(message), frame);
    }

    /**
     * Constructor for creating Toast Notifications
     *
     * @param icon    The displayed Icon
     * @param message The displayed Message
     * @param frame   Determines the displayed Title and Sound Effect (evaluated client-side and modifiable via resource packs)
     */
    public ToastNotification(ItemStack icon, String message, AdvancementFrame frame) {
        this(icon, CrazyAdvancementsAPI.msg.deserialize(message), frame);
    }

    /**
     * Sends this Toast Notification to a Player
     *
     * @param player The target Player
     */
    public void send(Player player) {
        new ToastPacket(player, true, this).send();
        new ToastPacket(player, false, this).send();
    }

}