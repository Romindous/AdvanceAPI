package eu.endercentral.crazy_advancements;

import javax.annotation.Nullable;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.*;
import com.google.gson.*;
import eu.endercentral.crazy_advancements.advancement.*;
import eu.endercentral.crazy_advancements.advancement.AdvancementDisplay.AdvancementFrame;
import eu.endercentral.crazy_advancements.advancement.criteria.CriteriaType;
import eu.endercentral.crazy_advancements.advancement.progress.GenericResult;
import eu.endercentral.crazy_advancements.advancement.progress.GrantCriteriaResult;
import eu.endercentral.crazy_advancements.advancement.serialized.SerializedAdvancement;
import eu.endercentral.crazy_advancements.advancement.serialized.SerializedAdvancementDisplay;
import eu.endercentral.crazy_advancements.command.ProgressChangeOperation;
import eu.endercentral.crazy_advancements.item.CustomItem;
import eu.endercentral.crazy_advancements.item.SerializedCustomItem;
import eu.endercentral.crazy_advancements.manager.AdvancementManager;
import eu.endercentral.crazy_advancements.packet.AdvancementsPacket;
import io.papermc.paper.adventure.PaperAdventure;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.ImpossibleTrigger;
import net.minecraft.network.protocol.game.ClientboundSelectAdvancementsTabPacket;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Registry;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Represents the API's Plugin
 *
 * @author Axel
 *
 */
public class CrazyAdvancementsAPI extends JavaPlugin implements Listener {

    public static final String API_NAMESPACE = "crazy_advancements";

    private static final Gson gson = new GsonBuilder().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
    private static final Registry<ItemType> ITEMS = RegistryAccess.registryAccess().getRegistry(RegistryKey.ITEM);
    private static final List<String> SELECTORS = Arrays.asList("@a", "@p", "@s", "@r");

    /**
     * Criterion Instance for Internal Use
     */
    public static final Criterion<?> CRITERION = new Criterion<>(new ImpossibleTrigger(), new ImpossibleTrigger.TriggerInstance());
    public static final MiniMessage msg = MiniMessage.miniMessage();


    private static CrazyAdvancementsAPI instance;
    private static AdvancementPacketReceiver packetReciever;
    private static final HashMap<String, Key> activeTabs = new HashMap<>();

    private final List<CustomItem> customItems = new ArrayList<>();
    private AdvancementManager fileAdvancementManager;

    /**
     * Reloads the API<br>
     * Currently reloads JSON Advancements and Custom Item Definitions
     */
    public void reload() {
        loadCustomItems();
        reloadFileAdvancements();
    }

    private void reloadFileAdvancements() {
        if(fileAdvancementManager != null) {
            for(Player player : new ArrayList<>(fileAdvancementManager.getPlayers())) {
                fileAdvancementManager.removePlayer(player);
            }
            fileAdvancementManager.resetAccessible();
        }
        fileAdvancementManager = new AdvancementManager(Key.key(API_NAMESPACE, "file"));
        fileAdvancementManager.makeAccessible();
        loadFileAdvancements();

        for(Player player : Bukkit.getOnlinePlayers()) {
            packetReciever.initPlayer(player);
            fileAdvancementManager.loadProgress(player);
            fileAdvancementManager.addPlayer(player);
        }
    }

    @Override
    public void onLoad() {
        instance = this;
        loadCustomItems();
        fileAdvancementManager = new AdvancementManager(Key.key(API_NAMESPACE, "file"));
        fileAdvancementManager.makeAccessible();
        loadFileAdvancements();
    }

    private void loadCustomItems() {
        File location = new File(getDataFolder().getAbsolutePath() + File.separator + "custom_items" + File.separator);

        customItems.clear();

        location.mkdirs();
        File[] files = location.listFiles();
        for(File file : files) {
            if(file.isDirectory()) {
                String namespace = file.getName();
                customItems.addAll(loadCustomItemsFromNamespace(namespace, "", file));
            }
        }

        getLogger().info("Loaded " + customItems.size() + " Custom Items");
    }

