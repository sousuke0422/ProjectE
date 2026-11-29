package moze_intel.projecte.config;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

import moze_intel.projecte.utils.PELogger;

public final class ProjectEConfig {

    public static boolean showUnlocalizedNames;
    public static boolean showODNames;
    public static boolean enableDebugLog;
    public static boolean showEMCTooltip;
    public static boolean showStatTooltip;
    public static boolean showPedestalTooltip;
    public static boolean showPedestalTooltipInGUI;

    public static boolean enableTimeWatch;

    public static boolean craftableTome;
    public static boolean altCraftingMat;
    public static boolean useOldDamage;
    public static int archangelPedCooldown;
    public static int bodyPedCooldown;
    public static int evertidePedCooldown;
    public static int harvestPedCooldown;
    public static int ignitePedCooldown;
    public static int lifePedCooldown;
    public static int repairPedCooldown;
    public static int swrgPedCooldown;
    public static int soulPedCooldown;
    public static int volcanitePedCooldown;

    public static int zeroPedCooldown;
    public static int timePedBonus;
    public static float timePedMobSlowness;
    public static boolean timeWatchOnlyTickingTiles = true;
    public static boolean timeWatchSkipUnloadedChunks = true;
    public static boolean timeWatchOncePerTick = true;
    public static boolean matterFurnaceEmcBuffer = true;
    public static boolean waterloggableBlocks = true;
    public static boolean transmutationTableAnyFace = true;
    public static boolean interdictionMode;
    public static boolean pickaxeAoeVeinMining;
    public static boolean harvBandGrass;
    public static boolean useLootBalls;
    public static boolean pulsatingOverlay;
    public static boolean unsafeKeyBinds;
    public static boolean offensiveAbilities;
    public static float katarDeathAura;
    public static int projectileCooldown;
    public static boolean disableAllRadiusMining;
    public static int gemChestCooldown;
    public static int arcanaFireRowCooldown = 20;

    public static double covalenceLoss;

