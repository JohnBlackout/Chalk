package io.github.mortuusars.chalk;

import io.github.mortuusars.chalk.advancements.trigger.ConsecutiveSleepingTrigger;
import io.github.mortuusars.chalk.advancements.trigger.MarkDrawnTrigger;
import io.github.mortuusars.chalk.advancements.trigger.MarkGlowingTrigger;
import io.github.mortuusars.chalk.loot.ConfigurableAddTableLootModifier;
import io.github.mortuusars.chalk.network.ChalkPackets;
import io.github.mortuusars.chalk.world.block.MarkBlock;
import io.github.mortuusars.chalk.world.block.MarkBlockEntity;
import io.github.mortuusars.chalk.world.block.OldChalkMarkBlock;
import io.github.mortuusars.chalk.world.block.OldMarkBlockEntity;
import io.github.mortuusars.chalk.world.chalk.ChalkColors;
import io.github.mortuusars.chalk.world.chalk.symbol.MarkSymbol;
import io.github.mortuusars.chalk.world.crafting.ChalkDyeRecipe;
import io.github.mortuusars.chalk.world.inventory.ChalkBoxMenu;
import io.github.mortuusars.chalk.world.item.ChalkBoxItem;
import io.github.mortuusars.chalk.world.item.ChalkItem;
import io.github.mortuusars.chalk.world.item.OldChalkItem;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;

@Mod(Chalk.ID)
public class Chalk {
    public static final String ID = "chalk";
    public static final Logger LOGGER = LogManager.getLogger();