    private List<CustomItem> loadCustomItemsFromNamespace(String namespace, String path, File location) {
        File[] files = location.listFiles();

        List<CustomItem> items = new ArrayList<>();

        for(File file : files) {
            if(file.isDirectory()) {
                items.addAll(loadCustomItemsFromNamespace(namespace, path + file.getName() + "/", file));
            } else if(file.isFile() && file.getName().endsWith(".json")) {
                FileReader os = null;
                try {
                    os = new FileReader(file);

                    JsonElement element = JsonParser.parseReader(os);
                    os.close();

                    SerializedCustomItem item = gson.fromJson(element, SerializedCustomItem.class);

                    String fileName = file.getName();
                    String key = fileName.substring(0, fileName.length() - 5);//Remove .json
                    items.add(item.deserialize(Key.key(namespace, path + key)));
                } catch (Exception e) {
                    if(os != null) {
                        try {
                            os.close();
                        } catch (IOException e1) {
                            e1.printStackTrace();
                        }
                    }
                    getLogger().warning("Unable to load Custom Item from File " + namespace + "/" + file.getName() + ": " + e.getLocalizedMessage());
                }
            }
        }
        return items;
    }

    private void loadFileAdvancements() {
        File location = new File(getDataFolder().getAbsolutePath() + File.separator + "advancements" + File.separator);

        HashMap<Key, SerializedAdvancement> advancements = new HashMap<Key, SerializedAdvancement>();

        location.mkdirs();
        File[] files = location.listFiles();
        for(File file : files) {
            if(file.isDirectory()) {
                String namespace = file.getName();
                advancements.putAll(loadAdvancementsFromNamespace(namespace, "", file));
            }
        }

        List<Key> missingAdvancements = new ArrayList<>(advancements.keySet());
        HashMap<Key, Advancement> createdAdvancements = new HashMap<Key, Advancement>();

        while(missingAdvancements.size() > 0) {
            Iterator<Key> missingIterator = missingAdvancements.iterator();
            int processedAdvancements = 0;

            while(missingIterator.hasNext()) {
                Key name = missingIterator.next();
                SerializedAdvancement serializedAdvancement = advancements.get(name);
                Key parent = serializedAdvancement.parent();

                if(parent == null || createdAdvancements.containsKey(parent)) {
                    SerializedAdvancementDisplay serialAdvDis = serializedAdvancement.display();

                    //Generate Display
                    ItemStack icon = getItemStack(serialAdvDis.getIcon());
                    Component title = serialAdvDis.getTitle().deserial();
                    Component description = serialAdvDis.getDescription().deserial();
                    AdvancementFrame frame = AdvancementFrame.parse(serialAdvDis.getFrame(), AdvancementFrame.TASK);
                    AdvancementVisibility visibility = AdvancementVisibility.parseVisibility(serialAdvDis.getVisibility());

                    final String back = serialAdvDis.getBackgroundTexture();
                    AdvancementDisplay display = new AdvancementDisplay(icon, title,
                        description, frame, back == null ? null : Key.key(back), visibility);

                    //Generate Advancement
                    List<AdvancementFlag> flags = new ArrayList<>();
                    if(serializedAdvancement.flags() != null) {
                        for(String flagName : serializedAdvancement.flags()) {
                            flags.add(AdvancementFlag.valueOf(flagName.toUpperCase(Locale.ROOT)));
                        }
                    }

                    Advancement advancement = new Advancement(parent == null ? null : createdAdvancements.get(parent), name, display, flags.toArray(AdvancementFlag[]::new));

                    advancement.offset(serializedAdvancement.x(), serializedAdvancement.y());

                    if(serializedAdvancement.criteria() != null) {
                        advancement.criteria(serializedAdvancement.criteria().deserialize());
                    }
                    advancement.reward(serializedAdvancement.reward());

                    //Register
                    fileAdvancementManager.add(advancement);
                    missingIterator.remove();
                    createdAdvancements.put(name, advancement);
                    processedAdvancements++;
                }
            }

            //Abort adding Advancements if no advancements were able to be processed
            if(processedAdvancements == 0) {
                for(Key name : missingAdvancements) {
                    getLogger().warning("Unable to load Advancement " + name + ": Parent does not exist");
                }
                break;
            }
        }
    }