    public static void init(File configFile) {
        Configuration config = new Configuration(configFile);

        try {
            config.load();

            enableDebugLog = config.getBoolean("debugLogging", "misc", false, "Enable a more verbose debug logging");
            showUnlocalizedNames = config.getBoolean(
                "unToolTips",
                "misc",
                false,
                "Show item unlocalized names in tooltips (useful for custom EMC registration)");
            showODNames = config.getBoolean(
                "odToolTips",
                "misc",
                false,
                "Show item Ore Dictionary names in tooltips (useful for custom EMC registration)");
            showEMCTooltip = config
                .getBoolean("emcToolTips", "misc", true, "Show the EMC value as a tooltip on items and blocks");
            showStatTooltip = config
                .getBoolean("statToolTips", "misc", true, "Show stats as tooltips for various ProjectE blocks");
            showPedestalTooltip = config
                .getBoolean("pedestalToolTips", "misc", true, "Show DM pedestal functions in item tooltips");
            showPedestalTooltipInGUI = config.getBoolean(
                "pedestalToolTipsInGUI",
                "misc",
                false,
                "Show pedestal function tooltips only in pedestal GUI");
            useLootBalls = config.getBoolean(
                "useLootBalls",
                "misc",
                true,
                "Make loot balls for drops. Disabling this may potentially cause bad performance when large amounts of loot are spawned!");
            pulsatingOverlay = config
                .getBoolean("pulsatingOverlay", "misc", false, "The Philosopher's Stone overlay softly pulsates");
            unsafeKeyBinds = config.getBoolean(
                "unsafeKeyBinds",
                "misc",
                false,
                "False requires your hand be empty for Gem Armor Offensive Abilities to be readied or triggered");
            projectileCooldown = config.getInt(
                "projectileCooldown",
                "misc",
                0,
                0,
                Integer.MAX_VALUE,
                "A cooldown (in ticks) for firing projectiles");
            gemChestCooldown = config.getInt(
                "gemChestCooldown",
                "misc",
                0,
                0,
                Integer.MAX_VALUE,
                "A cooldown (in ticks) for Gem Chestplate explosion");
            arcanaFireRowCooldown = config.getInt(
                "arcanaFireRowCooldown",
                "misc",
                20,
                0,
                Integer.MAX_VALUE,
                "A cooldown (in ticks) for the Ring of Arcana's row of fire. It checks several thousand blocks per use. Set to 0 for the old behaviour of no cooldown.");

            enableTimeWatch = config.getBoolean("enableTimeWatch", "items", true, "Enable Watch of Flowing Time");

            craftableTome = config
                .getBoolean("craftableTome", "difficulty", false, "The Tome of Knowledge can be crafted.");
            altCraftingMat = config.getBoolean(
                "altCraftingMat",
                "difficulty",
                false,
                "If true some ProjectE items require a nether star instead of a diamond.");
            useOldDamage = config.getBoolean(
                "useOldDamage",
                "difficulty",
                false,
                "If true the old damage amounts from ProjectE 1.4.7 and before will be used for weapons.");
            offensiveAbilities = config.getBoolean(
                "offensiveAbilities",
                "difficulty",
                true,
                "Set to false to disable Gem Armor offensive abilities (helmet zap and chestplate explosion)");
            katarDeathAura = config.getFloat(
                "katarDeathAura",
                "difficulty",
                1000F,
                0,
                Integer.MAX_VALUE,
                "Amount of damage Katar 'C' key deals");
            covalenceLoss = config.getFloat(
                "covalenceLoss ",
                "difficulty",
                1.0F,
                0.1F,
                1.0F,
                "Adjusting this ratio changes how much EMC is received when burning a item. For example setting this to 0.5 will return half of the EMC cost.");

            config.getCategory("pedestalcooldown")
                .setComment(
                    "Cooldown for various items within the pedestal. A cooldown of -1 will disable the functionality.\n"
                        + "A cooldown of 0 will cause the actions to happen every tick. Use caution as a very low value could cause TPS issues.");

            archangelPedCooldown = config.getInt(
                "archangelPedCooldown",
                "pedestalcooldown",
                40,
                -1,
                Integer.MAX_VALUE,
                "Delay between Archangel Smite shooting arrows while in the pedestal.");

            bodyPedCooldown = config.getInt(
                "bodyPedCooldown",
                "pedestalcooldown",
                10,
                -1,
                Integer.MAX_VALUE,
                "Delay between Body Stone healing 0.5 shanks while in the pedestal.");

            evertidePedCooldown = config.getInt(
                "evertidePedCooldown",
                "pedestalcooldown",
                20,
                -1,
                Integer.MAX_VALUE,
                "Delay between Evertide Amulet trying to start rain while in the pedestal.");

            harvestPedCooldown = config.getInt(
                "harvestPedCooldown",
                "pedestalcooldown",
                10,
                -1,
                Integer.MAX_VALUE,
                "Delay between Harvest Goddess trying to grow and harvest while in the pedestal.");

            ignitePedCooldown = config.getInt(
                "ignitePedCooldown",
                "pedestalcooldown",
                40,
                -1,
                Integer.MAX_VALUE,
                "Delay between Ignition Ring trying to light entities on fire while in the pedestal.");

            lifePedCooldown = config.getInt(
                "lifePedCooldown",
                "pedestalcooldown",
                5,
                -1,
                Integer.MAX_VALUE,
                "Delay between Life Stone healing both food and hunger by 0.5 shank/heart while in the pedestal.");

            repairPedCooldown = config.getInt(
                "repairPedCooldown",
                "pedestalcooldown",
                20,
                -1,
                Integer.MAX_VALUE,
                "Delay between Talisman of Repair trying to repair player items while in the pedestal.");

            swrgPedCooldown = config.getInt(
                "swrgPedCooldown",
                "pedestalcooldown",
                70,
                -1,
                Integer.MAX_VALUE,
                "Delay between SWRG trying to smite mobs while in the pedestal.");

            soulPedCooldown = config.getInt(
                "soulPedCooldown",
                "pedestalcooldown",
                10,
                -1,
                Integer.MAX_VALUE,
                "Delay between Soul Stone healing 0.5 hearts while in the pedestal.");

            volcanitePedCooldown = config.getInt(
                "volcanitePedCooldown",
                "pedestalcooldown",
                20,
                -1,
                Integer.MAX_VALUE,
                "Delay between Volcanite Amulet trying to stop rain while in the pedestal.");

            zeroPedCooldown = config.getInt(
                "zeroPedCooldown",
                "pedestalcooldown",
                40,
                -1,
                Integer.MAX_VALUE,
                "Delay between Zero Ring trying to extinguish entities and freezing ground while in the pedestal.");

            timePedBonus = config.getInt(
                "timePedBonus",
                "effects",
                18,
                0,
                256,
                "Bonus ticks given by the Watch of Flowing Time while in the pedestal. 0 = effectively no bonus.");
            timePedMobSlowness = config.getFloat(
                "timePedMobSlowness",
                "effects",
                0.10F,
                0.0F,
                1.0F,
                "Factor the Watch of Flowing Time slows down mobs by while in the pedestal. Set to 1.0 for no slowdown.");
            timeWatchOnlyTickingTiles = config.getBoolean(
                "timeWatchOnlyTickingTiles",
                "effects",
                true,
                "The Watch of Flowing Time only speeds up tile entities that tick on their own. Set to false for the old behaviour of also updating tile entities the game itself never updates.");
            timeWatchOncePerTick = config.getBoolean(
                "timeWatchOncePerTick",
                "effects",
                true,
                "A Watch of Flowing Time in a pedestal acts at most once per game tick. Set to false for the old behaviour, where anything that speeds up the pedestal itself (a Torcherino, for example) multiplies the watch's bonus.");
            timeWatchSkipUnloadedChunks = config.getBoolean(
                "timeWatchSkipUnloadedChunks",
                "effects",
                true,
                "The Watch of Flowing Time leaves chunks that are not loaded alone. Set to false for the old behaviour of loading every chunk its range touches.");
            matterFurnaceEmcBuffer = config.getBoolean(
                "matterFurnaceEmcBuffer",
                "effects",
                true,
                "Raise Dark/Red Matter Furnace internal EMC capacity from 64 to 1024 and accept EMC up to that capacity so tick acceleration does not starve the furnace. Set to false for the old behaviour (capacity 64, accepting only up to one smelting tick of 1.6 EMC).");
            waterloggableBlocks = config.getBoolean(
                "waterloggableBlocks",
                "misc",
                true,
                "With LiquidLogged installed, the blocks that can be waterlogged in current ProjectE can hold water in their block space: Transmutation Table, Alchemical Chest, Energy Condenser (both tiers) and Dark Matter Pedestal. Set to false for the old behaviour of pushing the water away. Does nothing without LiquidLogged.");
            transmutationTableAnyFace = config.getBoolean(
                "transmutationTableAnyFace",
                "misc",
                true,
                "The Transmutation Table lies against the face it is placed on: floor, wall or ceiling, as in current ProjectE. Set to false for the old behaviour of always lying on the floor. Tables already placed keep their position either way.");
            interdictionMode = config.getBoolean(
                "interdictionMode",
                "effects",
                true,
                "If true the Interdiction Torch only affects hostile mobs. If false it affects all non blacklisted living entities.");

            pickaxeAoeVeinMining = config.getBoolean(
                "pickaxeAoeVeinMining",
                "items",
                false,
                "Instead of vein mining the ore you right click with your Dark/Red Matter Pick/Star it vein mines all ores in an AOE around you like it did in ProjectE before version 1.4.4.");
            harvBandGrass = config.getBoolean(
                "harvBandGrass",
                "items",
                false,
                "Allows the Harvest Goddess Band to passively grow tall grass, flowers, etc, on top of grass blocks.");
            disableAllRadiusMining = config.getBoolean(
                "disableAllRadiusMining",
                "items",
                false,
                "If set to true, disables all radius-based mining functionaliy (right click of tools)");
            PELogger.logInfo("Loaded configuration file.");
        } catch (Exception e) {
            PELogger.logFatal("Caught exception while loading config file!");
            e.printStackTrace();
        } finally {
            if (config.hasChanged()) {
                config.save();
            }
        }
    }
}
