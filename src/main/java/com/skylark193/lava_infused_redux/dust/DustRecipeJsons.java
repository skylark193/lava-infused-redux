package com.skylark193.lava_infused_redux.dust;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.ModifyRecipeJsonsEvent;

/**
 * Injects recipe JSONs for every material {@link DustItems} detected, at datapack recipe
 * load time (all mods' registries exist, so content added after this mod was built is
 * visible):
 *
 * <ul>
 *   <li>a {@code lava_infused_redux:crushing} recipe per material — 1 raw ore -> 2 dust,
 *       using the {@code #c:raw_materials/<material>} tag as input whenever it is
 *       resolvable, so alternative raw ores from other mods crush too;</li>
 *   <li>a vanilla {@code minecraft:smelting} dust -> ingot recipe per material — skipped
 *       when the loaded recipe set already smelts that dust, and when no ingot item can be
 *       found for the material (via {@code #c:ingots/<material>} or a {@code <material>_ingot}
 *       item id).</li>
 *   <li>for materials where our dust was kept as a <em>legacy</em> item while another mod's
 *       dust became canonical (see {@link DustItems}): shapeless 1:1 conversion recipes in
 *       both directions, and a concrete-id smelting recipe for the legacy dust unless it is
 *       already smelted directly or via a tag it actually belongs to.</li>
 * </ul>
 *
 * Injecting into the recipe JSON map (rather than adding recipe classes) is what makes
 * this work against content that did not exist when this mod was built.
 *
 * <p>26.1 caveat: tags are <em>lazy proxies</em> at this hook — the recipe loader's registry
 * lookup hands out {@link HolderSet.Named} objects whose contents only bind after recipe
 * preparation finishes (vanilla never touches tag contents here either). Every tag access
 * below is therefore {@code isBound()}-guarded with concrete item-id fallbacks; injecting a
 * tag-form ingredient into the JSON itself stays safe because vanilla resolves it later.</p>
 */
public final class DustRecipeJsons {
    private static final int DUST_PER_RAW_ORE = 2;
    private static final int SMELT_COOK_TIME = 200;
    private static final float SMELT_EXPERIENCE = 0.7F;

    private DustRecipeJsons() {
    }

    /** Registers the JSON-injection listener on the NeoForge game event bus. */
    public static void registerOn(final IEventBus gameBus) {
        gameBus.addListener(DustRecipeJsons::onModifyRecipeJsons);
    }

    private static void onModifyRecipeJsons(final ModifyRecipeJsonsEvent event) {
        final Map<Identifier, JsonElement> jsons = event.getRecipeJsons();
        final RegistryOps.RegistryInfo<Item> items = event.lookupOrThrow(Registries.ITEM);

        DustItems.dusts().forEach((material, dustId) -> {
            addCrushingRecipe(jsons, items, material, dustId);
            addDustSmeltingRecipe(jsons, items, material, dustId);
        });
        // legacy dusts (kept registered for old saves while an external dust is canonical):
        // make them convertible both ways and keep them smeltable
        DustItems.legacyDusts().forEach((material, oursId) -> {
            final Identifier canonical = DustItems.dusts().get(material);
            if (canonical != null && !canonical.equals(oursId)) {
                addConversionRecipes(jsons, material, oursId, canonical);
            }
            addLegacySmeltingRecipe(jsons, items, material, oursId);
        });
    }

    // ------------------------------------------------------------------ legacy dust support

    /**
     * Shapeless 1:1 conversions between our legacy dust and the now-canonical external dust,
     * so pre-existing stacks can be turned into whatever the current setup produces.
     */
    private static void addConversionRecipes(final Map<Identifier, JsonElement> jsons,
                                             final String material, final Identifier oursId,
                                             final Identifier canonicalId) {
        jsons.putIfAbsent(LavaInfusedRedux.id("dust_conversion/" + material + "_to_canonical"),
                shapelessConversion(oursId.toString(), canonicalId.toString()));
        jsons.putIfAbsent(LavaInfusedRedux.id("dust_conversion/" + material + "_to_legacy"),
                shapelessConversion(canonicalId.toString(), oursId.toString()));
    }

    private static JsonObject shapelessConversion(final String ingredient, final String result) {
        final JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:crafting_shapeless");
        final JsonObject ingredientObject = new JsonObject();
        ingredientObject.addProperty("item", ingredient);
        final com.google.gson.JsonArray ingredients = new com.google.gson.JsonArray();
        ingredients.add(ingredientObject);
        recipe.add("ingredients", ingredients);
        final JsonObject resultObject = new JsonObject();
        resultObject.addProperty("id", result);
        resultObject.addProperty("count", 1);
        recipe.add("result", resultObject);
        return recipe;
    }

