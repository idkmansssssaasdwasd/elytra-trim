package me.elytratrims;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemArmorTrim;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.inventory.SmithItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.SmithingInventory;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.plugin.java.JavaPlugin;

public final class ElytraTrimsPlugin extends JavaPlugin implements Listener {
    private static final String[] PATTERNS = {
        "minecraft:bolt", "minecraft:coast", "minecraft:dune", "minecraft:eye", "minecraft:flow",
        "minecraft:host", "minecraft:raiser", "minecraft:rib", "minecraft:sentry", "minecraft:shaper",
        "minecraft:silence", "minecraft:snout", "minecraft:spire", "minecraft:tide", "minecraft:vex",
        "minecraft:ward", "minecraft:wayfinder", "minecraft:wild",
        "elytratrims:construction", "elytratrims:fly", "elytratrims:gems", "elytratrims:grate",
        "elytratrims:grid", "elytratrims:stars", "elytratrims:web", "elytratrims:whirl"
    };

    private final List<TrimPattern> patterns = new ArrayList<>();
    // Changes only after a player takes a random trim, so re-placing items can't reroll for free.
    private final Map<UUID, Integer> rolls = new HashMap<>();
    private final long salt = new Random().nextLong();
    private final UUID packId = UUID.nameUUIDFromBytes("elytratrims-paper".getBytes(StandardCharsets.UTF_8));
    private byte[] packHash;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Registry<TrimPattern> registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_PATTERN);
        for (String id : PATTERNS) {
            String[] p = id.split(":");
            TrimPattern pattern = registry.get(new NamespacedKey(p[0], p[1]));
            if (pattern != null) patterns.add(pattern);
            else getLogger().warning("Trim pattern " + id + " is missing - did the bundled datapack load?");
        }
        try (InputStream in = getResource("pack.sha1")) {
            packHash = HexFormat.of().parseHex(new String(in.readAllBytes(), StandardCharsets.UTF_8).trim());
        } catch (Exception e) {
            getLogger().warning("Could not read resource pack hash: " + e);
        }
        if (url().isEmpty()) {
            getLogger().warning("No resource-pack-url set in plugins/ElytraTrims/config.yml!");
            getLogger().warning("Trims and dyes will work, but players won't SEE them until you set it.");
        }
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Elytra Trims enabled with " + patterns.size() + " trim patterns.");
    }

    private String url() {
        String url = getConfig().getString("resource-pack-url", "");
        return url == null ? "" : url.trim();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        String url = url();
        if (url.isEmpty()) return;
        String custom = getConfig().getString("resource-pack-sha1", "");
        byte[] hash = custom == null || custom.isBlank() ? packHash : HexFormat.of().parseHex(custom.trim());
        event.getPlayer().addResourcePack(packId, url, hash,
                getConfig().getString("prompt", "This server uses a resource pack to show elytra trims."),
                getConfig().getBoolean("force", false));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepare(PrepareSmithingEvent event) {
        SmithingInventory inv = event.getInventory();
        ItemStack template = inv.getInputTemplate(), base = inv.getInputEquipment(), addition = inv.getInputMineral();
        if (!isKey(template) || base == null || base.getType() != Material.ELYTRA || addition == null) return;
        TrimMaterial material = material(addition.getType());
        if (material == null || patterns.isEmpty()) return;

        List<TrimPattern> choices = new ArrayList<>(patterns);
        ItemArmorTrim current = base.getData(DataComponentTypes.TRIM);
        if (template.getType() == Material.OMINOUS_TRIAL_KEY) {
            // Reroll: needs an existing trim, and always lands on a different pattern.
            if (current == null) { event.setResult(null); return; }
            choices.remove(current.armorTrim().getPattern());
        } else if (current != null) {
            event.setResult(null);
            return;
        }
        if (choices.isEmpty()) { event.setResult(null); return; }

        UUID player = event.getView().getPlayer().getUniqueId();
        long seed = salt ^ player.getLeastSignificantBits() ^ (rolls.getOrDefault(player, 0) * 0x9E3779B97F4A7C15L);
        Random random = new Random(seed);
        random.nextLong();
        ItemStack result = base.clone();
        result.setAmount(1);
        result.setData(DataComponentTypes.TRIM,
                ItemArmorTrim.itemArmorTrim(new ArmorTrim(material, choices.get(random.nextInt(choices.size())))).build());
        event.setResult(result);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSmith(SmithItemEvent event) {
        if (isKey(event.getInventory().getInputTemplate())) {
            rolls.merge(event.getWhoClicked().getUniqueId(), 1, Integer::sum);
        }
    }

    private static boolean isKey(ItemStack item) {
        return item != null && (item.getType() == Material.TRIAL_KEY || item.getType() == Material.OMINOUS_TRIAL_KEY);
    }

    private static TrimMaterial material(Material item) {
        return switch (item.name()) {
            case "AMETHYST_SHARD" -> TrimMaterial.AMETHYST;
            case "COPPER_INGOT" -> TrimMaterial.COPPER;
            case "DIAMOND" -> TrimMaterial.DIAMOND;
            case "EMERALD" -> TrimMaterial.EMERALD;
            case "GOLD_INGOT" -> TrimMaterial.GOLD;
            case "IRON_INGOT" -> TrimMaterial.IRON;
            case "LAPIS_LAZULI" -> TrimMaterial.LAPIS;
            case "NETHERITE_INGOT" -> TrimMaterial.NETHERITE;
            case "QUARTZ" -> TrimMaterial.QUARTZ;
            case "REDSTONE" -> TrimMaterial.REDSTONE;
            case "RESIN_BRICK" -> TrimMaterial.RESIN;
            default -> null;
        };
    }
}
