package com.skylark193.lava_infused_redux.dust;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Automatic raw-ore dust coverage. We scan the live item registry (every namespace,
 * other mods included) for raw-ore items — conventionally named {@code raw_<material>} —
 * and make sure a dust item exists for each material found: an existing cross-mod dust
 * (named {@code <material>_dust} or {@code dust_<material>}, e.g. FTB Materials) is reused
 * as-is, and otherwise a plain {@code lava_infused_redux:dust_<material>} item is
 * registered here and shown with the mod's single generic dust texture tinted per
 * material (datagen writes the tints).
 *
 * The census runs during the creative-mode-tab registry event: register events for each
 * registry are posted to every mod bus in mod-load order before moving on to the next
 * registry, so by the time the {@code creative_mode_tab} event (which comes after
 * {@code item} in the vanilla registration order) fires for our bus, every mod's
 * {@code DeferredRegister<Item>} has finished — earlier mods by having already run,
 * later ones because their item registrations happened in the item event, which is fully
 * complete. The item registry is only frozen once every register event has passed, so
 * direct registration into it is still legal at this point.
 *
 * The result maps also drive the auto-generated crushing and smelting recipe JSONs
 * (see {@link DustRecipeJsons}) and the generated tags/lang/models — datagen runs inside a
 * real game, so it sees exactly these registrations.
 *
 * <p><b>Save-safe churn:</b> our dust is registered for <em>every</em> detected material,
 * even when another mod's dust is canonical for it — so our id never appears or vanishes
 * with the mod list and saved {@code lava_infused_redux:dust_*} stacks can never decode to
 * air. Where an external dust wins, ours lives alongside it (visible in the creative tab,
 * smeltable, and linked to the canonical dust by the 1:1 dust-reprocessing recipes
 * {@link DustRecipeJsons} injects into the Crusher). Materials a previous run registered
 * but this run stopped detecting entirely are additionally remembered in
 * {@code config/lava_infused_redux/dust_history.txt}. (Another mod removing its own dust
 * is not something we can rescue; convert away before uninstalling.)</p>
 */
public final class DustItems {
    /** Item-path pattern of a raw-ore item, capturing the material name. */
    private static final Pattern RAW_ORE_PATH = Pattern.compile("^raw_(.+)$");

    /** material name -> dust item id (existing cross-mod dust or ours), natural order. */
    private static final Map<String, Identifier> DUSTS = new TreeMap<>();
    /** material name -> every raw-ore item detected for it, across all namespaces. */
    private static final Map<String, java.util.List<Identifier>> RAW_ORES = new TreeMap<>();
    /** the dust items we registered ourselves (reused cross-mod dusts are not in here). */
    private static final Map<String, Item> OUR_ITEMS = new TreeMap<>();
    /** material -> our dust id kept alive for old saves while an external dust is canonical. */
    private static final Map<String, Identifier> LEGACY_OURS = new TreeMap<>();

    private static boolean scanned;

    private DustItems() {
    }

    /** Registers the census listener on the mod bus; call during mod construction. */
    public static void registerOn(final IEventBus modEventBus) {
        modEventBus.addListener(DustItems::onRegisterEvent);
    }

    private static void onRegisterEvent(final RegisterEvent event) {
        if (event.getRegistryKey() != Registries.CREATIVE_MODE_TAB || scanned) {
            return;
        }
        scanned = true;
        final Registry<Item> items = BuiltInRegistries.ITEM;

        // census first, registrations second: mutating the item registry while iterating
        // its key set would blow up with a ConcurrentModificationException
        final Map<String, java.util.List<Identifier>> rawOres = new TreeMap<>();
        final Map<String, Identifier> reusedDusts = new TreeMap<>();
        final java.util.List<String> missingDustMaterials = new java.util.ArrayList<>();
        for (final Identifier itemId : items.keySet()) {
            final String path = itemId.getPath();
            final var matcher = RAW_ORE_PATH.matcher(path);
            // *_block items are raw-ore storage blocks, not materials to dust
            if (!matcher.matches() || path.endsWith("_block")) {
                continue;
            }
            final String material = matcher.group(1);
            final Identifier dust = findExistingDust(items, material);
            if (dust == null) {
                missingDustMaterials.add(material);
            } else {
                reusedDusts.put(material, dust);
            }
            rawOres.computeIfAbsent(material, m -> new java.util.ArrayList<>()).add(itemId);
        }

        // our dust is registered for EVERY detected material — even where another mod's
        // dust is canonical — so our id never appears/disappears with the mod list and
        // saved stacks can never decode to air; where an external dust wins, ours lives
        // alongside it and DustRecipeJsons links the two via crusher conversions
        for (final var entry : reusedDusts.entrySet()) {
            DUSTS.put(entry.getKey(), entry.getValue());
            registerOwnDust(items, entry.getKey(), true);
        }
        for (final String material : missingDustMaterials) {
            registerOwnDust(items, material, false);
        }
        rawOres.forEach((material, ids) ->
                RAW_ORES.put(material, java.util.List.copyOf(ids)));

        // belt and braces: materials a previous run registered but this run stopped
        // detecting (raw ore mod removed) keep their dust item alive for old saves
        final Set<String> history = loadDustHistory();
        for (final String material : history) {
            if (!OUR_REGISTERED.containsKey(material) && !rawOres.containsKey(material)) {
                registerOwnDust(items, material, true);
            }
        }
        saveDustHistory(history);
    }

