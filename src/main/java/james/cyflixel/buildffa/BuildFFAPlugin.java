package james.cyflixel.buildffa;

import james.cyflixel.buildffa.arena.ArenaManager;
import james.cyflixel.buildffa.build.BlockTracker;
import james.cyflixel.buildffa.build.BuildModeManager;
import james.cyflixel.buildffa.combat.CombatService;
import james.cyflixel.buildffa.combat.CombatTracker;
import james.cyflixel.buildffa.command.AdminCommands;
import james.cyflixel.buildffa.command.CommandNode;
import james.cyflixel.buildffa.command.CommandRouter;
import james.cyflixel.buildffa.command.DataCommands;
import james.cyflixel.buildffa.command.HelpRenderer;
import james.cyflixel.buildffa.command.PlayerCommands;
import james.cyflixel.buildffa.config.Messages;
import james.cyflixel.buildffa.config.Settings;
import james.cyflixel.buildffa.cosmetic.CosmeticManager;
import james.cyflixel.buildffa.data.LeaderboardService;
import james.cyflixel.buildffa.data.ProfileManager;
import james.cyflixel.buildffa.data.ProfileRepository;
import james.cyflixel.buildffa.hologram.HologramService;
import james.cyflixel.buildffa.importer.MapImporter;
import james.cyflixel.buildffa.importer.MapPasteService;
import james.cyflixel.buildffa.prompt.ChatPromptManager;
import james.cyflixel.buildffa.rank.RankManager;
import james.cyflixel.buildffa.rank.RankChatListener;
import james.cyflixel.buildffa.event.EventManager;
import james.cyflixel.buildffa.game.GameService;
import james.cyflixel.buildffa.kit.KitManager;
import james.cyflixel.buildffa.listener.BuildListener;
import james.cyflixel.buildffa.listener.CombatListener;
import james.cyflixel.buildffa.listener.ConnectionListener;
import james.cyflixel.buildffa.listener.GuiListener;
import james.cyflixel.buildffa.listener.ProtectionListener;
import james.cyflixel.buildffa.listener.UnknownCommandListener;
import james.cyflixel.buildffa.placeholder.BuildFFAExpansion;
import james.cyflixel.buildffa.placeholder.PlaceholderService;
import james.cyflixel.buildffa.rotation.RotationService;
import james.cyflixel.buildffa.scoreboard.ScoreboardService;
import james.cyflixel.buildffa.shop.ShopManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.SQLException;
import java.util.logging.Level;

/**
 * BuildFFA: a block-decay free-for-all minigame.
 *
 * <p>This class only wires the services together and owns their lifecycle.
 * All behaviour lives in the services, which reach each other through the
 * accessors below.
 */
public final class BuildFFAPlugin extends JavaPlugin {

    private static final String[] RESOURCES = {
            "messages.yml", "kits.yml", "shop.yml", "cosmetics.yml", "events.yml", "scoreboard.yml", "holograms.yml", "ranks.yml"};
    private static final String[] PLAYER_COMMANDS = {
            "kits", "kiteditor", "shop", "cosmetics", "stats", "top", "vote", "build"};

    private volatile Settings settings;
    private Messages messages;
    private ProfileRepository repository;
    private ProfileManager profiles;
    private LeaderboardService leaderboards;
    private ArenaManager arenas;
    private BlockTracker blocks;
    private BuildModeManager buildMode;
    private KitManager kits;
    private ShopManager shop;
    private CosmeticManager cosmetics;
    private CombatTracker tracker;
    private CombatService combat;
    private GameService game;
    private EventManager events;
    private RotationService rotation;
    private ScoreboardService scoreboards;
    private PlaceholderService placeholders;
    private HologramService holograms;
    private MapImporter mapImporter;
    private MapPasteService mapPaster;
    private ChatPromptManager prompts;
    private RankManager ranks;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        new File(getDataFolder(), "maps").mkdirs();
        for (String resource : RESOURCES) {
            if (!new File(getDataFolder(), resource).exists()) {
                saveResource(resource, false);
            }
        }
        settings = new Settings(getConfig());
        messages = new Messages(this);
        messages.load();