    private HashMap<Key, SerializedAdvancement> loadAdvancementsFromNamespace(String namespace, String path, File location) {
        File[] files = location.listFiles();

        HashMap<Key, SerializedAdvancement> advancements = new HashMap<Key, SerializedAdvancement>();

        for(File file : files) {
            if(file.isDirectory()) {
                advancements.putAll(loadAdvancementsFromNamespace(namespace, path + file.getName() + "/", file));
            } else if(file.isFile() && file.getName().endsWith(".json")) {
                FileReader os = null;
                try {
                    os = new FileReader(file);

                    JsonElement element = JsonParser.parseReader(os);
                    os.close();

                    SerializedAdvancement advancement = gson.fromJson(element, SerializedAdvancement.class);

                    String fileName = file.getName();
                    String key = fileName.substring(0, fileName.length() - 5);//Remove .json
                    advancements.put(Key.key(namespace, path + key), advancement);
                } catch (Exception e) {
                    if(os != null) {
                        try {
                            os.close();
                        } catch (IOException e1) {
                            e1.printStackTrace();
                        }
                    }
                    getLogger().warning("Unable to load Advancement from File " + namespace + "/" + file.getName() + ": " + e.getLocalizedMessage());
                }
            }
        }
        return advancements;
    }

    @Override
    public void onEnable() {
        //Init Packet Receiver
        packetReciever = new AdvancementPacketReceiver();

        for(Player player : Bukkit.getOnlinePlayers()) {
            packetReciever.initPlayer(player);
            fileAdvancementManager.loadProgress(player);
            fileAdvancementManager.addPlayer(player);
        }

        //Register Events
        Bukkit.getPluginManager().registerEvents(this, this);

        /*final Advancement root = new Advancement(Key.key("root"), new AdvancementDisplay.Builder(ItemType.ACACIA_CHEST_BOAT).back(BlockType.ACACIA_LOG).title("Root").build());

        final Advancement r1 = new Advancement(root, Key.key("r1"), new AdvancementDisplay.Builder(ItemType.DIAMOND)
            .visible(AdvancementVisibility.ALWAYS).title("Dia").build());
        final Advancement r1c1 = new Advancement(r1, Key.key("r1c1"), new AdvancementDisplay.Builder(ItemType.DIAMOND_AXE)
            .frame(AdvancementFrame.CHALLENGE).visible(AdvancementVisibility.ALWAYS).title("Axe").build());
        final Advancement r1c2 = new Advancement(r1, Key.key("r1c2"), new AdvancementDisplay.Builder(ItemType.DIAMOND_SPEAR)
            .frame(AdvancementFrame.GOAL).visible(AdvancementVisibility.ALWAYS).title("Spear").build());

        final Advancement r2 = new Advancement(root, Key.key("r2"), new AdvancementDisplay.Builder(ItemType.ACACIA_DOOR)
            .visible(AdvancementVisibility.ALWAYS).title("Door").build());

        root.arrange(true);

        fileAdvancementManager.add(root, r1, r2, r1c1, r1c2);*/
    }

    @Override
    public void onDisable() {
        for(Player player : Bukkit.getOnlinePlayers()) {
            AdvancementsPacket packet = new AdvancementsPacket(player, true, null, null);
            packet.send();
        }
    }

    /**
     * Gets the Instance
     *
     * @return The Instance
     */
    public static CrazyAdvancementsAPI getInstance() {
        return instance;
    }

    /**
     * Gets the Gson Instance
     *
     * @return The Gson Instance
     */
    public static Gson getGson() {
        return gson;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player player = e.getPlayer();
        packetReciever.initPlayer(player);

        //Add Player to File Advancement Manager
        fileAdvancementManager.loadProgress(player);
        Bukkit.getScheduler().runTaskLater(this, () -> fileAdvancementManager.addPlayer(player), 2);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        packetReciever.close(e.getPlayer(), packetReciever.getHandlers().get(e.getPlayer().getName()));

        //Unload Progress in the File Advancement Manager
        fileAdvancementManager.unloadProgress(e.getPlayer().getUniqueId());
        fileAdvancementManager.unloadVisibilityStatus(e.getPlayer().getUniqueId());
    }

