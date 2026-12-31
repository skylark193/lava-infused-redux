package com.skylark193.lava_infused_redux.dust;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.ModifyRecipeJsonsEvent;

/**
 * Injects recipe JSONs for every material {@link DustItems} detected, at datapack recipe
 * load time (after registries and tags exist, so other mods' content is fully visible):
 *
 * <ul>
 *   <li>a {@code lava_infused_redux:crushing} recipe per material — 1 raw ore -> 2 dust,
 *       using the {@code #c:raw_materials/<material>} tag as input whenever it exists, so
 *       alternative raw ores from other mods crush too;</li>
 *   <li>a vanilla {@code minecraft:smelting} dust -> ingot recipe per material, using the
 *       {@code #c:dusts/<material>} tag as input whenever it exists — skipped entirely when
 *       the loaded recipe set already smelts that dust into an ingot, and when the
 *       material has no {@code #c:ingots/<material>} tag to smelt toward.</li>
 * </ul>
 *
 * Injecting into the recipe JSON map (rather than adding recipe classes) is what makes
 * this work against content that did not exist when this mod was built.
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
    }

    // ------------------------------------------------------------------ crushing

    private static void addCrushingRecipe(final Map<Identifier, JsonElement> jsons,
                                          final RegistryOps.RegistryInfo<Item> items,
                                          final String material, final Identifier dustId) {
        final Identifier rawOre = DustItems.rawOres().get(material);
        if (rawOre == null) {
            return;
        }
        final TagKey<Item> rawTag = conventionTag("raw_materials/" + material);

        final JsonObject recipe = new JsonObject();
        recipe.addProperty("type", LavaInfusedRedux.MODID + ":crushing");
        recipe.addProperty("ingredient", firstNonNull(tagIngredient(items, rawTag), rawOre.toString()));
        final JsonObject result = new JsonObject();
        result.addProperty("id", dustId.toString());
        result.addProperty("count", DUST_PER_RAW_ORE);
        recipe.add("result", result);

        jsons.putIfAbsent(LavaInfusedRedux.id("crushing/" + material), recipe);
    }

    // ------------------------------------------------------------------ dust -> ingot

    private static void addDustSmeltingRecipe(final Map<Identifier, JsonElement> jsons,
                                              final RegistryOps.RegistryInfo<Item> items,
                                              final String material, final Identifier dustId) {
        final Optional<String> ingot = firstTaggedItem(items, conventionTag("ingots/" + material));
        if (ingot.isEmpty()) {
            return;
        }
        if (alreadySmeltsDust(jsons, items, dustId)) {
            return;
        }
        final TagKey<Item> dustTag = conventionTag("dusts/" + material);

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

    /** True when any loaded smelting recipe already consumes this dust in some form. */
    private static boolean alreadySmeltsDust(final Map<Identifier, JsonElement> jsons,
                                             final RegistryOps.RegistryInfo<Item> items,
                                             final Identifier dustId) {
        for (final JsonElement element : jsons.values()) {
            if (!element.isJsonObject()) {
                continue;
            }
            final JsonObject recipe = element.getAsJsonObject();
            if (!"minecraft:smelting".equals(optString(recipe, "type"))) {
                continue;
            }
            final JsonElement ingredient = recipe.get("ingredient");
            if (ingredient != null && ingredientResolvesTo(ingredient, items, dustId)) {
                return true;
            }
        }
        return false;
    }

    private static boolean ingredientResolvesTo(final JsonElement ingredient,
                                                final RegistryOps.RegistryInfo<Item> items,
                                                final Identifier dustId) {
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
        // tag-form ingredient: expand it and see whether our dust is one of its members
        final Identifier tagId = Identifier.tryParse(value.substring(1));
        if (tagId == null) {
            return false;
        }
        final Optional<HolderSet.Named<Item>> set = items.getter().get(TagKey.create(Registries.ITEM, tagId));
        return set.stream()
                .flatMap(HolderSet.Named::stream)
                .anyMatch(holder -> dustId.equals(holderItemName(holder)));
    }

    // ------------------------------------------------------------------ shared helpers

    private static TagKey<Item> conventionTag(final String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
    }

    /** "#namespace:path" if the tag exists in the loaded data, else null. */
    private static String tagIngredient(final RegistryOps.RegistryInfo<Item> items, final TagKey<Item> tag) {
        return items.getter().get(tag).isPresent() ? "#" + tag.location() : null;
    }

    /** Id of the alphabetically-first item in the tag, or empty (vanilla ids sort first). */
    private static Optional<String> firstTaggedItem(final RegistryOps.RegistryInfo<Item> items,
                                                    final TagKey<Item> tag) {
        return items.getter().get(tag)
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