    /**
     * Guarantees the legacy dust still smelts even though it is not a member of the
     * external dust's convention tag: a concrete-id smelting recipe, skipped when some
     * loaded smelting recipe already consumes exactly this legacy item or the tag
     * demonstrably contains it.
     */
    private static void addLegacySmeltingRecipe(final Map<Identifier, JsonElement> jsons,
                                                final RegistryOps.RegistryInfo<Item> items,
                                                final String material, final Identifier oursId) {
        final Optional<String> ingot = firstIngotFor(items, material);
        if (ingot.isEmpty() || concreteSmeltsItem(jsons, oursId)) {
            return;
        }
        final TagKey<Item> dustTag = conventionTag("dusts/" + material);
        final boolean coveredByTag = boundTag(items, dustTag)
                .map(set -> set.stream().anyMatch(holder -> oursId.equals(holderItemName(holder))))
                .orElse(false);
        if (coveredByTag) {
            return;
        }

        final JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:smelting");
        recipe.addProperty("ingredient", oursId.toString());
        final JsonObject result = new JsonObject();
        result.addProperty("id", ingot.get());
        recipe.add("result", result);
        recipe.addProperty("cookingtime", SMELT_COOK_TIME);
        recipe.addProperty("experience", SMELT_EXPERIENCE);

        jsons.putIfAbsent(LavaInfusedRedux.id("smelting/legacy_dust_" + material), recipe);
    }

    /** True when a loaded smelting recipe names this exact item as its ingredient. */
    private static boolean concreteSmeltsItem(final Map<Identifier, JsonElement> jsons, final Identifier itemId) {
        for (final JsonElement element : jsons.values()) {
            if (!element.isJsonObject()) {
                continue;
            }
            final JsonObject recipe = element.getAsJsonObject();
            if (!"minecraft:smelting".equals(optString(recipe, "type"))) {
                continue;
            }
            final JsonElement ingredient = recipe.get("ingredient");
            if (ingredient != null && ingredientResolvesTo(ingredient, itemId)) {
                return true;
            }
        }
        return false;
    }

    private static boolean ingredientResolvesTo(final JsonElement ingredient, final Identifier itemId) {
        final String value;
        if (ingredient.isJsonPrimitive()) {
            value = ingredient.getAsString();
        } else if (ingredient.isJsonObject()) {
            final String item = optString(ingredient.getAsJsonObject(), "item");
            return item != null && item.equals(itemId.toString());
        } else {
            return false;
        }
        return !value.startsWith("#") && value.equals(itemId.toString());
    }

    // ------------------------------------------------------------------ crushing

    /**
     * One crushing recipe per detected raw-ore item. Tags are unresolvable proxies at this
     * hook, so each concrete raw item (from any mod) gets its own recipe; if a
     * {@code #c:raw_materials/<material>} tag ever is resolvable we prefer the single
     * tag-form recipe that covers all variants at once.
     */
    private static void addCrushingRecipe(final Map<Identifier, JsonElement> jsons,
                                          final RegistryOps.RegistryInfo<Item> items,
                                          final String material, final Identifier dustId) {
        final java.util.List<Identifier> rawOres = DustItems.rawOres().get(material);
        if (rawOres == null || rawOres.isEmpty()) {
            return;
        }

        final String tagForm = tagIngredient(items, conventionTag("raw_materials/" + material));
        if (tagForm != null) {
            jsons.putIfAbsent(LavaInfusedRedux.id("crushing/" + material),
                    crushingJson(tagForm, dustId));
            return;
        }
        for (final Identifier rawOre : rawOres) {
            jsons.putIfAbsent(LavaInfusedRedux.id("crushing/" + rawOre.getPath()),
                    crushingJson(rawOre.toString(), dustId));
        }
    }

    private static JsonObject crushingJson(final String ingredient, final Identifier dustId) {
        final JsonObject recipe = new JsonObject();
        recipe.addProperty("type", LavaInfusedRedux.MODID + ":crushing");
        recipe.addProperty("ingredient", ingredient);
        final JsonObject result = new JsonObject();
        result.addProperty("id", dustId.toString());
        result.addProperty("count", DUST_PER_RAW_ORE);
        recipe.add("result", result);
        return recipe;
    }

    // ------------------------------------------------------------------ dust -> ingot

    private static void addDustSmeltingRecipe(final Map<Identifier, JsonElement> jsons,
                                              final RegistryOps.RegistryInfo<Item> items,
                                              final String material, final Identifier dustId) {
        final Optional<String> ingot = firstIngotFor(items, material);
        if (ingot.isEmpty()) {
            return;
        }
        final TagKey<Item> dustTag = conventionTag("dusts/" + material);
        if (alreadySmeltsDust(jsons, items, dustId, dustTag)) {
            return;
        }

        final JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:smelting");
        recipe.addProperty("ingredient", firstNonNull(tagIngredient(items, dustTag), dustId.toString()));
        final JsonObject result = new JsonObject();
        result.addProperty("id", ingot.get());
        recipe.add("result", result);
        recipe.addProperty("cookingtime", SMELT_COOK_TIME);
        recipe.addProperty("experience", SMELT_EXPERIENCE);

        jsons.putIfAbsent(LavaInfusedRedux.id("smelting/dust_" + material), recipe);
    }

