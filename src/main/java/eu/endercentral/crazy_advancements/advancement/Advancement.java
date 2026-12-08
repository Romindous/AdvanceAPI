package eu.endercentral.crazy_advancements.advancement;


import java.security.SecureRandom;
import java.util.*;
import eu.endercentral.crazy_advancements.advancement.AdvancementDisplay.AdvancementFrame;
import eu.endercentral.crazy_advancements.advancement.criteria.Criteria;
import eu.endercentral.crazy_advancements.advancement.progress.AdvancementProgress;
import eu.endercentral.crazy_advancements.manager.AdvancementManager;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Represents an Advancement
 * 
 * @author Axel
 * 
 */
public class Advancement implements Keyed {

    private static final SecureRandom srnd = new SecureRandom();
    private static final Key DEF_BACK = Key.key("block/stone");

    private final Key name;
	private final AdvancementDisplay display;
	private Criteria criteria = new Criteria(1);
	private AdvancementReward reward;
	
	private final Advancement parent;
	private final Set<Advancement> children = new HashSet<>();
    private final List<AdvancementFlag> flags;

	private HashMap<UUID, Boolean> savedVisibilityStatus;
    private float dX = 0f, dY = 0f;
    private int size;
	
	private final HashMap<String, AdvancementProgress> progressMap = new HashMap<>();

    /**
	 * Constructor for Advancements with a parent, will always add itself as a child
	 * 
	 * @param parent Parent advancement
	 * @param name Unique Identifier
	 * @param display The Display of the Advancement
	 * @param flags The flags which apply to this Advancement
	 */
	public Advancement(Advancement parent, Key name, AdvancementDisplay display, AdvancementFlag... flags) {
		this.name = name;
		this.display = display;
		this.flags = Arrays.asList(flags);
        this.parent = parent;
        this.parent.addChild(this);
	}
	
	/**
	 * Constructor for Root Advancements
	 * 
	 * @param name Unique Identifier
	 * @param display The Display of the Advancement
	 * @param flags The flags which apply to this Advancement
	 */
	public Advancement(Key name, AdvancementDisplay display, AdvancementFlag... flags) {
		this.parent = null;
        this.name = name;
		this.display = display;
		this.flags = Arrays.asList(flags);
        if (display.background() == null)
            display.background(DEF_BACK);
	}

    /**
	 * Get the Unique Identifier of this Advancement
	 * 
	 * @return The Unique Identifier for this Advancement
	 */
	public Key key() {
		return name;
	}
	
	/**
	 * Checks whether this Advancement has a specific Name
	 * 
	 * @param key Key to check
	 * @return true if {@link Advancement} name and key share the same namespace and name
	 */
	public boolean hasName(Key key) {
		return name.equals(key);
	}
	
	/**
	 * Get the Display of this Advancement
	 * 
	 * @return the Display of this Advancement
	 */
	public AdvancementDisplay display() {
		return display;
	}
	
	/**
	 * Sets the required Criteria that needs to be met in order to complete this Advancement
	 * 
	 * @param criteria The required Criteria
	 */
	public void criteria(Criteria criteria) {
		this.criteria = criteria;
		this.progressMap.clear();
	}
	
	/**
	 * Gets the required Criteria that needs to be met in order to complete this Advancement
	 * 
	 * @return The required Criteria
	 */
	public Criteria criteria() {
		return criteria;
	}
	
	/**
	 * Sets the Reward of this Advancement
	 * 
	 * @param reward The Reward that should be given to Players upon completing this Advancement
	 */
	public void reward(AdvancementReward reward) {
		this.reward = reward;
	}
	
	/**
	 * Gets the Reward of this Advancement
	 * 
	 * @return The Reward that gets awarded to Players upon completing this Advancement
	 */
	public AdvancementReward reward() {
		return reward;
	}
	
	/**
	 * Gets the Parent of this Advancement
	 * 
	 * @return The Parent of this Advancement
	 */
	public Advancement parent() {
		return parent;
	}
	