    public Chalk() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        Blocks.BLOCKS.register(modEventBus);
        BlockEntityTypes.BLOCK_ENTITY_TYPES.register(modEventBus);
        Items.ITEMS.register(modEventBus);
        MenuTypes.MENU_TYPES.register(modEventBus);
        SoundEvents.SOUND_EVENTS.register(modEventBus);
        RecipeSerializers.RECIPE_SERIALIZERS.register(modEventBus);
        LootModifiers.LOOT_MODIFIERS.register(modEventBus);

        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.Server.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.Common.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.Client.SPEC);

        modEventBus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        ChalkPackets.register();
        event.enqueueWork(CriteriaTriggers::init);
    }

    public static ResourceLocation resource(String path) {
        return new ResourceLocation(ID, path);
    }

    public static class Blocks {
        static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);

        public static final RegistryObject<MarkBlock> MARK = BLOCKS.register("mark",
              () -> new MarkBlock(BlockBehaviour.Properties.of()
                    .pushReaction(PushReaction.DESTROY)
                    .replaceable()
                    .instabreak()
                    .noOcclusion()
                    .noCollission()
                    .noTerrainParticles()
                    .lightLevel(state -> state.getValue(MarkBlock.GLOWING) ? 5 : 0)
                    .sound(SoundType.NETHER_WART)));

        /**
         * Chalk 1.x marks (one block per color). They convert themselves into {@link #MARK} when ticked/updated.
         */
        public static final Map<DyeColor, RegistryObject<OldChalkMarkBlock>> MARKS = new LinkedHashMap<>();

        static {
            for (DyeColor color : ChalkColors.COLORS.keySet()) {
                MARKS.put(color, BLOCKS.register(color.getName() + "_chalk_mark",
                      () -> new OldChalkMarkBlock(color, BlockBehaviour.Properties.of()
                            .mapColor(color)
                            .pushReaction(PushReaction.DESTROY)
                            .instabreak()
                            .noOcclusion()
                            .noCollission()
                            .randomTicks()
                            .sound(SoundType.NETHER_WART))));
            }
        }
    }

    public static class BlockEntityTypes {
        static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);

        @SuppressWarnings("DataFlowIssue")
        public static final RegistryObject<BlockEntityType<MarkBlockEntity>> MARK = BLOCK_ENTITY_TYPES.register("mark",
              () -> BlockEntityType.Builder.of(MarkBlockEntity::new, Blocks.MARK.get()).build(null));

        @SuppressWarnings("DataFlowIssue")
        public static final RegistryObject<BlockEntityType<OldMarkBlockEntity>> CHALK_MARK = BLOCK_ENTITY_TYPES.register("chalk_mark",
              () -> BlockEntityType.Builder.of(OldMarkBlockEntity::new,
                    Blocks.MARKS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));
    }

    public static class Foods {
        @SuppressWarnings("deprecation")
        public static final FoodProperties CHALK = new FoodProperties.Builder()
              .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 0), 1.0F)
              .alwaysEat()
              .build();
    }

    public static class Items {
        static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);

        public static final RegistryObject<ChalkItem> CHALK = ITEMS.register("chalk",
              () -> new ChalkItem(new Item.Properties()
                    .durability(64)
                    .food(Foods.CHALK)));

        public static final RegistryObject<ChalkBoxItem> CHALK_BOX = ITEMS.register("chalk_box",
              () -> new ChalkBoxItem(new Item.Properties()
                    .stacksTo(1)));

        /**
         * Chalk 1.x items (one per color). Using them converts them into a dyed {@link #CHALK}.
         */
        public static final Map<DyeColor, RegistryObject<OldChalkItem>> CHALKS = new LinkedHashMap<>();

        static {
            for (DyeColor color : ChalkColors.COLORS.keySet()) {
                CHALKS.put(color, ITEMS.register(color.getName() + "_chalk", () -> new OldChalkItem(color, new Item.Properties()
                      .durability(64))));
            }
        }
    }

    public static class MenuTypes {
        static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ID);

        public static final RegistryObject<MenuType<ChalkBoxMenu>> CHALK_BOX = MENU_TYPES.register("chalk_box",
              () -> IForgeMenuType.create(ChalkBoxMenu::fromNetwork));
    }

    public static class RecipeSerializers {
        static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ID);

        public static final RegistryObject<SimpleCraftingRecipeSerializer<ChalkDyeRecipe>> CHALK_DYEING = RECIPE_SERIALIZERS.register("chalk_dyeing",
              () -> new SimpleCraftingRecipeSerializer<>(ChalkDyeRecipe::new));
    }

    public static class LootModifiers {
        static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
              DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ID);

        public static final RegistryObject<Codec<ConfigurableAddTableLootModifier>> ADD_TABLE =
              LOOT_MODIFIERS.register("add_table", ConfigurableAddTableLootModifier.CODEC::get);
    }

    public static class CriteriaTriggers {
        public static final ConsecutiveSleepingTrigger CONSECUTIVE_SLEEPING = new ConsecutiveSleepingTrigger();
        public static final MarkDrawnTrigger MARK_DRAWN = new MarkDrawnTrigger();
        public static final MarkGlowingTrigger MARK_GLOWING = new MarkGlowingTrigger();

        private static boolean registered = false;

        static void init() {
            if (registered) return;
            registered = true;
            net.minecraft.advancements.CriteriaTriggers.register(CONSECUTIVE_SLEEPING);
            net.minecraft.advancements.CriteriaTriggers.register(MARK_DRAWN);
            net.minecraft.advancements.CriteriaTriggers.register(MARK_GLOWING);
        }
    }

    public static class SoundEvents {
        static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);

        public static final RegistryObject<SoundEvent> MARK_DRAWN = register("item.chalk.draw");
        public static final RegistryObject<SoundEvent> MARK_REMOVED = register("block.mark.removed");
        public static final RegistryObject<SoundEvent> CHALK_BOX_OPEN = register("item.chalk_box.open");
        public static final RegistryObject<SoundEvent> CHALK_BOX_CLOSE = register("item.chalk_box.close");
        public static final RegistryObject<SoundEvent> CHALK_BOX_CHANGE = register("item.chalk_box.change");
        public static final RegistryObject<SoundEvent> GLOW_APPLIED = register("item.glow_applied");
        public static final RegistryObject<SoundEvent> GLOWING = register("ambient.glowing");

        private static RegistryObject<SoundEvent> register(String name) {
            return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(Chalk.resource(name)));
        }
    }

    public static class Registries {
        public static final ResourceKey<Registry<MarkSymbol>> MARK_SYMBOL = ResourceKey.createRegistryKey(resource("mark_symbol"));
    }

    public static class LootTables {
        public static final ResourceLocation ABANDONED_MINESHAFT_CHALKS = Chalk.resource("chests/abandoned_mineshaft_chalks");
        public static final ResourceLocation DESERT_PYRAMID_CHALKS = Chalk.resource("chests/desert_pyramid_chalks");
        public static final ResourceLocation SIMPLE_DUNGEON_CHALKS = Chalk.resource("chests/simple_dungeon_chalks");
        public static final ResourceLocation VILLAGE_CHALKS = Chalk.resource("chests/village_chalks");
    }

    public static class Tags {
        public static final class Items {
            public static final TagKey<Item> GLOWINGS = TagKey.create(net.minecraft.core.registries.Registries.ITEM, Chalk.resource("glowings"));
        }

        public static final class Blocks {
            public static final TagKey<Block> CHALK_CANNOT_DRAW_ON = TagKey.create(net.minecraft.core.registries.Registries.BLOCK, Chalk.resource("chalk_cannot_draw_on"));
        }
    }
}