    /**
     * Clears the active tab
     *
     * @param player The player whose Tab should be cleared
     */
    public static void clearActiveTab(Player player) {
        setActiveTab(player, null, true);
    }

    /**
     * Sets the active tab
     *
     * @param player The player whose Tab should be changed
     * @param rootAdvancement The name of the tab to change to
     */
    public static void setActiveTab(Player player, String rootAdvancement) {
        setActiveTab(player, Key.key(rootAdvancement));
    }

    /**
     * Sets the active tab
     *
     * @param player The player whose Tab should be changed
     * @param rootAdvancement The name of the tab to change to
     */
    public static void setActiveTab(Player player, @Nullable Key rootAdvancement) {
        setActiveTab(player, rootAdvancement, true);
    }

    static void setActiveTab(Player player, Key rootAdvancement, boolean update) {
        if(update) {
            ClientboundSelectAdvancementsTabPacket packet = new ClientboundSelectAdvancementsTabPacket(rootAdvancement == null ? null : PaperAdventure.asVanilla(rootAdvancement));
            ((CraftPlayer)player).getHandle().connection.send(packet);
        }
        activeTabs.put(player.getUniqueId().toString(), rootAdvancement);
    }

    /**
     * Gets the active tab
     *
     * @param player Player to check
     * @return The active Tab
     */
    public static Key getActiveTab(Player player) {
        return activeTabs.get(player.getUniqueId().toString());
    }

    private static final String noPermission = "§cI'm sorry but you do not have permission to perform this command. Please contact the server administrator if you believe that this is an error.";
    private static final String commandIncompatible = "§cThis Command is incompatible with your Arguments!";

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if(cmd.getName().equalsIgnoreCase("showtoast")) {
            if(sender.hasPermission("crazyadvancements.command.*") || sender.hasPermission("crazyadvancements.command.showtoast")) {
                if(args.length >= 3) {
                    try {
                        List<Player> players = new ArrayList<>();
                        for(Entity entity : Bukkit.selectEntities(sender, args[0])) {
                            if(entity instanceof Player) {
                                players.add((Player) entity);
                            }
                        }

                        if(players.size() > 0) {
                            ItemStack stack = getItemStack(args[1], sender);

                            if(stack != null) {
                                int messageStartIndex = 2;
                                AdvancementFrame frame = AdvancementFrame.parse(args[2], null);
                                if(frame == null) {
                                    frame = AdvancementFrame.TASK;
                                } else {
                                    messageStartIndex = 3;
                                }
                                String message = args[messageStartIndex];
                                if(args.length > messageStartIndex + 1) {
                                    for(int i = messageStartIndex + 1; i < args.length; i++) {
                                        message += " " + args[i];
                                    }
                                }

                                for(Player player : players) {
                                    ToastNotification toast = new ToastNotification(stack, message, frame);
                                    toast.send(player);
                                }

                                sender.sendMessage(players.size() == 1 ? "§aSuccessfully displayed Toast to §b" + players.getFirst().getName() + "§a!" : "§aSuccessfully displayed Toast to §e" + players.size() + "§aPlayers!");
                            } else {
                                sender.sendMessage("§c'" + args[1] + "' isn't a valid Item ItemType");
                            }
                        } else {
                            sender.sendMessage(args[0].startsWith("@") ? "§cNo Player found for Selector §e" + args[0] + "§c" : "§cCan't find Player '§e" + args[0] + "§c'");
                        }
                    } catch(Exception ex) {
                        ex.printStackTrace();
                        sender.sendMessage(commandIncompatible);
                    }


                } else {
                    sender.sendMessage("§cUsage: §r" + cmd.getUsage());
                }
            } else {
                sender.sendMessage(noPermission);
            }
            return true;
        }