	/**
	 * Gets whether this Advancement is a Root Advancement
	 * 
	 * @return Whether this Advancement is a Root Advancement
	 */
	public boolean isRoot() {
		return parent == null;
	}
	
	/**
	 * Registers a Child
	 * 
	 * @param adv The Child
	 */
	private void addChild(Advancement adv) {
		if(adv.parent == this) children.add(adv);
	}
	
	/**
	 * Gets all direct Children
	 * 
	 * @return All direct Children
	 */
	public HashSet<Advancement> children() {
		return new HashSet<>(children);
	}
	
	/**
	 * Gets the Root Advancement
	 * 
	 * @return The Root Advancement
	 */
	public Advancement root() {
        return parent == null ? this : parent.root();
	}
	
	/**
	 * Gets the Tab
	 * 
	 * @return Key of the Tabs Root Advancement
	 */
	public Key tabKey() {
		return root().key();
	}
	
	/**
	 * Gets all parents and children
	 * 
	 * @return All parents and children
	 */
	public List<Advancement> allFamily() {
		List<Advancement> row = new ArrayList<>();
		row.add(this);
		if(parent != null) {
			for(Advancement untilRow : parent.allParents()) {
				if(!row.contains(untilRow)) row.add(untilRow);
			}
			Collections.reverse(row);
		}
		for(Advancement child : children()) {
			for(Advancement afterRow : child.allChildren()) {
				if(!row.contains(afterRow)) row.add(afterRow);
			}
		}
		return row;
	}
	
	/**
	 * Gets all parents
	 * 
	 * @return All parents
	 */
	public List<Advancement> allParents() {
		List<Advancement> advs = new ArrayList<>();
        for (Advancement pr = parent; pr != null; pr = pr.parent)
            advs.add(pr);
		return advs;
	}
	
	/**
	 * Gets all children
	 * 
	 * @return All children
	 */
	public List<Advancement> allChildren() {
        final List<Advancement> advs = new LinkedList<>();
        includeAll(advs); return advs;
	}

    private void includeAll(final List<Advancement> advs) {
        for (Advancement ch : children) {
            advs.add(ch); ch.includeAll(advs);
        }
    }

    /**
     * Gets only final children
     *
     * @return Final children
     */
    public List<Advancement> finChildren() {
        final List<Advancement> advs = new LinkedList<>();
        includeFin(advs); return advs;
    }

    private void includeFin(final List<Advancement> advs) {
        if (children.isEmpty()) advs.add(this);
        else for (Advancement ch : children)
            ch.includeFin(advs);
    }

    /**
     * Gets the relative X coordinate
     *
     * @return relative X coordinate
     */
    public float dX() {
        return dX;
    }

    /**
     * Gets the relative y coordinate
     *
     * @return relative y coordinate
     */
    public float dY() {
        return dY;
    }

    /**
     * Changes the relative x coordinate
     *
     * @param x relative x coordinate
     */
    public void dX(float x) {
        this.dX = x;
    }

    /**
     * Changes the relative y coordinate
     *
     * @param y relative y coordinate
     */
    public void dY(float y) {
        this.dY = y;
    }

    /**
     * Changes the relative coordinates
     *
     * @param dX relative dX coordinate
     * @param dY relative dY coordinate
     */
    public void offset(float dX, float dY) {
        dX(dX); dY(dY);
    }

    /**
     * Gets the absolute x coordinate
     *
     * @return absolute x coordinate
     */
    public float absX() {
        return parent == null ? dX : parent.absX() + dX;
    }

    /**
     * Gets the absolute y coordinate
     *
     * @return absolute y coordinate
     */
    public float absY() {
        return parent == null ? dY : parent.absY() + dY;
    }

    /**
     * Positions and alligns the children of this advancement in the 2D tab.
     * This should usually be done for the root, unless you
     * plan to separate them to sections withing the tab
     *
     * @param shift whether to randomly offset final positions
     */
    public void arrange(final boolean shift) {
        position(finChildren(), shift);
    }

