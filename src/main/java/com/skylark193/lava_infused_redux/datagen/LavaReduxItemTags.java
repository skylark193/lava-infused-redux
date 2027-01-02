package com.skylark193.lava_infused_redux.datagen;

import java.util.concurrent.CompletableFuture;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.dust.DustItems;
import com.skylark193.lava_infused_redux.fe.Wrenches;
import com.skylark193.lava_infused_redux.material.LavaInfusedToolTier;
import com.skylark193.lava_infused_redux.material.ToolKind;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Item tags for this mod's content: convention ({@code #c:}) tags for the dusts we
 * register ourselves, and the per-tier {@code lava_infused_*_tool_materials} tags that our
 * tools repair with and craft from (mirroring vanilla's {@code *_tool_materials} tags —
 * deliberately our own namespace, so Lava-Infused ingots never repair vanilla tools and
 * vanilla materials never craft our ones). Reused cross-mod dusts are left to their own
 * mods' tag files — we only ever add our content to tags, and the runtime recipe injection
 * consumes other mods' dusts through their tags or item ids directly.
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

        // per-tier Lava-Infused tool material tags: our tools' repair items and the single
        // ingredient their crafting recipes consume (mirroring vanilla's *_tool_materials)
        for (final LavaInfusedToolTier tier : LavaInfusedToolTier.values()) {
            final var tagBuilder = this.tag(tier.repairTag());
            LavaInfusedRedux.toolTierRepairItems(tier).forEach(tagBuilder::add);
        }

        // the wrench, into every tag Wrenches.isWrench reads: our own (packs may extend
        // it) and the shared c: convention tag, so other mods find our wrench and we find
        // theirs (see fe/Wrenches for the full interop contract)
        this.tag(Wrenches.WRENCHES).add(LavaInfusedRedux.LAVA_WRENCH.get());
        this.tag(conventionTag("wrenches")).add(LavaInfusedRedux.LAVA_WRENCH.get());

        // Vanilla tool-type tags: every vanilla enchantment applies through
        // #minecraft:enchantable/*, and those tags all pull these in — so membership is
        // what makes /enchant, the enchanting table, anvil combinations, mob behaviour and
        // JEI's "compatible enchantments" treat our tools as the tool they are. Other
        // mods' tool/enchantment addons key off these tags the same way; the c: twins
        // cover mods that follow the convention namespace instead (fix: tools previously
        // accepted no enchantment at all because they were in neither).
        for (final LavaInfusedToolTier tier : LavaInfusedToolTier.values()) {
            for (final ToolKind kind : ToolKind.values()) {
                final Item tool = LavaInfusedRedux.toolItemFor(tier, kind).get();
                this.tag(vanillaToolTag(kind)).add(tool);
                this.tag(conventionTag(kind.path() + "s")).add(tool);
            }
        }

        // The drill is a pickaxe, a shovel AND an axe at once (its Tool component carries
        // mine-and-drop rules for all three vanilla mineable tags), so it joins all three
        // tag families — the same membership that buys it Efficiency/Fortune/Silk Touch/
        // Unbreaking/Mending and makes other mods' tools and enchantment addons see it
        // as the mining tools it is.
        final Item drill = LavaInfusedRedux.LAVA_DRILL.get();
        for (final ToolKind kind : new ToolKind[]{ToolKind.PICKAXE, ToolKind.SHOVEL, ToolKind.AXE}) {
            this.tag(vanillaToolTag(kind)).add(drill);
            this.tag(conventionTag(kind.path() + "s")).add(drill);
        }
    }

    private static TagKey<Item> vanillaToolTag(final ToolKind kind) {
        return switch (kind) {
            case PICKAXE -> ItemTags.PICKAXES;
            case SWORD -> ItemTags.SWORDS;
            case AXE -> ItemTags.AXES;
            case SHOVEL -> ItemTags.SHOVELS;
            case HOE -> ItemTags.HOES;
        };
    }

    private static TagKey<Item> conventionTag(final String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
    }
}
