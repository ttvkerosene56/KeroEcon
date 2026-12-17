package dev.kero.keroecon;

import dev.kero.keroecon.auction.AhCommand;
import dev.kero.keroecon.auction.AuctionManager;
import dev.kero.keroecon.combat.CombatListener;
import dev.kero.keroecon.combat.CombatTagManager;
import dev.kero.keroecon.data.Database;
import dev.kero.keroecon.economy.EcoCommand;
import dev.kero.keroecon.economy.EconomyCommands;
import dev.kero.keroecon.economy.EconomyManager;
import dev.kero.keroecon.economy.VaultHook;
import dev.kero.keroecon.gui.GuiListener;
import dev.kero.keroecon.home.HomeCommands;
import dev.kero.keroecon.home.HomeManager;
import dev.kero.keroecon.rank.RankService;
import dev.kero.keroecon.rtp.RtpCommand;
import dev.kero.keroecon.rtp.RtpListener;
import dev.kero.keroecon.rtp.RtpQueueManager;
import dev.kero.keroecon.spawn.SpawnCommands;
import dev.kero.keroecon.spawn.SpawnManager;
import dev.kero.keroecon.sell.SellCommands;
import dev.kero.keroecon.sell.SellManager;
import dev.kero.keroecon.shop.ShopCommand;
import dev.kero.keroecon.shop.ShopManager;
import dev.kero.keroecon.stats.StatsCommand;
import dev.kero.keroecon.stats.StatsListener;
import dev.kero.keroecon.teleport.TpaCommands;
import dev.kero.keroecon.teleport.TpaListener;
import dev.kero.keroecon.teleport.TpaManager;
import dev.kero.keroecon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.event.Listener;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.SQLException;

public final class KeroEconPlugin extends JavaPlugin {

    private Database database;
    private EconomyManager economyManager;
    private RankService rankService;
    private SellManager sellManager;
    private ShopManager shopManager;
    private AuctionManager auctionManager;
    private TpaManager tpaManager;
    private HomeManager homeManager;
    private RtpQueueManager rtpManager;
    private CombatTagManager combatTagManager;
    private SpawnManager spawnManager;
    private StatsListener statsListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Msg.init(this);
        try {
            database = new Database(getDataFolder());
        } catch (IllegalStateException e) {
            getLogger().severe("Could not open SQLite database: " + e.getCause().getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        rankService = new RankService(this);
        economyManager = new EconomyManager(this, database);
        sellManager = new SellManager(this, rankService);
        shopManager = new ShopManager(this);
        auctionManager = new AuctionManager(this, database, economyManager);
        tpaManager = new TpaManager(this);
        homeManager = new HomeManager(this, database, rankService);
        combatTagManager = new CombatTagManager(this);
        spawnManager = new SpawnManager(this);
        rtpManager = new RtpQueueManager(this);

        EconomyCommands economyCommands = new EconomyCommands(this);
        registerCommand("balance", economyCommands);
        registerCommand("baltop", economyCommands);
        registerCommand("pay", economyCommands);
        registerCommand("keroecon", new EcoCommand(this));

        SellCommands sellCommands = new SellCommands(this);
        registerCommand("sell", sellCommands);
        registerCommand("sellall", sellCommands);
        registerCommand("worth", sellCommands);

        registerCommand("shop", new ShopCommand(this));
        registerCommand("ah", new AhCommand(this));
        registerCommand("stats", new StatsCommand(this));

        TpaCommands tpaCommands = new TpaCommands(this);
        registerCommand("tpa", tpaCommands);
        registerCommand("tpahere", tpaCommands);
        registerCommand("tpaccept", tpaCommands);
        registerCommand("tpadeny", tpaCommands);
        registerCommand("tpacancel", tpaCommands);
        registerCommand("tpatoggle", tpaCommands);

        HomeCommands homeCommands = new HomeCommands(this);
        registerCommand("sethome", homeCommands);
        registerCommand("home", homeCommands);
        registerCommand("delhome", homeCommands);
        registerCommand("homes", homeCommands);
        registerCommand("rtpq", new RtpCommand(rtpManager));
        SpawnCommands spawnCommands = new SpawnCommands(this);
        registerCommand("spawn", spawnCommands);
        registerCommand("setspawn", spawnCommands);

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new GuiListener(this), this);
        statsListener = new StatsListener(this);
        pm.registerEvents(statsListener, this);
        pm.registerEvents(new TpaListener(tpaManager), this);
        pm.registerEvents(new RtpListener(this), this);
        pm.registerEvents(new CombatListener(this), this);

        if (pm.getPlugin("Vault") != null) {
            try {
                new VaultHook(this).hook();
                getLogger().info("Hooked into Vault.");
            } catch (Throwable t) {
                getLogger().warning("Vault hook failed: " + t.getMessage());
            }
        }

        long second = 20L;
        Bukkit.getScheduler().runTaskTimer(this, auctionManager::tickExpiry, second * 60, second * 60);
        Bukkit.getScheduler().runTaskTimer(this, tpaManager::tickTimeouts, second * 5, second * 5);
        Bukkit.getScheduler().runTaskTimer(this, this::saveAll, second * 300, second * 300);

        getLogger().info("KeroEcon enabled.");
    }

    @Override
    public void onDisable() {
        saveAll();
        if (rtpManager != null) {
            rtpManager.shutdown();
        }
        if (combatTagManager != null) {
            combatTagManager.untagAll();
        }
        if (database != null) {
            database.close();
        }
    }

    private void registerCommand(String name, CommandExecutor executor) {
        var command = getCommand(name);
        if (command != null) {
            command.setExecutor(executor);
        } else {
            getLogger().warning("Command missing from plugin.yml: " + name);
        }
    }

    public void reloadAll() {
        reloadConfig();
        Msg.reload(this);
        economyManager.reload();
        sellManager.reload();
        shopManager.reload();
        auctionManager.reload();
        tpaManager.reload();
        homeManager.reload();
        combatTagManager.reload();
        rtpManager.reload();
    }

    public void saveAll() {
        if (economyManager != null) {
            economyManager.saveAll();
        }
        if (statsListener != null) {
            statsListener.flushAll();
        }
        if (homeManager != null) {
            homeManager.saveAll();
        }
    }

    public Database database() {
        return database;
    }

    public EconomyManager economy() {
        return economyManager;
    }

    public RankService ranks() {
        return rankService;
    }

    public SellManager sell() {
        return sellManager;
    }

    public ShopManager shop() {
        return shopManager;
    }

    public AuctionManager auction() {
        return auctionManager;
    }

    public TpaManager tpa() {
        return tpaManager;
    }

    public HomeManager homes() {
        return homeManager;
    }

    public RtpQueueManager rtp() {
        return rtpManager;
    }

    public CombatTagManager combatTag() {
        return combatTagManager;
    }

    public SpawnManager spawns() {
        return spawnManager;
    }
}
