package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.init.handler.AbilityHandler;
import committee.nova.mods.avaritia.api.iface.IDataReceiver;
import net.minecraft.world.entity.EntityTypes;
import committee.nova.mods.avaritia.Const;
import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.api.client.render.CosmicRenderQueue;
import committee.nova.mods.avaritia.api.iface.IColored;
import committee.nova.mods.avaritia.api.iface.IFilterItem;
import committee.nova.mods.avaritia.client.model.entity.InfinityShieldModel;
import committee.nova.mods.avaritia.client.model.loader.AvaritiaItemModelLoaders;
import committee.nova.mods.avaritia.client.particle.ChargeParticle;
import committee.nova.mods.avaritia.client.particle.ShockwaveParticle;
import committee.nova.mods.avaritia.client.render.entity.BladeSlashRender;
import committee.nova.mods.avaritia.client.render.entity.BurningArrowRender;
import committee.nova.mods.avaritia.client.render.entity.BurningBallRender;
import committee.nova.mods.avaritia.client.render.entity.ExplosionsArrowRender;
import committee.nova.mods.avaritia.client.render.entity.FireBallRender;
import committee.nova.mods.avaritia.client.render.entity.BlackHoleDebrisRenderer;
import committee.nova.mods.avaritia.client.render.entity.GapingVoidRender;
import committee.nova.mods.avaritia.client.render.entity.HeavenArrowRender;
import committee.nova.mods.avaritia.client.render.entity.HeavenSubArrowRender;
import committee.nova.mods.avaritia.client.render.entity.InfinityArmorRender;
import committee.nova.mods.avaritia.client.render.entity.InfinityThrownTridentRender;
import committee.nova.mods.avaritia.client.render.entity.NeutronArrowRender;
import committee.nova.mods.avaritia.client.render.entity.RainProRender;
import committee.nova.mods.avaritia.client.render.entity.StormProRender;
import committee.nova.mods.avaritia.client.render.entity.SunProRender;
import committee.nova.mods.avaritia.client.render.entity.TNTProEntityRender;
import committee.nova.mods.avaritia.client.render.entity.TracerArrowRender;
import committee.nova.mods.avaritia.client.render.item.CompressedChestItemRender;
import committee.nova.mods.avaritia.client.render.item.InfinityChestItemRender;
import committee.nova.mods.avaritia.client.render.item.InfinityShieldRender;
import committee.nova.mods.avaritia.client.render.tile.AcceleratorDisplayRender;
import committee.nova.mods.avaritia.client.render.tile.CompressedChestRenderer;
import committee.nova.mods.avaritia.client.render.tile.InfinityChestBlockRender;
import committee.nova.mods.avaritia.client.render.tile.TesseractRender;
import committee.nova.mods.avaritia.client.screen.AvaritiaConfigScreen;
import committee.nova.mods.avaritia.client.screen.CompressedChestScreen;
import committee.nova.mods.avaritia.client.screen.ExtremeAnvilScreen;
import committee.nova.mods.avaritia.client.screen.ExtremeSmithingScreen;
import committee.nova.mods.avaritia.client.screen.ItemFilterScreen;
import committee.nova.mods.avaritia.client.screen.InfinityChestScreen;
import committee.nova.mods.avaritia.client.screen.InfinityBucketScreen;
import committee.nova.mods.avaritia.client.screen.InfinityRingControlScreen;
import committee.nova.mods.avaritia.client.screen.InfinityClockScreen;
import committee.nova.mods.avaritia.client.screen.TesseractChannelScreen;
import committee.nova.mods.avaritia.client.screen.TesseractScreen;
import committee.nova.mods.avaritia.client.screen.NeutronCollectorScreen;
import committee.nova.mods.avaritia.client.screen.NeutronCompressorScreen;
import committee.nova.mods.avaritia.client.screen.NeutronRingManageScreen;
import committee.nova.mods.avaritia.client.screen.craft.EndCraftScreen;
import committee.nova.mods.avaritia.client.screen.craft.ExtremeCraftScreen;
import committee.nova.mods.avaritia.client.screen.craft.NetherCraftScreen;
import committee.nova.mods.avaritia.client.screen.craft.SculkCraftScreen;
import committee.nova.mods.avaritia.client.shader.AvaritiaShaders;
import committee.nova.mods.avaritia.client.tint.RainbowTintSource;
import committee.nova.mods.avaritia.common.entity.GapingVoidEntity;
import committee.nova.mods.avaritia.common.net.C2SElytraSpeedUpPacket;
import committee.nova.mods.avaritia.common.net.C2SOpenRingPacket;
import committee.nova.mods.avaritia.common.net.ClientPacketProxy;
import committee.nova.mods.avaritia.compat.ClientRecipeMaps;
import committee.nova.mods.avaritia.init.handler.NetworkHandler;
import committee.nova.mods.avaritia.init.registry.ModEntityTypes;
import committee.nova.mods.avaritia.init.registry.ModItems;
import committee.nova.mods.avaritia.init.registry.ModMenus;
import committee.nova.mods.avaritia.init.registry.ModParticles;
import committee.nova.mods.avaritia.init.registry.ModTileEntities;
import committee.nova.mods.avaritia.util.InfinityElytraUtils;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.minecraft.client.core.registries.ClientRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.RegisterTextureAtlasesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import java.util.Set;