    private static final float DEF_DX = 1.6f;
    private static final float SHIFT = 0.25f;
    private static final float DEF_DY = 1.2f;
    private void position(final List<Advancement> fin, boolean shift) {
        if (fin.isEmpty()) return;
        final Advancement[] chlds = children.toArray(Advancement[]::new);
        final int[] sizes = new int[chlds.length];
        for (int i = 0; i != chlds.length; i++) {
            final List<Advancement> fch = chlds[i].finChildren();
            chlds[i].position(fch, true); sizes[i] = Math.max(1, fch.size());
        }
        final float start = fin.size() * 0.5f;
        int cnt = 0;
        for (int i = 0; i != chlds.length; i++) {
            final float pos = start - cnt - (sizes[i] * 0.5f);
            if (shift) chlds[i].offset(Math.max(DEF_DX - Math.abs(pos) * SHIFT, 0f)
                + (srnd.nextFloat() - 0.5f) * SHIFT, pos * DEF_DY + (srnd.nextFloat() - 0.5f) * SHIFT);
            else chlds[i].offset(Math.max(DEF_DX - Math.abs(pos) * SHIFT, 0f), pos * DEF_DY);
            cnt += sizes[i];
        }
    }
	
	/**
	 * Checks whether any parents have been granted
	 * 
	 * @param player Player to check
	 * @return true if any parent is granted
	 */
	public boolean isGrantedUntil(Player player) {
		for(Advancement until : allParents()) {
			if(until.isGranted(player)) return true;
		}
		return false;
	}
	
	/**
	 * Checks whether any children have been granted
	 * 
	 * @param player Player to check
	 * @return true if any child is granted
	 */
	public boolean isGrantedAfter(Player player) {
		for(Advancement after : allChildren()) {
			if(after.isGranted(player)) return true;
		}
		return false;
	}
	
	/**
	 * Gets a player's progress
	 * 
	 * @param player The player to check
	 * @return The progress
	 */
	public AdvancementProgress getProgress(Player player) {
		return getProgress(player.getUniqueId());
	}
	
	/**
	 * Gets a Player's progress
	 * 
	 * @param uuid The uuid of the player to check
	 * @return The Player's progress
	 */
	public AdvancementProgress getProgress(UUID uuid) {
		if(!progressMap.containsKey(uuid.toString())) {
			progressMap.put(uuid.toString(), new AdvancementProgress(criteria().getRequirements()));
		}
		return progressMap.get(uuid.toString());
	}
	
	/**
	 * Unloads the progress<br>
	 * Will not update the player, use {@link AdvancementManager#unloadProgress(Player player, Advancement... advancements)} for online Players
	 * 
	 * @param player Player to unload progress
	 */
	public void unloadProgress(Player player) {
		unloadProgress(player.getUniqueId());
	}
	
	/**
	 * Unloads the progress<br>
	 * Will not update the player, use {@link AdvancementManager#unloadProgress(UUID uuid, Advancement... advancements)} for online Players
	 * 
	 * @param uuid UUID of Player to unload progress
	 */
	public void unloadProgress(UUID uuid) {
		progressMap.remove(uuid.toString());
	}
	
	/**
	 * Checks whether this Adavncement is granted to a certain player
	 * 
	 * @param player Player to check
	 * @return true if advancement is granted
	 */
	public boolean isGranted(Player player) {
		return getProgress(player).isDone();
	}
	
	/**
	 * Checks whether this Adavncement is granted to a certain player
	 * 
	 * @param uuid The uuid of the Player to check
	 * @return true if advancement is granted
	 */
	public boolean isGranted(UUID uuid) {
		return getProgress(uuid).isDone();
	}
	
	/**
	 * Gets a list of the applied Flags
	 * 
	 * @return The list containing the flags
	 */
	public List<AdvancementFlag> getFlags() {
		return new ArrayList<>(flags);
	}
	