    /** material -> our registered dust id, canonical or coexisting, across all runs. */
    private static final Map<String, Identifier> OUR_REGISTERED = new TreeMap<>();

    private static void registerOwnDust(final Registry<Item> items, final String material, final boolean coexisting) {
        final Identifier ours = LavaInfusedRedux.id("dust_" + material);
        final Item registered = Registry.register(items, ours,
                new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ours))));
        if (!coexisting) {
            DUSTS.put(material, ours);
        } else if (DUSTS.containsKey(material)) {
            // an external dust is canonical for a currently detected material
            LEGACY_OURS.put(material, ours);
        } // else: history-only material — no raw ore now, dust kept for old saves
        OUR_REGISTERED.put(material, ours);
        OUR_ITEMS.put(material, registered);
    }

    /** Materials for which our dust is kept alive alongside another mod's canonical dust. */
    public static Map<String, Identifier> coexistingDusts() {
        return LEGACY_OURS;
    }

    /** material -> our {@code dust_<material>} id, for every dust we ever registered. */
    public static Map<String, Identifier> ourDustIds() {
        return OUR_REGISTERED;
    }

    // ------------------------------------------------------------- registration history

    private static Path dustHistoryFile() {
        return FMLPaths.CONFIGDIR.get()
                .resolve("lava_infused_redux")
                .resolve("dust_history.txt");
    }

    /** Materials our dusts were ever registered for (one per line; empty if no file). */
    private static Set<String> loadDustHistory() {
        final Set<String> history = new TreeSet<>();
        try {
            final Path file = dustHistoryFile();
            if (Files.isRegularFile(file)) {
                for (final String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    final String material = line.trim();
                    if (material.isEmpty()) {
                        continue;
                    }
                    // a hand-corrupted line would otherwise throw while building the
                    // dust_<material> id during registry load — skip it instead
                    if (!Identifier.isValidPath("dust_" + material)) {
                        LavaInfusedRedux.LOGGER.warn("Ignoring malformed dust-history line"
                                + " '{}' — material names must be valid registry id paths", line);
                        continue;
                    }
                    history.add(material);
                }
            }
        } catch (IOException | UncheckedIOException e) {
            LavaInfusedRedux.LOGGER.warn("Could not read the dust registration history; "
                    + "dusts from older installs may not be kept as legacy items", e);
        }
        return history;
    }

    private static void saveDustHistory(final Set<String> history) {
        final Set<String> entries = new TreeSet<>(history);
        entries.addAll(OUR_REGISTERED.keySet());
        try {
            final Path file = dustHistoryFile();
            Files.createDirectories(file.getParent());
            Files.write(file, entries, StandardCharsets.UTF_8);
        } catch (IOException | UncheckedIOException e) {
            LavaInfusedRedux.LOGGER.warn("Could not persist the dust registration history", e);
        }
    }

    /** An already-registered dust from any namespace, or null. */
    private static Identifier findExistingDust(final Registry<Item> items, final String material) {
        for (final Identifier itemId : items.keySet()) {
            final String path = itemId.getPath();
            if (path.equals(material + "_dust") || path.equals("dust_" + material)) {
                return itemId;
            }
        }
        return null;
    }

    /** material -> dust item id (existing cross-mod dust or ours). */
    public static Map<String, Identifier> dusts() {
        return DUSTS;
    }

    /** material -> every detected raw-ore item id for it (all namespaces). */
    public static Map<String, java.util.List<Identifier>> rawOres() {
        return RAW_ORES;
    }

    /** the dust items this mod registered itself, for the creative tab and datagen. */
    public static Collection<Item> ourDustItems() {
        return OUR_ITEMS.values();
    }
}
