package eu.endercentral.crazy_advancements.packet;

import java.util.*;
import eu.endercentral.crazy_advancements.advancement.Advancement;
import io.papermc.paper.adventure.PaperAdventure;
import net.kyori.adventure.key.Key;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.resources.Identifier;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

/**
 * Represents an Advancements Packet
 * 
 * @author Axel
 *
 */
public class AdvancementsPacket {
	
	private final Player player;
	private final boolean reset;
	private final List<Advancement> advancements;
	private final List<Key> removedAdvancements;
	
	/**
	 * Constructor for creating Advancement Packets
	 * 
	 * @param player The target Player
	 * @param reset Whether the Client will clear the Advancement Screen before adding the Advancements
	 * @param advancements A list of advancements that should be added to the Advancement Screen
	 * @param removedAdvancements A list of Keys which should be removed from the Advancement Screen
	 */
	public AdvancementsPacket(Player player, boolean reset, List<Advancement> advancements, List<Key> removedAdvancements) {
		this.player = player;
		this.reset = reset;
		this.advancements = advancements == null ? new ArrayList<>() : new ArrayList<>(advancements);
		this.removedAdvancements = removedAdvancements == null ? new ArrayList<>() : new ArrayList<>(removedAdvancements);
	}
	
	/**
	 * Gets the target Player
	 * 
	 * @return The target Player
	 */
	public Player getPlayer() {
		return player;
	}
	
	/**
	 * Gets whether the Client will clear the Advancement Screen before adding the Advancements
	 * 
	 * @return Whether the Screen should reset
	 */
	public boolean isReset() {
		return reset;
	}
	
	/**
	 * Gets a copy of the list of the added Advancements
	 * 
	 * @return The list containing the added Advancements
	 */
	public List<Advancement> getAdvancements() {
		return new ArrayList<>(advancements);
	}
	
	/**
	 * Gets a copy of the list of the removed Advancement's Keys
	 * 
	 * @return The list containing the removed Advancement's Keys
	 */
	public List<Key> getRemovedAdvancements() {
		return new ArrayList<>(removedAdvancements);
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
		for(Advancement advancement : this.advancements) {
			advancements.add(PacketConverter.toNmsAdvancement(advancement));
			progress.put(PaperAdventure.asVanilla(advancement.key()), advancement.getProgress(getPlayer()).getNmsProgress());
		}
		for(Key removed : this.removedAdvancements) {
			removedAdvancements.add(PaperAdventure.asVanilla(removed));
		}
		
		//Create Packet

        player.sendMessage("hi2 " + advancements.size());
        return new ClientboundUpdateAdvancementsPacket(isReset(), advancements, removedAdvancements, progress, true);
	}
	
	/**
	 * Sends the Packet to the target Player
	 * 
	 */
	public void send() {
		((CraftPlayer) getPlayer()).getHandle().connection.send(build(), null);
	}
	
	
}