	/**
	 * Checks whether this advancement has a certain flag
	 * 
	 * @param flag The flag to check for
	 * @return Whether this advancement has the specified flag
	 */
	public boolean hasFlag(AdvancementFlag flag) {
		return flags.contains(flag);
	}
	
	/**
	 * Saves the current Visibility Status for a Player, later the visibility is checked against this value to decide whether it changed
	 * 
	 * @param player The Player to save the Visibility Status for
	 * @param visible Whether the Visibility Status is true or false
	 */
	public void saveVisibilityStatus(Player player, boolean visible) {
		if(savedVisibilityStatus == null) savedVisibilityStatus = new HashMap<>();
		savedVisibilityStatus.put(player.getUniqueId(), visible);
	}
	
	/**
	 * Gets the last saved Visibility Status
	 * 
	 * @param player The Player to check
	 * @return The Visibility Status
	 */
	public boolean getVisibilityStatus(Player player) {
		if(savedVisibilityStatus == null) savedVisibilityStatus = new HashMap<>();
		if(!savedVisibilityStatus.containsKey(player.getUniqueId())) savedVisibilityStatus.put(player.getUniqueId(), display().isVisible(player, this));
		return savedVisibilityStatus.get(player.getUniqueId());
	}
	
	/**
	 * Unloads the Visibility Status for a Player<br>
	 * Should only be run after somebody disconnects to free up RAM
	 * 
	 * @param player The Player to Unload Visibility
	 */
	public void unloadVisibilityStatus(Player player) {
		if(savedVisibilityStatus == null) return;
		savedVisibilityStatus.remove(player.getUniqueId());
	}
	
	/**
	 * Unloads the Visibility Status for a Player<br>
	 * Should only be run after somebody disconnects to free up RAM
	 * 
	 * @param uuid The UUID of Player to Unload Visibility
	 */
	public void unloadVisibilityStatus(UUID uuid) {
		savedVisibilityStatus.remove(uuid);
	}
	
	/**
	 * Gets a Toast Notification for this Advancement
	 * 
	 * @return The Toast Notification
	 */
	public ToastNotification getToastNotification() {
        return new ToastNotification(display().icon(), display().title(), display().frame());
	}
	
	/**
	 * Sends a Toast regardless if the Player has it in one of their Advancement Managers or not
	 * 
	 * @param player Player who should see the Toast Message
	 */
	public void displayToast(Player player) {
		ToastNotification notification = getToastNotification();
		notification.send(player);
	}

	/**
	 * Gets an Advancement Message
	 *
	 * @param player Player who has recieved the advancement
	 * @return The Advancement Message as a Base Component
	 */
	public Component message(Player player) {
        final TranslatableComponent message = Component
            .translatable("chat.type.advancement." + display.frame().name().toLowerCase());
		final Component title = Component.text("[").append(display.title())
            .append(Component.text("] {")).append(display.description()).append(Component.text("}"))
			.color(display().frame() == AdvancementFrame.CHALLENGE ? NamedTextColor.DARK_PURPLE : NamedTextColor.GREEN)
			.hoverEvent(HoverEvent.showText(display.title().appendNewline().append(display.description())));
		return player.displayName().append(message).append(title);
	}
	
	/**
	 * Displays an Advancement Message to every Player saying Player has completed said advancement<br>
	 * Note that this doesn't grant the advancement
	 * 
	 * @param player Player who has recieved the advancement
	 */
	public void displayMessageToEverybody(Player player) {
		final Component msg = message(player);
		for(final Player online : Bukkit.getOnlinePlayers()) {
			online.sendMessage(msg);
		}
	}
	
	@Override
	public boolean equals(Object obj) {
		return obj instanceof final Advancement adv && key().equals(adv.key());
	}

    @Override
    public int hashCode() {
        return name.hashCode();
    }
}