/**
 * Avaritia 客户端事件总线订阅类，集中注册实体渲染器、方块实体渲染器、界面、模型加载器和粒子提供器。
 */
@EventBusSubscriber(modid = Const.MOD_ID, value = Dist.CLIENT)
public class AvaritiaClient {
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        AbilityHandler.clearClientState();
    }

    public static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(id("categories"));
    public static final KeyMapping CONFIG_KEY = new KeyMapping("key.avaritia.config", InputConstants.Type.KEYBOARD, InputConstants.KEY_O, KEY_CATEGORY);
    public static final KeyMapping FILTER_KEY = new KeyMapping("key.avaritia.filter", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, KEY_CATEGORY);
    public static final KeyMapping RING_KEY = new KeyMapping("key.avaritia.neutron_ring", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, KEY_CATEGORY);
    public static final ContextKey<Float> INFINITY_WING_ALPHA = new ContextKey<>(id("infinity_wing_alpha"));
    public static final ModelLayerLocation COMPRESSED_CHEST = new ModelLayerLocation(id("compressed_chest"), "main");
    public static final ModelLayerLocation COMPRESSED_CHEST_LEFT = new ModelLayerLocation(id("compressed_chest_left"), "main");
    public static final ModelLayerLocation COMPRESSED_CHEST_RIGHT = new ModelLayerLocation(id("compressed_chest_right"), "main");

    public static boolean inventoryRender = false;
    public static long lastTime = System.currentTimeMillis();
    public static int renderTime = 0;
    //private static final int INFINITY_ELYTRA_LAUNCH_PACKET_INTERVAL = 4;
    //private static final int INFINITY_ELYTRA_BOOST_PACKET_INTERVAL = 1;
    private static float darknessIntensity = 0.0f;
    //private static boolean infinityElytraLastFlyingIntent = false;
    //private static boolean infinityElytraLastBoosting = false;
    //private static int infinityElytraPacketCooldown = 0;
    private static final IClientItemExtensions INFINITY_ARMOR_EXTENSIONS = new IClientItemExtensions() {
        @Override
        public Identifier getArmorTexture(ItemStack stack, EquipmentClientInfo.LayerType type, EquipmentClientInfo.Layer layer, Identifier fallback) {
            return type == EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS
                    ? Const.rl("textures/models/armor/infinity_armor_layer_2.png")
                    : Const.rl("textures/models/armor/infinity_armor_layer_1.png");
        }
    };
    private static final IClientItemExtensions INFINITY_ELYTRA_EXTENSIONS = new IClientItemExtensions() {
        @Override
        public Identifier getArmorTexture(ItemStack stack, EquipmentClientInfo.LayerType type,
                                          EquipmentClientInfo.Layer layer, Identifier fallback) {
            return type == EquipmentClientInfo.LayerType.WINGS ? Res.INFINITY_ELYTRA : fallback;
        }
    };
    private static final IClientItemExtensions INFINITY_CROSSBOW_EXTENSIONS = new IClientItemExtensions() {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            if (entity instanceof Player player && !player.isSwinging() && CrossbowItem.isCharged(stack)) {
                return HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
            return null;
        }
    };

    static void registerClientObjects(IEventBus bus) {
        registerRenderers(bus);
        registerScreens(bus);
        registerParticleProviders(bus);
    }

    private static void registerRenderers(IEventBus bus) {
        var entities = DependentDeferredRegister.createEntityRenderers(Const.MOD_ID);
        var blocks = DependentDeferredRegister.createBlockEntityRenderers(Const.MOD_ID);
        entities.registerRenderer(ModEntityTypes.IMMORTAL, ItemEntityRenderer::new);
        entities.registerRenderer(ModEntityTypes.ENDER_PEARL, ThrownItemRenderer::new);
        entities.registerRenderer(ModEntityTypes.GAPING_VOID, GapingVoidRender::new);
        entities.registerRenderer(ModEntityTypes.BLACK_HOLE_DEBRIS, BlackHoleDebrisRenderer::new);
        entities.registerRenderer(ModEntityTypes.HEAVEN_ARROW, HeavenArrowRender::new);
        entities.registerRenderer(ModEntityTypes.NEUTRON_ARROW, NeutronArrowRender::new);
        entities.registerRenderer(ModEntityTypes.HEAVEN_SUB_ARROW, HeavenSubArrowRender::new);
        entities.registerRenderer(ModEntityTypes.EXPLOSIONS_ARROW, ExplosionsArrowRender::new);
        entities.registerRenderer(ModEntityTypes.BURNING_ARROW, BurningArrowRender::new);
        entities.registerRenderer(ModEntityTypes.BURNING_BALL, BurningBallRender::new);
        entities.registerRenderer(ModEntityTypes.TRACE_ARROW, TracerArrowRender::new);
        entities.registerRenderer(ModEntityTypes.FIRE_BALL, FireBallRender::new);
        entities.registerRenderer(ModEntityTypes.BLADE_SLASH, BladeSlashRender::new);
        entities.registerRenderer(ModEntityTypes.SUN_PRO, SunProRender::new);
        entities.registerRenderer(ModEntityTypes.RAIN_PRO, RainProRender::new);
        entities.registerRenderer(ModEntityTypes.STORM_PRO, StormProRender::new);
        entities.registerRenderer(ModEntityTypes.ACCELERATOR_DISPLAY, AcceleratorDisplayRender::new);
        entities.registerRenderer(ModEntityTypes.TNT_PRO, TNTProEntityRender::new);
        entities.registerRenderer(ModEntityTypes.INFINITY_THROWN_TRIDENT, InfinityThrownTridentRender::new);

        blocks.registerRenderer(ModTileEntities.INFINITY_CHEST_TILE, InfinityChestBlockRender::new);
        blocks.registerRenderer(ModTileEntities.TESSERACT_TILE, TesseractRender::new);
        blocks.registerRenderer(ModTileEntities.compressed_chest_tile, CompressedChestRenderer::new);
        entities.register(bus);
        blocks.register(bus);
    }

    @SubscribeEvent
    public static void registerEntityLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(COMPRESSED_CHEST, CompressedChestRenderer::createSingleBodyLayer);
        event.registerLayerDefinition(COMPRESSED_CHEST_LEFT, CompressedChestRenderer::createDoubleBodyLeftLayer);
        event.registerLayerDefinition(COMPRESSED_CHEST_RIGHT, CompressedChestRenderer::createDoubleBodyRightLayer);
        event.registerLayerDefinition(InfinityChestBlockRender.INFINITY_CHEST, InfinityChestBlockRender::createLayer);
        event.registerLayerDefinition(InfinityShieldRender.INFINITY_SHIELD, InfinityShieldModel::createLayer);
    }

    @SubscribeEvent
    public static void addEntityLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> playerRenderer = event.getPlayerRenderer(skin);
            if (playerRenderer != null) {
                playerRenderer.addLayer(new InfinityArmorRender<>(playerRenderer, event.getEntityModels(), skin == PlayerModelType.SLIM));
            }
            AvatarRenderer<ClientMannequin> mannequinRenderer = event.getMannequinRenderer(skin);
            if (mannequinRenderer != null) {
                mannequinRenderer.addLayer(new InfinityArmorRender<>(mannequinRenderer, event.getEntityModels(), skin == PlayerModelType.SLIM));
            }
        }
    }

    @SubscribeEvent
    public static void registerRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState renderState) {
                renderState.setRenderData(INFINITY_WING_ALPHA, avatar instanceof Player player
                        ? InfinityWings.alpha(player, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false))
                        : renderState.isFallFlying ? 1.0F : 0.0F);
            }
        });
    }

    @SubscribeEvent
    public static void registerRenderPipelines(RegisterRenderPipelinesEvent event) {
        AvaritiaShaders.onRegisterShaders(event);
    }

    @SubscribeEvent
    public static void registerTextureAtlases(RegisterTextureAtlasesEvent event) {
        event.register(new AtlasManager.AtlasConfig(Const.HALO_ATLAS_LOCATION, Const.HALO_ATLAS_INFO, false, Set.of()));
    }

    @SubscribeEvent
    public static void onTexturesSwitchPost(TextureAtlasStitchedEvent event) {
        if (!TextureAtlas.LOCATION_BLOCKS.equals(event.getAtlas().location())) {
            return;
        }

        for (int i = 0; i < AvaritiaShaders.COSMIC_SPRITES.length; i++) {
            AvaritiaShaders.COSMIC_SPRITES[i] = event.getAtlas().getSprite(Const.rl("misc/cosmic/cosmic_" + i));
            AvaritiaShaders.COSMIC_UVS[i * 4] = AvaritiaShaders.COSMIC_SPRITES[i].getU0();
            AvaritiaShaders.COSMIC_UVS[i * 4 + 1] = AvaritiaShaders.COSMIC_SPRITES[i].getV0();
            AvaritiaShaders.COSMIC_UVS[i * 4 + 2] = AvaritiaShaders.COSMIC_SPRITES[i].getU1();
            AvaritiaShaders.COSMIC_UVS[i * 4 + 3] = AvaritiaShaders.COSMIC_SPRITES[i].getV1();
        }
        for (int i = 0; i < AvaritiaShaders.ETERNAL_SPRITES.length; i++) {
            AvaritiaShaders.ETERNAL_SPRITES[i] = event.getAtlas().getSprite(Const.rl("misc/eternal/eternal_" + i));
            AvaritiaShaders.ETERNAL_UVS[i * 4] = AvaritiaShaders.ETERNAL_SPRITES[i].getU0();
            AvaritiaShaders.ETERNAL_UVS[i * 4 + 1] = AvaritiaShaders.ETERNAL_SPRITES[i].getV0();
            AvaritiaShaders.ETERNAL_UVS[i * 4 + 2] = AvaritiaShaders.ETERNAL_SPRITES[i].getU1();
            AvaritiaShaders.ETERNAL_UVS[i * 4 + 3] = AvaritiaShaders.ETERNAL_SPRITES[i].getV1();
        }
        Res.ARMOR_MASK = event.getAtlas().getSprite(Const.rl("mask/armor/infinity_armor_mask"));
        Res.ARMOR_MASK_INV = event.getAtlas().getSprite(Const.rl("mask/armor/infinity_armor_mask_inv"));
        Res.ARMOR_WING_MASK = event.getAtlas().getSprite(Const.rl("mask/armor/infinity_armor_mask_wings"));
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.EXPERIENCE_LEVEL, id("endest_pearl_darkness"), AvaritiaClient::renderDarknessOverlay);
        event.registerAbove(VanillaHudLayers.HOTBAR, id("mode_wheel"), graphics -> ModeWheelClient.extract(Minecraft.getInstance(), graphics));
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(INFINITY_ARMOR_EXTENSIONS,
                ModItems.infinity_helmet.get(),
                ModItems.infinity_chestplate.get(),
                ModItems.infinity_pants.get(),
                ModItems.infinity_boots.get());
        event.registerItem(INFINITY_ELYTRA_EXTENSIONS, ModItems.infinity_elytra.get());
        event.registerItem(INFINITY_CROSSBOW_EXTENSIONS, ModItems.infinity_crossbow.get());
    }

    @SubscribeEvent
    public static void registerItemTintSources(RegisterEvent event) {
        event.register(ClientRegistries.ITEM_TINT_SOURCE_TYPE, registry -> {
            registry.register(id("item_color"), IColored.ItemColors.CODEC);
            registry.register(id("item_block_color"), IColored.ItemBlockColors.CODEC);
            registry.register(id("rainbow"), RainbowTintSource.CODEC);
        });
    }

    private static void registerScreens(IEventBus bus) {
        var screens = DependentDeferredRegister.createMenuScreens(Const.MOD_ID);
        ClientPacketProxy.infinityRingOpen = InfinityRingControlScreen::open;
        ClientPacketProxy.compressorRecipe = ClientRecipeMaps::compressorRecipe;
        ClientPacketProxy.screenData = tag -> {
            if (Minecraft.getInstance().gui.screen() instanceof IDataReceiver receiver) {
                receiver.receive(tag);
            }
        };
        ClientPacketProxy.infinityRingSpawn = InfinityRingControlScreen::acceptSpawn;
        ClientPacketProxy.updateDimensions = InfinityRingControlScreen::applyKnownLevels;
        ClientPacketProxy.neutronRingOpen = NeutronRingManageScreen::open;
        ClientPacketProxy.neutronRingPreview = NeutronRingManageScreen::acceptPreview;
        screens.registerScreen(ModMenus.extreme_crafting_table, ExtremeCraftScreen::new);
        screens.registerScreen(ModMenus.nether_crafting_tile_table, NetherCraftScreen::new);
        screens.registerScreen(ModMenus.end_crafting_tile_table, EndCraftScreen::new);
        screens.registerScreen(ModMenus.sculk_crafting_tile_table, SculkCraftScreen::new);
        screens.registerScreen(ModMenus.neutron_collector, NeutronCollectorScreen::new);
        screens.registerScreen(ModMenus.neutron_compressor, NeutronCompressorScreen::new);
        screens.registerScreen(ModMenus.extreme_smithing_table, ExtremeSmithingScreen::new);
        screens.registerScreen(ModMenus.extreme_anvil, ExtremeAnvilScreen::new);
        screens.registerScreen(ModMenus.infinity_chest, InfinityChestScreen::new);
        screens.registerScreen(ModMenus.tesseract, TesseractScreen::new);
        screens.registerScreen(ModMenus.tesseract_channel, TesseractChannelScreen::new);
        screens.registerScreen(ModMenus.infinity_clock_menu, InfinityClockScreen::new);
        screens.registerScreen(ModMenus.infinity_bucket, InfinityBucketScreen::new);
        screens.registerScreen(ModMenus.GENERIC_9x27, CompressedChestScreen::new);
        screens.register(bus);
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(CONFIG_KEY);
        event.register(FILTER_KEY);
        event.register(RING_KEY);
        event.register(ModeWheelClient.KEY);
    }

    @SubscribeEvent
    public static void handleClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ModeWheelClient.tick(minecraft);
        InfinityWings.tick(minecraft.level);

        while (CONFIG_KEY.consumeClick()) {
            minecraft.gui.setScreen(new AvaritiaConfigScreen(minecraft.gui.screen()));
        }

        while (FILTER_KEY.consumeClick()) {
            if (minecraft.player == null) continue;
            if (minecraft.gui.screen() instanceof ItemFilterScreen) {
                minecraft.gui.setScreen(null);
            } else if (minecraft.player.getMainHandItem().getItem() instanceof IFilterItem) {
                minecraft.gui.setScreen(new ItemFilterScreen());
            }
        }

        while (RING_KEY.consumeClick()) {
            if (minecraft.player != null) {
                NetworkHandler.sendToServer(new C2SOpenRingPacket());
            }
        }

        if (!minecraft.isPaused()) {
            ++renderTime;
        }
        if (minecraft.player != null && minecraft.level != null) {
            calculateDarknessIntensity(minecraft.player, minecraft.level);
        }
    }

    @SubscribeEvent
    public static void registerItemModels(RegisterEvent event) {
        event.register(ClientRegistries.ITEM_MODEL_TYPE, registry -> {
            // 这些 id 对应 datagen 输出到 items/*.json 的自定义 item model type。
            registry.register(id("cosmic"), AvaritiaItemModelLoaders.Cosmic.MAP_CODEC);
            registry.register(id("cosmic_arc"), AvaritiaItemModelLoaders.CosmicArc.MAP_CODEC);
            registry.register(id("hell"), AvaritiaItemModelLoaders.Hell.MAP_CODEC);
            registry.register(id("eternal"), AvaritiaItemModelLoaders.Eternal.MAP_CODEC);
            registry.register(id("unstable"), AvaritiaItemModelLoaders.Unstable.MAP_CODEC);
            registry.register(id("halo"), AvaritiaItemModelLoaders.Halo.MAP_CODEC);
            registry.register(id("halo_cosmic"), AvaritiaItemModelLoaders.HaloCosmic.MAP_CODEC);
            registry.register(id("halo_eternal"), AvaritiaItemModelLoaders.HaloEternal.MAP_CODEC);
        });
    }

    @SubscribeEvent
    public static void registerSpecialModelRenderers(RegisterEvent event) {
        event.register(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, registry -> {
            registry.register(id("infinity_shield"), InfinityShieldRender.Unbaked.MAP_CODEC);
            registry.register(id("infinity_chest"), InfinityChestItemRender.Unbaked.MAP_CODEC);
            registry.register(id("compressed_chest"), CompressedChestItemRender.Unbaked.MAP_CODEC);
        });
    }

    private static void registerParticleProviders(IEventBus bus) {
        var particles = DependentDeferredRegister.createParticleProviders(Const.MOD_ID);
        particles.registerSpriteRegistration(ModParticles.CHARGE, ChargeParticle.Factory::new);
        particles.registerSpriteRegistration(ModParticles.SHOCKWAVE_PARTICLE, ShockwaveParticle.Provider::new);
        particles.register(bus);
    }

    @SubscribeEvent
    public static void onRenderLevel(SubmitCustomGeometryEvent event) {
        CosmicRenderQueue.renderAll(event.getSubmitNodeCollector());
    }

    private static void renderDarknessOverlay(GuiGraphicsExtractor guiGraphics) {
        if (darknessIntensity > 0.01f) {
            int alpha = Math.min(255, (int) (darknessIntensity * 255));
            guiGraphics.fill(0, 0, guiGraphics.guiWidth(), guiGraphics.guiHeight(), alpha << 24);
        }
    }

    private static void calculateDarknessIntensity(Player player, Level level) {
        Vec3 playerPos = player.position();
        double maxDistance = 10.0;
        float maxIntensity = 0.0f;

        for (GapingVoidEntity pearl : level.getEntitiesOfClass(GapingVoidEntity.class, player.getBoundingBox().inflate(maxDistance))) {
            double distance = playerPos.distanceTo(pearl.position());
            if (distance < maxDistance) {
                float intensity = (float) Math.max(0.0, 1.0 - Math.max(0.0, (distance - 4.0) / 6.0));
                if (intensity > maxIntensity) {
                    maxIntensity = intensity;
                }
            }
        }

        if (maxIntensity > darknessIntensity) {
            darknessIntensity = Math.min(maxIntensity, darknessIntensity + 0.05f);
        } else if (maxIntensity < darknessIntensity) {
            darknessIntensity = Math.max(maxIntensity, darknessIntensity - 0.05f);
        }
    }

    /*private static void handleInfinityElytraControls(Minecraft minecraft) {
        Player player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.screen != null) {
           resetInfinityElytraControls();
            return;
        }

        if (!InfinityElytraUtils.hasInfinityElytraEquipped(player)) {
            resetInfinityElytraControls();
            return;
        }

        boolean canRequestGlide = !player.isPassenger()
                && !player.isInWater()
                && !player.onClimbable()
                && !player.getAbilities().flying;
        boolean wantsLaunch = canRequestGlide
                && !player.isFallFlying()
                && minecraft.options.keyJump.isDown();
        boolean wantsBoost = (player.isFallFlying() || wantsLaunch)
                && minecraft.options.keySprint.isDown()
                && !minecraft.options.keyShift.isDown();

        syncInfinityElytraControls(wantsLaunch || wantsBoost, wantsBoost);
    }*/

    /*private static void syncInfinityElytraControls(boolean flyingIntent, boolean boosting) {
        if (!flyingIntent) {
            resetInfinityElytraControls();
            return;
        }

        boolean changed = flyingIntent != infinityElytraLastFlyingIntent || boosting != infinityElytraLastBoosting;
        if (changed || infinityElytraPacketCooldown <= 0) {
            NetworkHandler.sendToServer(new C2SElytraSpeedUpPacket(flyingIntent, boosting));
            infinityElytraLastFlyingIntent = flyingIntent;
            infinityElytraLastBoosting = boosting;
            infinityElytraPacketCooldown = boosting ? INFINITY_ELYTRA_BOOST_PACKET_INTERVAL : INFINITY_ELYTRA_LAUNCH_PACKET_INTERVAL;
        } else {
            infinityElytraPacketCooldown--;
        }
    }*/

    /*private static void resetInfinityElytraControls() {
        infinityElytraLastFlyingIntent = false;
        infinityElytraLastBoosting = false;
        infinityElytraPacketCooldown = 0;
    }*/

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Const.MOD_ID, path);
    }
}
