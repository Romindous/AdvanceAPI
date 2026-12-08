package eu.endercentral.crazy_advancements.advancement;

import javax.annotation.Nullable;
import eu.endercentral.crazy_advancements.CrazyAdvancementsAPI;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.minecraft.advancements.AdvancementType;

import org.bukkit.block.BlockType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;

/**
 * Represents the Display Information of an Advancement
 * 
 * @author Axel
 *
 */
public class AdvancementDisplay {
	
	private ItemStack icon;
	private Component title, desc;
	private AdvancementFrame frame;
	private AdvancementVisibility vis;
	private @Nullable Key back;

	/**
	 *
	 * @param icon Icon {@link ItemStack}
	 * @param title Title {@link Component}
	 * @param desc Description {@link Component}
	 * @param frame {@link AdvancementFrame}
	 * @param vis When an advancement is visible
	 */
	public AdvancementDisplay(ItemStack icon, Component title, Component desc, AdvancementFrame frame, Key back, AdvancementVisibility vis) {
		this.icon = icon;
		this.title = title;
		this.desc = desc;
		this.frame = frame;
		this.back = back;
		this.vis = vis;
	}

    private AdvancementDisplay() {}

    public record Builder(AdvancementDisplay build) {

        public Builder(final ItemType icon) {
            this(new AdvancementDisplay());
            title("").describe("").frame(AdvancementFrame.TASK)
                .icon(icon).visible(AdvancementVisibility.VANILLA);
        }

        public Builder(final ItemStack icon) {
            this(new AdvancementDisplay());
            title("").describe("").frame(AdvancementFrame.TASK)
                .icon(icon).visible(AdvancementVisibility.VANILLA);
        }

        public Builder icon(final ItemStack it) {
            build.icon(it); return this;
        }

        public Builder icon(final ItemType it) {
            build.icon(it); return this;
        }

        public Builder title(final String title) {
            build.title(title); return this;
        }

        public Builder title(final Component title) {
            build.title(title); return this;
        }

        public Builder describe(final String desc) {
            build.description(desc); return this;
        }

        public Builder describe(final Component desc) {
            build.description(desc); return this;
        }

        public Builder frame(final AdvancementFrame frame) {
            build.frame(frame); return this;
        }

        public Builder back(final Key back) {
            build.background(back); return this;
        }

        public Builder back(final BlockType back) {
            build.background(back); return this;
        }

        public Builder visible(final AdvancementVisibility vis) {
            build.visibility(vis); return this;
        }
    }
	
	/**
	 * Represents the Frame of an Advancement
	 * 
	 * @author Axel
	 *
	 */
	public enum AdvancementFrame {
		
		/**
		 * A Task has the default Frame and defaults to a green Color in Completion Messages
		 */
		TASK(AdvancementType.TASK),
		/**
		 * A Goal has a rounded off Frame and defaults to a green Color in Completion Messages
		 */
		GOAL(AdvancementType.GOAL),
		/**
		 * A Challenge has a differently shaped Frame and defaults to a purple Color in Completion Messages and it's Toast plays a Sound when displayed
		 */
		CHALLENGE(AdvancementType.CHALLENGE)
		;
		
		private final AdvancementType nms;
		
		AdvancementFrame(AdvancementType nms) {
			this.nms = nms;
		}
		
		/**
		 * Get the NMS Representation of this AdvancementFrame
		 * 
		 * @return THE NMS Representation
		 */
		public AdvancementType getNMS() {
			return nms;
		}
		
		/**
		 * Parses the AdvancementFrame by it's name
		 * 
		 * @param name The case-insensitive name
		 * @return The AdvancementFrame
		 */
		public static AdvancementFrame parse(String name, final AdvancementFrame or) {
			for (AdvancementFrame frame : values())
                if (frame.name().equalsIgnoreCase(name)) return frame;
			return or;
		}
		
	}
	
	/**
	 * 
	 * @return Icon {@link ItemStack}
	 */
	public ItemStack icon() {
		return icon;
	}

	/**
	 *
	 * @return Title {@link Component}
	 */
	public Component title() {
		return title;
	}

	/**
	 *
	 * @return Title {@link Component}
	 */
	public Component description() {
		return desc;
	}
	
	/**
	 * 
	 * @return {@link AdvancementFrame}
	 */
	public AdvancementFrame frame() {
		return frame;
	}

	/**
	 *
	 * @return Background texture path
	 */
	@Nullable
	public Key background() {
		return back;
	}

    /**
     * Sets the back texture
     *
     * @param back Background Texture path
     */
    public void background(@Nullable Key back) {
        this.back = back;
    }

    /**
     * Sets the back texture
     *
     * @param back Background Texture Type
     */
    public void background(BlockType back) {
        this.back = Key.key(back.key().namespace(),
            "block/" + back.key().value());
    }
	
	/**
	 * 
	 * @param player Player to check
	 * @param advancement Advancement to check (because {@link AdvancementDisplay} is not bound to one advancement)
	 * @return true if it should be currently visible
	 */
	public boolean isVisible(Player player, Advancement advancement) {
		AdvancementVisibility visibility = visibility();
		Advancement parent = advancement.parent();
		boolean parentVisible = parent == null || parent.display().isVisible(player, parent);
		return parentVisible && visibility.isVisible(player, advancement) || advancement.isGranted(player) || (visibility.isAlwaysVisibleWhenAnyChildIsGranted() && advancement.isGrantedAfter(player));
	}
	
	/**
	 * Changes the Icon
	 * 
	 * @param icon New Icon ItemType to display
	 */
	public void icon(ItemType icon) {
		this.icon = icon.createItemStack();
	}
	
	/**
	 * Changes the Icon
	 * 
	 * @param icon New Icon to display
	 */
	public void icon(ItemStack icon) {
		this.icon = icon;
	}

	/**
	 * Changes the Title
	 *
	 * @param title New Title {@link String}
	 */
	public void title(String title) {
		this.title = CrazyAdvancementsAPI.msg.deserialize(title);
	}

	/**
	 * Changes the Title
	 *
	 * @param title New Title {@link Component}
	 */
	public void title(Component title) {
		this.title = title;
	}

	/**
	 * Changes the Description
	 *
	 * @param desc New Description {@link String}
	 */
	public void description(String desc) {
		this.desc = CrazyAdvancementsAPI.msg.deserialize(desc);
	}

	/**
	 * Changes the Description
	 *
	 * @param desc New Description {@link Component}
	 */
	public void description(Component desc) {
		this.desc = desc;
	}
	
	/**
	 * Changes the Frame
	 * 
	 * @param frame New Frame
	 */
	public void frame(AdvancementFrame frame) {
		this.frame = frame;
	}
	
	/**
	 * Changes the vis
	 * 
	 * @param vis New Visibility
	 */
	public void visibility(AdvancementVisibility vis) {
		this.vis = vis;
	}

    /**
     * Gets the {@link AdvancementVisibility}
     *
     * @return when an advancement is visible
     */
    public AdvancementVisibility visibility() {
        return vis != null ? vis : AdvancementVisibility.VANILLA;
    }
	
	
	
	
}