package eu.endercentral.crazy_advancements.packet;

import java.util.*;
import eu.endercentral.crazy_advancements.advancement.ToastNotification;
import io.papermc.paper.adventure.PaperAdventure;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.resources.Identifier;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

/**
 * Represents an Advancements Packet for Toast Notifications
 *
 * @author Axel
 */
public record ToastPacket(Player player, boolean add, ToastNotification notification) {

    public static final Identifier NOTE_KEY = PaperAdventure.asVanilla(ToastNotification.NOTIFICATION_NAME);

    /**
	 * Constructor for creating Toast Packets
	 *
	 * @param player       The target Player
	 * @param add          Whether to add or remove the Advancement
	 * @param notification The Notification
	 */
	public ToastPacket {
	}

	/**
	 * Gets the target Player
	 *
	 * @return The target Player
	 */
	@Override
	public Player player() {
		return player;
	}

	/**
	 * Gets whether the Advancement is added or removed
	 *
	 * @return Whether the Advancement is added or removed
	 */
	@Override
	public boolean add() {
		return add;
	}

	/**
	 * Gets the Notification
	 *
	 * @return The Notification
	 */
	@Override
	public ToastNotification notification() {
		return notification;
	}

	/**
	 * Builds a packet that can be sent to a Player
	 *
	 * @return The Packet
	 */
	public ClientboundUpdateAdvancementsPacket build() {
		//Create Lists
		List<ClientboundUpdateAdvancementsPacket.PositionedAdvancement> advancements = new ArrayList<>();
		Set<Identifier> removedAdvancements = new HashSet<>();
		Map<Identifier, AdvancementProgress> progress = new HashMap<>();

		//Populate Lists
		if (add) {
			advancements.add(PacketConverter.toNmsToastAdvancement(notification()));
			progress.put(NOTE_KEY, ToastNotification.NOTIFICATION_PROGRESS.getNmsProgress());
		} else {
			removedAdvancements.add(NOTE_KEY);
		}

        return new ClientboundUpdateAdvancementsPacket(false, advancements, removedAdvancements, progress, true);
	}

	/**
	 * Sends the Packet to the target Player
	 */
	public void send() {
		ClientboundUpdateAdvancementsPacket packet = build();
		((CraftPlayer) player()).getHandle().connection.send(packet);
	}


}