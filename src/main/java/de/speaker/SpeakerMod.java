package de.speaker;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class SpeakerMod implements ModInitializer {
    public static Block SPEAKER, DESK;
    public static Item CABLE;

    @Override
    public void onInitialize() {
        Identifier id = Identifier.fromNamespaceAndPath("spotifyspeaker", "speaker");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);

        SPEAKER = Registry.register(BuiltInRegistries.BLOCK, blockKey,
                new Block(BlockBehaviour.Properties.of().setId(blockKey).strength(1.5f).sound(SoundType.WOOD)));
        Item item = Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(SPEAKER, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));

        Identifier deskId = Identifier.fromNamespaceAndPath("spotifyspeaker", "dj_desk");
        ResourceKey<Block> deskBlockKey = ResourceKey.create(Registries.BLOCK, deskId);
        ResourceKey<Item> deskItemKey = ResourceKey.create(Registries.ITEM, deskId);
        DESK = Registry.register(BuiltInRegistries.BLOCK, deskBlockKey,
                new DeskBlock(BlockBehaviour.Properties.of().setId(deskBlockKey).strength(1.5f).sound(SoundType.WOOD)));
        Item deskItem = Registry.register(BuiltInRegistries.ITEM, deskItemKey,
                new BlockItem(DESK, new Item.Properties().setId(deskItemKey).useBlockDescriptionPrefix()));
        ResourceKey<Item> cableKey = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("spotifyspeaker", "cable"));
        CABLE = Registry.register(BuiltInRegistries.ITEM, cableKey,
                new Item(new Item.Properties().setId(cableKey).stacksTo(1)));

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS)
                .register(entries -> { entries.accept(item); entries.accept(deskItem); entries.accept(CABLE); });
    }
}