    /**
     * The ingot to smelt toward: the first member of {@code #c:ingots/<material>} when that
     * tag is resolvable, else the first registered {@code <material>_ingot} item (vanilla
     * ids sort first). Element lookups are always safe — only tag contents are lazy.
     */
    private static Optional<String> firstIngotFor(final RegistryOps.RegistryInfo<Item> items,
                                                  final String material) {
        final Optional<String> tagged = firstTaggedItem(items, conventionTag("ingots/" + material));
        if (tagged.isPresent()) {
            return tagged;
        }
        final String ingotPath = material + "_ingot";
        return BuiltInRegistries.ITEM.keySet().stream()
                .filter(id -> id.getPath().equals(ingotPath))
                .min(Comparator.naturalOrder())
                .map(Identifier::toString);
    }

    /** True when any loaded smelting recipe already consumes this dust in some form. */
    private static boolean alreadySmeltsDust(final Map<Identifier, JsonElement> jsons,
                                             final RegistryOps.RegistryInfo<Item> items,
                                             final Identifier dustId, final TagKey<Item> dustTag) {
        for (final JsonElement element : jsons.values()) {
            if (!element.isJsonObject()) {
                continue;
            }
            final JsonObject recipe = element.getAsJsonObject();
            if (!"minecraft:smelting".equals(optString(recipe, "type"))) {
                continue;
            }
            final JsonElement ingredient = recipe.get("ingredient");
            if (ingredient != null && ingredientResolvesTo(ingredient, items, dustId, dustTag)) {
                return true;
            }
        }
        return false;
    }

    private static boolean ingredientResolvesTo(final JsonElement ingredient,
                                                final RegistryOps.RegistryInfo<Item> items,
                                                final Identifier dustId, final TagKey<Item> dustTag) {
        final String value;
        if (ingredient.isJsonPrimitive()) {
            value = ingredient.getAsString();
        } else if (ingredient.isJsonObject()) {
            final JsonObject object = ingredient.getAsJsonObject();
            final String item = optString(object, "item");
            if (item != null) {
                return item.equals(dustId.toString());
            }
            value = optString(object, "tag");
        } else {
            return false;
        }
        if (value == null) {
            return false;
        }
        if (!value.startsWith("#")) {
            return value.equals(dustId.toString());
        }
        // tag-form ingredient: match our dust's convention tag directly (works even while
        // tags are unbound proxies), otherwise expand the tag when it is resolvable
        final Identifier tagId = Identifier.tryParse(value.substring(1));
        if (tagId == null) {
            return false;
        }
        if (tagId.equals(dustTag.location())) {
            return true;
        }
        return boundTag(items, TagKey.create(Registries.ITEM, tagId))
                .map(set -> set.stream().anyMatch(holder -> dustId.equals(holderItemName(holder))))
                .orElse(false);
    }

    // ------------------------------------------------------------------ shared helpers

    private static TagKey<Item> conventionTag(final String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
    }

    /** The tag's holder set only when it exists and its contents are already bound. */
    private static Optional<HolderSet.Named<Item>> boundTag(final RegistryOps.RegistryInfo<Item> items,
                                                            final TagKey<Item> tag) {
        return items.getter().get(tag).filter(HolderSet.Named::isBound);
    }

    /** "#namespace:path" if the tag is resolvable at this point, else null. */
    private static String tagIngredient(final RegistryOps.RegistryInfo<Item> items, final TagKey<Item> tag) {
        return boundTag(items, tag).isPresent() ? "#" + tag.location() : null;
    }

    /** Id of the alphabetically-first item in the tag, or empty (vanilla ids sort first). */
    private static Optional<String> firstTaggedItem(final RegistryOps.RegistryInfo<Item> items,
                                                    final TagKey<Item> tag) {
        return boundTag(items, tag)
                .stream()
                .flatMap(HolderSet.Named::stream)
                .map(DustRecipeJsons::holderItemName)
                .filter(java.util.Objects::nonNull)
                .map(Identifier::toString)
                .min(Comparator.naturalOrder());
    }

    private static Identifier holderItemName(final Holder<Item> holder) {
        return holder.unwrapKey().map(key -> key.identifier()).orElse(null);
    }

    private static String optString(final JsonObject object, final String field) {
        final JsonElement element = object.get(field);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
    }

    private static String firstNonNull(final String first, final String fallback) {
        return first != null ? first : fallback;
    }
}