        if(cmd.getName().equalsIgnoreCase("grant") || cmd.getName().equalsIgnoreCase("revoke")) {
            boolean grant = cmd.getName().equalsIgnoreCase("grant");
            if(sender.hasPermission("crazyadvancements.command.*") || sender.hasPermission("crazyadvancements.command.grantrevoke")) {
                if(args.length >= 3) {
                    try {
                        List<Player> players = new ArrayList<>();
                        for(Entity entity : Bukkit.selectEntities(sender, args[0])) {
                            if(entity instanceof Player) {
                                players.add((Player) entity);
                            }
                        }

                        if(players.size() > 0) {
                            AdvancementManager manager = AdvancementManager.getAccessibleManager(Key.key(args[1]));

                            if(manager != null) {
                                for(Player player : players) {
                                    if(manager.getPlayers().contains(player)) {
                                        Advancement advancement = manager.getAdvancement(Key.key(args[2]));

                                        if(advancement != null) {
                                            if(args.length >= 4) {

                                                String[] convertedCriteria = Arrays.copyOfRange(args, 3, args.length);

                                                boolean success = false;

                                                if(grant) {
                                                    if(!advancement.isGranted(player)) {
                                                        GrantCriteriaResult result = manager.grantCriteria(player, advancement, convertedCriteria);
                                                        success = result == GrantCriteriaResult.CHANGED;
                                                    }
                                                } else {
                                                    GenericResult result = manager.revokeCriteria(player, advancement, convertedCriteria);
                                                    success = result == GenericResult.CHANGED;
                                                }

                                                String criteriaString = "§c" + convertedCriteria[0];
                                                if(convertedCriteria.length > 1) {
                                                    for(String criteria : Arrays.copyOfRange(convertedCriteria, 1, convertedCriteria.length - 1)) {
                                                        criteriaString += "§a, §c" + criteria;
                                                    }
                                                    criteriaString += " §aand §c" + convertedCriteria[convertedCriteria.length - 1];
                                                }

                                                if(success) {
                                                    if(fileAdvancementManager.equals(manager)) {
                                                        fileAdvancementManager.saveProgress(player, advancement);
                                                    }
                                                    sender.sendMessage("§aSuccessfully " + (grant ? "granted" : "revoked") + " Criteria " + criteriaString + " §afor '§e" + advancement.key() + "§a' " + (grant ? "to" : "from") + " §b" + player.getName());
                                                } else {
                                                    sender.sendMessage("§cCriteria " + criteriaString + " §afor '§e" + advancement.key() + "§c' " + (grant ? "is already granted to" : "is already not granted to") + " §b" + player.getName());
                                                }

                                            } else {
                                                boolean success = false;

                                                if(grant) {
                                                    if(!advancement.isGranted(player)) {
                                                        GenericResult result = manager.grantAdvancement(player, advancement);
                                                        success = result == GenericResult.CHANGED;
                                                    }
                                                } else {
                                                    GenericResult result = manager.revokeAdvancement(player, advancement);
                                                    success = result == GenericResult.CHANGED;
                                                }

                                                if(success) {
                                                    if(fileAdvancementManager.equals(manager)) {
                                                        fileAdvancementManager.saveProgress(player, advancement);
                                                    }
                                                    sender.sendMessage("§aSuccessfully " + (grant ? "granted" : "revoked") + " Advancement '§e" + advancement.key() + "§a' " + (grant ? "to" : "from") + " §b" + player.getName());
                                                } else {
                                                    sender.sendMessage("§cAdvancement '§e" + advancement.key() + "§c' " + (grant ? "is already granted to" : "is already not granted to") + " §b" + player.getName());
                                                }
                                            }

                                        } else {
                                            sender.sendMessage("§cAdvancement with Name '§e" + args[2] + "§c' does not exist in '§e" + args[1] + "§c'");
                                        }
                                    } else {
                                        sender.sendMessage("§c'§e" + args[1] + "§c' does not contain Player '§e" + args[0] + "§c'");
                                    }
                                }
                            } else {
                                sender.sendMessage("§cManager with Name '§e" + args[1] + "§c' does not exist");
                            }
                        } else {
                            sender.sendMessage(args[0].startsWith("@") ? "§cNo Player found for Selector §e" + args[0] + "§c" : "§cCan't find Player '§e" + args[0] + "§c'");
                        }

                    } catch(Exception ex) {
                        ex.printStackTrace();
                        sender.sendMessage(commandIncompatible);
                    }

                } else {
                    sender.sendMessage("§cUsage: §r" + cmd.getUsage());
                }
            } else {
                sender.sendMessage(noPermission);
            }
            return true;
        }

