package committee.nova.mods.avaritia.client;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;

import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.api.client.render.CosmicRenderQueue;
import committee.nova.mods.avaritia.api.client.screen.component.UiInspector;
import committee.nova.mods.avaritia.api.iface.IColored;
import committee.nova.mods.avaritia.client.handler.InfinityElytraClientHandler;
import committee.nova.mods.avaritia.client.model.entity.InfinityShieldModel;
import committee.nova.mods.avaritia.client.model.loader.AvaritiaItemModelLoaders;
import committee.nova.mods.avaritia.client.particle.ChargeParticle;
import committee.nova.mods.avaritia.client.particle.ShockwaveParticle;
import committee.nova.mods.avaritia.client.render.NeutronRingPreviewRenderer;
import committee.nova.mods.avaritia.client.render.NeutronSpacePreviewRenderer;
import committee.nova.mods.avaritia.client.render.entity.*;
import committee.nova.mods.avaritia.client.render.item.CompressedChestItemRender;
import committee.nova.mods.avaritia.client.render.item.InfinityChestItemRender;
import committee.nova.mods.avaritia.client.render.item.InfinityShieldRender;
import committee.nova.mods.avaritia.client.render.item.ShieldObjRender;
import committee.nova.mods.avaritia.client.render.tile.*;
import committee.nova.mods.avaritia.client.screen.*;
import committee.nova.mods.avaritia.client.screen.craft.*;
import committee.nova.mods.avaritia.client.shader.AvaritiaShaders;
import committee.nova.mods.avaritia.client.tint.RainbowTintSource;
import committee.nova.mods.avaritia.common.net.ClientPacketProxy;
import committee.nova.mods.avaritia.common.net.client.NetworkClientPackets;
import committee.nova.mods.avaritia.init.registry.*;
import committee.nova.mods.avaritia.init.handler.AbilityHandler;
import committee.nova.mods.avaritia.util.CompressorRecipeEpoch;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.inventory.InventoryMenu;

import java.util.Map;

/** Loader-only client bootstrap. Vanilla lifecycle hooks perform instance-bound setup. */
public final class AvaritiaModClient implements ClientModInitializer {
    public static final ModelLayerLocation COMPRESSED_CHEST = new ModelLayerLocation(Const.rl("compressed_chest"), "main");
    public static final ModelLayerLocation COMPRESSED_CHEST_LEFT = new ModelLayerLocation(Const.rl("compressed_chest_left"), "main");
    public static final ModelLayerLocation COMPRESSED_CHEST_RIGHT = new ModelLayerLocation(Const.rl("compressed_chest_right"), "main");
    public static final ModelLayerLocation INFINITY_CHEST = new ModelLayerLocation(Const.rl("infinity_chest"), "main");
    public static final ModelLayerLocation INFINITY_SHIELD = new ModelLayerLocation(Const.rl("infinity_shield"), "main");
    public static final ModelLayerLocation INFINITY_TRIDENT = new ModelLayerLocation(Const.rl("infinity_trident"), "main");

