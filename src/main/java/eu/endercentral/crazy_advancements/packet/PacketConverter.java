package eu.endercentral.crazy_advancements.packet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Optional;

import eu.endercentral.crazy_advancements.advancement.Advancement;
import eu.endercentral.crazy_advancements.advancement.AdvancementDisplay;
import eu.endercentral.crazy_advancements.advancement.AdvancementFlag;
import eu.endercentral.crazy_advancements.advancement.ToastNotification;
import io.papermc.paper.adventure.PaperAdventure;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.HolderSet;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.bukkit.craftbukkit.inventory.CraftItemStack;

public class PacketConverter {
	
	private static final AdvancementRewards advancementRewards =
		new AdvancementRewards(0, HolderSet.empty(), new ArrayList<>(), Optional.empty());
	
	private static final HashMap<Key, Float> smallestX = new HashMap<>();
	private static final HashMap<Key, Float> smallestY = new HashMap<>();
	
	public static void setSmallestX(Key tab, float smallestX) {
		PacketConverter.smallestX.put(tab, smallestX);
	}
	
	public static float getSmallestX(Key key) {
		return smallestX.containsKey(key) ? smallestX.get(key) : 0;
	}
	
	public static void setSmallestY(Key tab, float smallestY) {
		PacketConverter.smallestY.put(tab, smallestY);
	}
	
	public static float getSmallestY(Key key) {
		return smallestY.containsKey(key) ? smallestY.get(key) : 0;
	}
	
	public static float generateX(Key tab, float displayX) {
		return displayX - getSmallestX(tab);
	}
	
	public static float generateY(Key tab, float displayY) {
		return displayY - getSmallestY(tab);
	}
	
	/**
	 * Creates an NMS Advancement
	 * 
	 * @param advancement The Advancement to use as a base
	 * @return The NMS Advancement
	 */
	public static ClientboundUpdateAdvancementsPacket.PositionedAdvancement toNmsAdvancement(Advancement advancement) {
		final AdvancementDisplay display = advancement.display();
		
		final ItemStack icon = CraftItemStack.asNMSCopy(display.icon());

		final Key back = display.background();
		final Optional<ClientAsset.ResourceTexture> backgroundTexture = advancement.isRoot()
            ? Optional.of(new ClientAsset.ResourceTexture(PaperAdventure.asVanilla(back))) : Optional.empty();

		final Optional<Identifier> parent = advancement.isRoot() ? Optional.empty()
			: Optional.of(PaperAdventure.asVanilla(advancement.parent().key()));
		
		float x = generateX(advancement.tabKey(), advancement.absX());
		float y = generateY(advancement.tabKey(), advancement.absY());
		
		final DisplayInfo advDisplay = new DisplayInfo(ItemStackTemplate.fromNonEmptyStack(icon), PaperAdventure.asVanilla(advancement.isRoot() ? display.title().shadowColor(ShadowColor
			.shadowColor(0, 0, 0, 0)) : display.title()), PaperAdventure.asVanilla(display.description()), backgroundTexture,
			display.frame().getNMS(), false, false, advancement.hasFlag(AdvancementFlag.SEND_WITH_HIDDEN_BOOLEAN));

        return new ClientboundUpdateAdvancementsPacket.PositionedAdvancement(new AdvancementHolder(
            PaperAdventure.asVanilla(advancement.key()), new net.minecraft.advancements.Advancement(parent, Optional.of(advDisplay), advancementRewards,
            advancement.criteria().getCriteria(), advancement.criteria().getAdvancementRequirements(), false)), x, y);
	}
	
	/**
	 * Creates an NMS Toast Advancement
	 * 
	 * @param notification The Toast Notification to use as a base
	 * @return The NMS Advancement
	 */
	public static ClientboundUpdateAdvancementsPacket.PositionedAdvancement toNmsToastAdvancement(ToastNotification notification) {
		ItemStack icon = CraftItemStack.asNMSCopy(notification.icon());
		
		DisplayInfo advDisplay = new DisplayInfo(ItemStackTemplate.fromNonEmptyStack(icon), PaperAdventure.asVanilla(notification.message()), PaperAdventure.asVanilla(Component.text("Toast Notification")),
			Optional.empty(), notification.frame().getNMS(), true, false, true);

        return new ClientboundUpdateAdvancementsPacket.PositionedAdvancement(new AdvancementHolder(
            PaperAdventure.asVanilla(ToastNotification.NOTIFICATION_NAME), new net.minecraft.advancements.Advancement(Optional.empty(), Optional.of(advDisplay), advancementRewards,
			ToastNotification.NOTIFICATION_CRITERIA.getCriteria(), ToastNotification.NOTIFICATION_CRITERIA.getAdvancementRequirements(), false)), 0f, 0f);
	}
	
	/**
	 * Creates a Dummy Advancement<br>Internally used to generate temporary parent advancements that need to be referenced in the packet
	 * 
	 * @param name The name of the Advancement
	 * @return the Dummy Advancement
	 * @deprecated No longer required for parent dummies. Might be removed in a future version.
	 */
	@Deprecated(forRemoval = true, since = "2.1.15")
	public static net.minecraft.advancements.Advancement createDummy(Key name) {
        return new net.minecraft.advancements.Advancement(Optional.empty(), Optional.empty(), null, new HashMap<>(), new AdvancementRequirements(new ArrayList<>()), false);
	}
	
}