        if(cmd.getName().equalsIgnoreCase("setprogress")) {
            if(sender.hasPermission("crazyadvancements.command.*") || sender.hasPermission("crazyadvancements.command.grantrevoke")) {
                if(args.length >= 3) {
                    try {
                        List<Player> players = new ArrayList<>();
                        for(Entity entity : Bukkit.selectEntities(sender, args[0])) {
                            if(entity instanceof Player) {
                                players.add((Player) entity);
                            }
                        }

                        if(players.size() > 0) {
                            AdvancementManager manager = AdvancementManager.getAccessibleManager(Key.key(args[1]));

                            if(manager != null) {
                                for(Player player : players) {
                                    if(manager.getPlayers().contains(player)) {
                                        Advancement advancement = manager.getAdvancement(Key.key(args[2]));

                                        if(advancement != null) {
                                            if(args.length >= 4) {
                                                int number = Integer.parseInt(args[3]);
                                                ProgressChangeOperation operation = args.length >= 5 ? ProgressChangeOperation.parse(args[4]) : ProgressChangeOperation.SET;

                                                int currentProgress = advancement.getProgress(player).getCriteriaProgress();
                                                int progress = operation.apply(currentProgress, number);

                                                manager.setCriteriaProgress(player, advancement, progress);

                                                if(fileAdvancementManager.equals(manager)) {
                                                    fileAdvancementManager.saveProgress(player, advancement);
                                                }

                                                sender.sendMessage("§aSuccessfully updated Criteria Progress §afor Advancement '§e" + advancement.key() + "§a' for Player §b" + player.getName());
                                            }

                                        } else {
                                            sender.sendMessage("§cAdvancement with Name '§e" + args[2] + "§c' does not exist in '§e" + args[1] + "§c'");
                                        }

                                    } else {
                                        sender.sendMessage("§c'§e" + args[1] + "§c' does not contain Player '§e" + args[0] + "§c'");
                                    }
                                }
                            } else {
                                sender.sendMessage("§cManager with Name '§e" + args[1] + "§c' does not exist");
                            }
                        } else {
                            sender.sendMessage(args[0].startsWith("@") ? "§cNo Player found for Selector §e" + args[0] + "§c" : "§cCan't find Player '§e" + args[0] + "§c'");
                        }

                    } catch(Exception ex) {
                        ex.printStackTrace();
                        sender.sendMessage(commandIncompatible);
                    }

                } else {
                    sender.sendMessage("§cUsage: §r" + cmd.getUsage());
                }
            } else {
                sender.sendMessage(noPermission);
            }
            return true;
        }