    @Override public void onInitializeClient() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> AbilityHandler.clearClientState());
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) -> CompressorRecipeEpoch.clientReloaded());
        NetworkClientPackets.initialize();
        // 供 StorageUtils 在连接专用服务器时解析注册表感知组件（附魔等）。
        committee.nova.mods.avaritia.util.StorageUtils.setClientRegistryProvider(() -> {
            var level = Minecraft.getInstance().level;
            return level != null ? level.registryAccess() : null;
        });
        ClientPacketProxy.infinityRingOpen = InfinityRingControlScreen::open;
        ClientPacketProxy.updateDimensions = InfinityRingControlScreen::applyKnownLevels;
        ClientPacketProxy.neutronRingOpen = NeutronRingManageScreen::open;
        ClientPacketProxy.neutronRingPreview = NeutronRingManageScreen::acceptPreview;
        committee.nova.mods.avaritia.init.handler.ItemOverrideHandler.init();
        AvaritiaShaders.register();
        // 粒子供应商：26.3 ParticleResources 的注册接口为私有，改经 Fabric ParticleProviderRegistry。
        ParticleProviderRegistry.getInstance().register(ModParticles.CHARGE.get(), ChargeParticle.Factory::new);
        ParticleProviderRegistry.getInstance().register(ModParticles.SHOCKWAVE_PARTICLE.get(), ShockwaveParticle.Provider::new);
        // 按键（SDL3 InputConstants）与自注册调试/预览组件。
        AvaritiaClient.register();
        InfinityElytraClientHandler.register();
        UiInspector.register();
        NeutronRingPreviewRenderer.register();
        NeutronSpacePreviewRenderer.registerPip();
        // 自定义 item model type（对应 datagen 输出的 items/*.json type 字段）。
        Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Const.rl("cosmic"), AvaritiaItemModelLoaders.Cosmic.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Const.rl("cosmic_arc"), AvaritiaItemModelLoaders.CosmicArc.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Const.rl("hell"), AvaritiaItemModelLoaders.Hell.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Const.rl("eternal"), AvaritiaItemModelLoaders.Eternal.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Const.rl("unstable"), AvaritiaItemModelLoaders.Unstable.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Const.rl("halo"), AvaritiaItemModelLoaders.Halo.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Const.rl("halo_cosmic"), AvaritiaItemModelLoaders.HaloCosmic.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, Const.rl("halo_eternal"), AvaritiaItemModelLoaders.HaloEternal.MAP_CODEC);
        // 自定义 item tint source。
        Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, Const.rl("item_color"), IColored.ItemColors.CODEC);
        Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, Const.rl("item_block_color"), IColored.ItemBlockColors.CODEC);
        Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, Const.rl("rainbow"), RainbowTintSource.CODEC);
        // 自定义 special model renderer。
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, Const.rl("infinity_shield"), InfinityShieldRender.Unbaked.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, Const.rl("infinity_chest"), InfinityChestItemRender.Unbaked.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, Const.rl("compressed_chest"), CompressedChestItemRender.Unbaked.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, Const.rl("shield_obj"), ShieldObjRender.Unbaked.MAP_CODEC);
        // 世界提交阶段的宇宙渲染队列（Neo 版对应 SubmitCustomGeometryEvent）。
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> CosmicRenderQueue.renderAll(context.submitNodeCollector()));
        registerMenuScreen(ModMenus.sculk_crafting_tile_table.get(), SculkCraftScreen::new);
        registerMenuScreen(ModMenus.nether_crafting_tile_table.get(), NetherCraftScreen::new);
        registerMenuScreen(ModMenus.end_crafting_tile_table.get(), EndCraftScreen::new);
        registerMenuScreen(ModMenus.extreme_crafting_table.get(), ExtremeCraftScreen::new);
        registerMenuScreen(ModMenus.neutron_collector.get(), NeutronCollectorScreen::new);
        registerMenuScreen(ModMenus.compressor.get(), NeutronCompressorScreen::new);
        registerMenuScreen(ModMenus.GENERIC_9x27.get(), CompressedChestScreen::new);
        registerMenuScreen(ModMenus.tesseract.get(), TesseractScreen::new);
        registerMenuScreen(ModMenus.tesseract_channel.get(), TesseractChannelScreen::new);
        registerMenuScreen(ModMenus.extreme_smithing_table.get(), ExtremeSmithingScreen::new);
        registerMenuScreen(ModMenus.extreme_anvil.get(), ExtremeAnvilScreen::new);
        registerMenuScreen(ModMenus.infinity_clock_menu.get(), InfinityClockScreen::new);
        registerMenuScreen(ModMenus.infinity_chest.get(), InfinityChestScreen::new);
        registerMenuScreen(ModMenus.infinity_bucket.get(), InfinityBucketScreen::new);
        registerEntityRenderer(ModEntities.IMMORTAL.get(), ItemEntityRenderer::new);
        registerEntityRenderer(ModEntities.ENDER_PEARL.get(), ThrownItemRenderer::new);
        registerEntityRenderer(ModEntities.GAPING_VOID.get(), GapingVoidRender::new);
        registerEntityRenderer(ModEntities.BLACK_HOLE_DEBRIS.get(), BlackHoleDebrisRenderer::new);
        registerEntityRenderer(ModEntities.HEAVEN_ARROW.get(), HeavenArrowRender::new);
        registerEntityRenderer(ModEntities.NEUTRON_ARROW.get(), NeutronArrowRender::new);
        registerEntityRenderer(ModEntities.HEAVEN_SUB_ARROW.get(), HeavenSubArrowRender::new);
        registerEntityRenderer(ModEntities.EXPLOSIONS_ARROW.get(), ExplosionsArrowRender::new);
        registerEntityRenderer(ModEntities.BURNING_ARROW.get(), BurningArrowRender::new);
        registerEntityRenderer(ModEntities.BURNING_BALL.get(), BurningBallRender::new);
        registerEntityRenderer(ModEntities.TRACE_ARROW.get(), TracerArrowRender::new);
        registerEntityRenderer(ModEntities.FIRE_BALL.get(), FireBallRender::new);
        registerEntityRenderer(ModEntities.BLADE_SLASH.get(), BladeSlashRender::new);
        registerEntityRenderer(ModEntities.SUN_PRO.get(), SunProRender::new);
        registerEntityRenderer(ModEntities.RAIN_PRO.get(), RainProRender::new);
        registerEntityRenderer(ModEntities.STORM_PRO.get(), StormProRender::new);
        registerEntityRenderer(ModEntities.ACCELERATOR_DISPLAY_ENTITY.get(), AcceleratorDisplayRender::new);
        registerEntityRenderer(ModEntities.TNT_PRO_ENTITY.get(), TNTProEntityRender::new);
        registerEntityRenderer(ModEntities.INFINITY_THROWN_TRIDENT.get(), InfinityThrownTridentRender::new);
        registerBlockEntityRenderer(ModTileEntities.compressed_chest_tile.get(), CompressedChestRenderer::new);
        registerBlockEntityRenderer(ModTileEntities.tesseract_tile.get(), TesseractRender::new);
        registerBlockEntityRenderer(ModTileEntities.infinity_chest_tile.get(), InfinityChestBlockRender::new);
    }

    public static void finishClientSetup(Minecraft minecraft) {
        ModSearches.onClientSetup();
    }

    public static void addLayers(Map<ModelLayerLocation, LayerDefinition> roots) {
        roots.put(COMPRESSED_CHEST, CompressedChestRenderer.createSingleBodyLayer());
        roots.put(COMPRESSED_CHEST_LEFT, CompressedChestRenderer.createDoubleBodyLeftLayer());
        roots.put(COMPRESSED_CHEST_RIGHT, CompressedChestRenderer.createDoubleBodyRightLayer());
        roots.put(INFINITY_CHEST, InfinityChestBlockRender.createLayer());
        roots.put(INFINITY_SHIELD, InfinityShieldModel.createLayer());
    }

    public static void texturesUploaded(TextureAtlas atlas) {
        if (!atlas.location().equals(TextureAtlas.LOCATION_BLOCKS)) return;
        for (int i = 0; i < 10; i++) {
            var cosmic = atlas.getSprite(Const.rl("misc/cosmic/cosmic_" + i));
            AvaritiaShaders.COSMIC_SPRITES[i] = cosmic;
            int j = i * 4;
            AvaritiaShaders.COSMIC_UVS[j] = cosmic.getU0();
            AvaritiaShaders.COSMIC_UVS[j + 1] = cosmic.getV0();
            AvaritiaShaders.COSMIC_UVS[j + 2] = cosmic.getU1();
            AvaritiaShaders.COSMIC_UVS[j + 3] = cosmic.getV1();
            var eternal = atlas.getSprite(Const.rl("misc/eternal/eternal_" + i));
            AvaritiaShaders.ETERNAL_SPRITES[i] = eternal;
            AvaritiaShaders.ETERNAL_UVS[j] = eternal.getU0();
            AvaritiaShaders.ETERNAL_UVS[j + 1] = eternal.getV0();
            AvaritiaShaders.ETERNAL_UVS[j + 2] = eternal.getU1();
            AvaritiaShaders.ETERNAL_UVS[j + 3] = eternal.getV1();
        }
        Res.ARMOR_MASK = atlas.getSprite(Const.rl("mask/armor/infinity_armor_mask"));
        Res.ARMOR_MASK_INV = atlas.getSprite(Const.rl("mask/armor/infinity_armor_mask_inv"));
        Res.ARMOR_WING_MASK = atlas.getSprite(Const.rl("mask/armor/infinity_armor_mask_wings"));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu,
            U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>>
    void registerMenuScreen(net.minecraft.world.inventory.MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> factory) {
        Registry.register((Registry) BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type), factory);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerEntityRenderer(EntityType type, net.minecraft.client.renderer.entity.EntityRendererProvider provider) {
        Registry.register((Registry) BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerBlockEntityRenderer(BlockEntityType type, net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider provider) {
        Registry.register((Registry) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
    }
}
