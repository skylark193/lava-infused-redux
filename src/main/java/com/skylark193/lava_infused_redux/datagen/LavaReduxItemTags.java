package com.skylark193.lava_infused_redux.datagen;

import java.util.concurrent.CompletableFuture;

import com.skylark193.lava_infused_redux.dust.DustItems;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Convention ({@code #c:}) item tags for the dusts this mod registers itself. Reused
 * cross-mod dusts are left to their own mods' tag files — we only ever add our content to
 * tags, and the runtime recipe injection consumes other mods' dusts through their tags or
 * item ids directly.
 */
public final class LavaReduxItemTags extends IntrinsicHolderTagsProvider<Item> {
    public LavaReduxItemTags(final PackOutput output,
                             final CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, Registries.ITEM, lookup,
                item -> BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow(),
                "Lava Infused Redux item tags");
    }

    @Override
    protected void addTags(final HolderLookup.Provider provider) {
        final Registry<Item> items = BuiltInRegistries.ITEM;
        // all dusts we register ourselves, legacy ones included — the tag entry keeps them
        // valid dust inputs for other mods' tag-driven recipes when datagen sees them
        DustItems.ourDustIds().forEach((material, dustId) -> {
            final Item dust = items.get(dustId).map(Holder.Reference::value).orElse(null);
            if (dust == null) {
                return;
            }
            this.tag(conventionTag("dusts")).add(dust);
            this.tag(conventionTag("dusts/" + material)).add(dust);
        });
    }

    private static TagKey<Item> conventionTag(final String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
    }
}