        if(cmd.getName().equalsIgnoreCase("careload")) {
            if(sender.hasPermission("crazyadvancements.command.*") || sender.hasPermission("crazyadvancements.command.reload")) {
                if(args.length > 0) {
                    switch(args[0].toLowerCase()) {
                        case "all":
                            reload();
                            sender.sendMessage("§aCrazy Advancements API was reloaded");
                            break;
                        case "advancements":
                            reloadFileAdvancements();
                            sender.sendMessage("§aJSON Advancements have been reloaded");
                            break;
                        case "items":
                            loadCustomItems();
                            sender.sendMessage("§aCustom Items have been reloaded");
                            break;
                        default:
                            sender.sendMessage("§cInvalid Reload Category '" + args[0] +"'. Valid categories are all, advancements, items");
                            break;
                    }
                } else {
                    reload();
                    sender.sendMessage("§aCrazy Advancements API was reloaded");
                }
            }
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        ArrayList<String> tab = new ArrayList<>();

        if(cmd.getName().equalsIgnoreCase("showtoast")) {
            if(sender.hasPermission("crazyadvancements.command.*") || sender.hasPermission("crazyadvancements.command.showtoast")) {
                if(args.length == 1) {
                    for(String selector : SELECTORS) {
                        if(selector.toLowerCase().startsWith(args[0].toLowerCase())) {
                            tab.add(selector);
                        }
                    }
                    for(Player player : Bukkit.getOnlinePlayers()) {
                        if(player.getName().toLowerCase().startsWith(args[0].toLowerCase())) {
                            tab.add(player.getName());
                        }
                    }
                } else if(args.length == 2) {
                    for(ItemType mat : CrazyAdvancementsAPI.ITEMS.stream().toList()) {
                        if(mat.key().asMinimalString().toLowerCase().startsWith(args[1].toLowerCase())) {
                            tab.add(mat.key().asMinimalString().toLowerCase());
                        }
                    }
                    for(CustomItem customItem : customItems) {
                        if(customItem.name().toString().startsWith(args[1].toLowerCase())) {
                            tab.add(customItem.name().toString());
                        }
                    }
                } else if(args.length == 3) {
                    for(AdvancementFrame frame : AdvancementFrame.values()) {
                        if(frame.name().toLowerCase().startsWith(args[2].toLowerCase())) {
                            tab.add(frame.name().toLowerCase());
                        }
                    }
                }
            }
        }

        if(cmd.getName().equalsIgnoreCase("grant") || cmd.getName().equalsIgnoreCase("revoke")) {
            if(sender.hasPermission("crazyadvancements.command.*") || sender.hasPermission("crazyadvancements.command.grantrevoke")) {
                if(args.length == 1) {
                    for(String selector : SELECTORS) {
                        if(selector.toLowerCase().startsWith(args[0].toLowerCase())) {
                            tab.add(selector);
                        }
                    }
                    for(Player player : Bukkit.getOnlinePlayers()) {
                        if(player.getName().toLowerCase().startsWith(args[0].toLowerCase())) {
                            tab.add(player.getName());
                        }
                    }
                } else if(args.length == 2) {
                    for(AdvancementManager manager : AdvancementManager.getAccessibleManagers()) {
                        if(manager.getName().toString().startsWith(args[1].toLowerCase())) {
                            tab.add(manager.getName().toString());
                        }
                    }
                } else if(args.length == 3) {
                    AdvancementManager manager = AdvancementManager.getAccessibleManager(Key.key(args[1]));
                    if(manager != null) {
                        for(Advancement advancement : manager.getAdvancements()) {
                            if(advancement.key().toString().startsWith(args[2].toLowerCase()) || advancement.key().value().startsWith(args[2].toLowerCase())) {
                                tab.add(advancement.key().toString());
                            }
                        }
                    }
                } else if(args.length >= 4) {
                    AdvancementManager manager = AdvancementManager.getAccessibleManager(Key.key(args[1]));
                    if(manager != null) {
                        Advancement advancement = manager.getAdvancement(Key.key(args[2]));
                        if(advancement != null) {
                            for(String criterion : advancement.criteria().getActionNames()) {
                                if(criterion.toLowerCase().startsWith(args[args.length - 1].toLowerCase())) {
                                    tab.add(criterion);
                                }
                            }
                        }
                    }
                }
            }
        }

        if(cmd.getName().equalsIgnoreCase("setprogress")) {
            if(sender.hasPermission("crazyadvancements.command.*") || sender.hasPermission("crazyadvancements.command.grantrevoke")) {
                if(args.length == 1) {
                    for(String selector : SELECTORS) {
                        if(selector.toLowerCase().startsWith(args[0].toLowerCase())) {
                            tab.add(selector);
                        }
                    }
                    for(Player player : Bukkit.getOnlinePlayers()) {
                        if(player.getName().toLowerCase().startsWith(args[0].toLowerCase())) {
                            tab.add(player.getName());
                        }
                    }
                } else if(args.length == 2) {
                    for(AdvancementManager manager : AdvancementManager.getAccessibleManagers()) {
                        if(manager.getName().toString().startsWith(args[1].toLowerCase())) {
                            tab.add(manager.getName().toString());
                        }
                    }
                } else if(args.length == 3) {
                    AdvancementManager manager = AdvancementManager.getAccessibleManager(Key.key(args[1]));
                    if(manager != null) {
                        for(Advancement advancement : manager.getAdvancements()) {
                            if((advancement.key().toString().startsWith(args[2].toLowerCase())
                                || advancement.key().value().startsWith(args[2].toLowerCase()))
                                && advancement.criteria().getType() == CriteriaType.NUMBER) {
                                tab.add(advancement.key().toString());
                            }
                        }
                    }
                } else if(args.length == 4) {
                    AdvancementManager manager = AdvancementManager.getAccessibleManager(Key.key(args[1]));
                    if(manager != null) {
                        Advancement advancement = manager.getAdvancement(Key.key(args[2]));
                        if(advancement != null && advancement.criteria().getType() == CriteriaType.NUMBER) {
                            tab.add(args[3]);
                            tab.add("" + advancement.criteria().getRequiredNumber());
                        }
                    }
                } else if(args.length == 5) {
                    AdvancementManager manager = AdvancementManager.getAccessibleManager(Key.key(args[1]));
                    if(manager != null) {
                        Advancement advancement = manager.getAdvancement(Key.key(args[2]));
                        if(advancement != null && advancement.criteria().getType() == CriteriaType.NUMBER) {
                            for(ProgressChangeOperation operation : ProgressChangeOperation.values()) {
                                if(operation.name().toLowerCase().startsWith(args[4].toLowerCase())) {
                                    tab.add(operation.name().toLowerCase());
                                }
                            }
                        }
                    }
                }
            }
        }

        if(cmd.getName().equalsIgnoreCase("careload")) {
            if(sender.hasPermission("crazyadvancements.command.*") || sender.hasPermission("crazyadvancements.command.reload")) {
                if("all".startsWith(args[0])) {
                    tab.add("all");
                }
                if("advancements".startsWith(args[0])) {
                    tab.add("advancements");
                }
                if("items".startsWith(args[0])) {
                    tab.add("items");
                }
            }
        }

        return tab;
    }