        try {
            repository = new ProfileRepository(new File(getDataFolder(), "data.db"));
        } catch (SQLException e) {
            getLogger().log(Level.SEVERE, "Could not open the player database, disabling BuildFFA", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        profiles = new ProfileManager(this, repository);
        leaderboards = new LeaderboardService(this, repository);
        arenas = new ArenaManager(this);
        mapImporter = new MapImporter(this);
        mapPaster = new MapPasteService(this);
        prompts = new ChatPromptManager(this);
        ranks = new RankManager(this);
        ranks.load();
        blocks = new BlockTracker(this);
        buildMode = new BuildModeManager(this);
        kits = new KitManager(this);
        shop = new ShopManager(this);
        cosmetics = new CosmeticManager(this);
        tracker = new CombatTracker(this);
        combat = new CombatService(this);
        game = new GameService(this);
        events = new EventManager(this);
        rotation = new RotationService(this);
        scoreboards = new ScoreboardService(this);
        placeholders = new PlaceholderService(this);
        holograms = new HologramService(this);

        arenas.load();
        kits.load();
        shop.load();
        cosmetics.load();

        registerListeners();
        registerCommands();
        registerPlaceholderExpansion();
        startServices();

        // Players already online (a /reload) never went through the join listener.
        for (Player player : Bukkit.getOnlinePlayers()) {
            profiles.preload(player.getUniqueId(), player.getName());
            game.enter(player, settings.joinTeleport);
            scoreboards.show(player);
        }
        getLogger().info("BuildFFA " + getDescription().getVersion() + " enabled");
    }

    @Override
    public void onDisable() {
        if (repository == null) {
            return;
        }
        rotation.stop();
        if (mapPaster != null) mapPaster.stop();
        events.shutdown();
        cosmetics.stopTrails();
        scoreboards.stop();
        holograms.stop();
        leaderboards.stop();
        profiles.stopAutosave();
        blocks.stop();
        // Temporary blocks must not survive a restart as permanent map damage.
        blocks.clearAll();
        profiles.saveAllBlocking();
        repository.close();
    }

    /** Re-reads every configuration file without restarting the server. */
    public void reloadAll() {
        reloadConfig();
        settings = new Settings(getConfig());
        messages.load();
        arenas.load();
        kits.load();
        shop.load();
        cosmetics.load();
        ranks.load();
        for (Player player : Bukkit.getOnlinePlayers()) {
            ranks.apply(player);
        }
        startServices();
    }

    private void startServices() {
        blocks.start();
        profiles.startAutosave();
        leaderboards.start();
        cosmetics.startTrails();
        events.start();
        rotation.start();
        scoreboards.start();
        holograms.start();
    }

    private void registerListeners() {
        Bukkit.getPluginManager().registerEvents(new ConnectionListener(this), this);
        Bukkit.getPluginManager().registerEvents(new BuildListener(this), this);
        Bukkit.getPluginManager().registerEvents(new CombatListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ProtectionListener(this), this);
        Bukkit.getPluginManager().registerEvents(new GuiListener(), this);
        Bukkit.getPluginManager().registerEvents(prompts, this);
        Bukkit.getPluginManager().registerEvents(new RankChatListener(this), this);
        Bukkit.getPluginManager().registerEvents(new UnknownCommandListener(this), this);
    }

    private void registerCommands() {
        HelpRenderer help = new HelpRenderer(this);
        CommandNode root = CommandNode.group("buildffa", "BuildFFA administration");
        AdminCommands.register(root, this, help);
        DataCommands.register(root, this);

        CommandRouter router = new CommandRouter(this, root, help);
        PluginCommand admin = getCommand("buildffa");
        admin.setExecutor(router);
        admin.setTabCompleter(router);

        PlayerCommands playerCommands = new PlayerCommands(this);
        for (String name : PLAYER_COMMANDS) {
            PluginCommand command = getCommand(name);
            command.setExecutor(playerCommands);
            command.setTabCompleter(playerCommands);
        }
    }

    private void registerPlaceholderExpansion() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            getLogger().info("PlaceholderAPI not found, %buildffa_*% placeholders work in the built-in scoreboard only");
            return;
        }
        if (new BuildFFAExpansion(this, placeholders).register()) {
            getLogger().info("Registered the PlaceholderAPI expansion 'buildffa'");
        }
    }

    public Settings settings() {
        return settings;
    }

    public Messages messages() {
        return messages;
    }

    public ProfileManager profiles() {
        return profiles;
    }

    public LeaderboardService leaderboards() {
        return leaderboards;
    }

    public ArenaManager arenas() {
        return arenas;
    }

    public BlockTracker blocks() {
        return blocks;
    }

    public BuildModeManager buildMode() {
        return buildMode;
    }

    public KitManager kits() {
        return kits;
    }

    public ShopManager shop() {
        return shop;
    }

    public CosmeticManager cosmetics() {
        return cosmetics;
    }

    public CombatTracker tracker() {
        return tracker;
    }

    public CombatService combat() {
        return combat;
    }

    public GameService game() {
        return game;
    }

    public EventManager events() {
        return events;
    }

    public RotationService rotation() {
        return rotation;
    }

    public ScoreboardService scoreboards() {
        return scoreboards;
    }

    public PlaceholderService placeholders() {
        return placeholders;
    }

    public HologramService holograms() { return holograms; }

    public MapImporter mapImporter() { return mapImporter; }

    public MapPasteService mapPaster() { return mapPaster; }

    public ChatPromptManager prompts() { return prompts; }

    public RankManager ranks() { return ranks; }
}