    private CustomItem getCustomItem(String input) {
        Key inputName = Key.key(input);
        for(CustomItem item : customItems) {
            if(item.name().equals(inputName)) {
                return item;
            }
        }
        return null;
    }

    private ItemStack getItemStack(String input, CommandSender... commandSender) {
        int colonIndex = input.indexOf(':');
        String materialName = colonIndex == -1 ? input : input.substring(0, colonIndex);
        String data = colonIndex == -1 ? "" : input.substring(colonIndex + 1);
        ItemType material = item(materialName);

        ItemStack stack;

        if(material == null) {
            CustomItem customItem = getCustomItem(input);
            if(customItem == null) {
                return null;
            } else {
                material = customItem.type();
                stack = material.createItemStack();
                stack.setData(DataComponentTypes.ITEM_MODEL,
                    customItem.model());
            }
        } else {
            stack = material.createItemStack();
        }

        if (material == ItemType.PLAYER_HEAD && !data.isEmpty()) {
            if(commandSender.length > 0) {
                for(String selector : SELECTORS) {
                    if(data.startsWith(selector)) {
                        List<Player> players = new ArrayList<>();
                        for(Entity entity : Bukkit.selectEntities(commandSender[0], data)) {
                            if(entity instanceof Player) {
                                players.add((Player) entity);
                            }
                        }

                        if(players.size() > 0) {
                            Player player = players.getFirst();
                            SkullMeta meta = (SkullMeta) stack.getItemMeta();
                            meta.setOwningPlayer(player);
                            stack.setItemMeta(meta);
                        }
                        return stack;
                    }
                }
            }
            OfflinePlayer player = Bukkit.getOfflinePlayer(data);
            SkullMeta meta = (SkullMeta) stack.getItemMeta();
            meta.setOwningPlayer(player);
            stack.setItemMeta(meta);
        }

        if(material.getMaxDurability() > 0 && !data.isEmpty()) {
            try {
                short damage = Short.parseShort(data);
                Damageable meta = (Damageable) stack.getItemMeta();
                meta.setDamage(damage);
                stack.setItemMeta(meta);
            } catch (ClassCastException | NumberFormatException e) {}
        }
        return stack;
    }

    public static ItemType item(final String name) {
        return item(Key.key(name));
    }

    public static ItemType item(final Key key) {
        final ItemType it = ITEMS.get(key);
        return it == null ? ItemType.AIR : it;
    }
}