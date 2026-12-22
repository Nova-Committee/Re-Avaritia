package committee.nova.mods.avaritia.common.entity;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.gamerules.GameRules;
import com.mojang.authlib.GameProfile;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
//? if 1.21.11 {
/*import net.neoforged.neoforge.event.level.BlockEvent;
*///?} else {
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
//?}
import committee.nova.mods.avaritia.init.registry.ModEntityTypes;
import committee.nova.mods.avaritia.init.registry.ModDamageTypes;
import committee.nova.mods.avaritia.init.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class GapingVoidEntity extends Entity {
    private static final GameProfile AVARITIA_FAKE_PLAYER = new GameProfile(UUID.fromString("32283731-bbef-487c-bb69-c7e32f84ed27"), "[Avaritia]");
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(GapingVoidEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTIVITY = SynchedEntityData.defineId(GapingVoidEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> EVAPORATION = SynchedEntityData.defineId(GapingVoidEntity.class, EntityDataSerializers.INT);

    private final BlackHoleSuction suction = new BlackHoleSuction();
    private final BlackHoleAnimation animation = new BlackHoleAnimation();
    private int absorbedMatter;
    private UUID ownerId;

    public GapingVoidEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public GapingVoidEntity(Level level) {
        this(ModEntityTypes.GAPING_VOID.get(), level);
    }

    public GapingVoidEntity(Level level, LivingEntity shooter) {
        this(level);
        setUser(shooter);
    }

    public void setUser(LivingEntity user) {
        ownerId = user.getUUID();
    }

    private Player owner(ServerLevel level) {
        return ownerId == null ? null : level.getPlayerByUUID(ownerId);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        builder.define(AGE, 0);
        builder.define(ACTIVITY, 0);
        builder.define(EVAPORATION, BlackHoleLifecycle.ACTIVE);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull ValueInput tag) {
        int age = Math.max(0, tag.getIntOr("age", 0));
        entityData.set(AGE, age);
        absorbedMatter = Math.max(0, tag.getIntOr("absorbed_matter", 0));
        int storedTick = tag.getIntOr("evaporation_tick", BlackHoleLifecycle.ACTIVE);
        setEvaporationTick(BlackHoleLifecycle.savedEvaporation(age, tag.getBooleanOr("evaporating", false), storedTick));
        String savedOwner = tag.getStringOr("black_hole_owner", "");
        ownerId = savedOwner.isEmpty() ? null : UUID.fromString(savedOwner);
    }

    @Override
    protected void addAdditionalSaveData(@NotNull ValueOutput tag) {
        tag.putInt("age", getAge());
        tag.putInt("absorbed_matter", absorbedMatter);
        tag.putInt("evaporation_tick", evaporationTick());
        if (ownerId != null) {
            tag.putString("black_hole_owner", ownerId.toString());
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (getAge() == 0) {
                server.playSound(null, getX(), getY(), getZ(), ModSounds.GAPING_VOID, SoundSource.HOSTILE, 8.0F, 1.0F);
            }
            suction.tickGameplay(server, this);
        } else {
            animation.tick(getAge(), evaporationTick(), activity());
            BlackHoleEffects.tickClient(this, animation);
        }
    }

    public int getAge() {
        return entityData.get(AGE);
    }

    void advanceAge() {
        entityData.set(AGE, getAge() + 1);
    }

    int evaporationTick() {
        return entityData.get(EVAPORATION);
    }

    void setEvaporationTick(int tick) {
        entityData.set(EVAPORATION, tick);
    }

    public float renderAge(float partialTick) {
        return animation.age(getAge(), partialTick);
    }

    public float evaporationProgress(float partialTick) {
        return animation.evaporation(evaporationTick(), partialTick);
    }

    int activity() {
        return entityData.get(ACTIVITY);
    }

    void setActivity(int activity) {
        entityData.set(ACTIVITY, activity);
    }

    int absorbedMatter() {
        return absorbedMatter;
    }

    void recordAbsorption(int amount) {
        absorbedMatter += amount;
    }

    public Vec3 suctionCenter() {
        return position().add(0.0, BlackHoleLifecycle.CENTER_HEIGHT, 0.0);
    }

    static void syncPlayerMotion(Entity target) {
        if (target instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }

    boolean blockSuctionAllowed(ServerLevel level) {
        return level.getGameRules().get(GameRules.MOB_GRIEFING);
    }

    boolean mayDetach(ServerLevel level, BlockPos pos, BlockState state) {
        Player player = owner(level);
        if (player == null) {
            player = FakePlayerFactory.get(level, AVARITIA_FAKE_PLAYER);
        }
        if (!level.mayInteract(player, pos)) {
            return false;
        }
        //? if 1.21.11 {
        /*var event = new BlockEvent.BreakEvent(level, pos, state, player);
        *///?} else {
        var event = new BreakBlockEvent(level, pos, state, player);
        //?}
        NeoForge.EVENT_BUS.post(event);
        return !event.isCanceled();
    }

    boolean isInWorldBorder(ServerLevel level, BlockPos pos) {
        return level.getWorldBorder().isWithinBounds(pos);
    }

    BlackHoleDebris createDebris(ServerLevel level) {
        return new BlackHoleDebris(ModEntityTypes.BLACK_HOLE_DEBRIS.get(), level);
    }

    void consumeLiving(LivingEntity living) {
        ServerLevel level = (ServerLevel) level();
        damageLiving(level, living, damageSources().fellOutOfWorld(), false);
    }

    private void damageLiving(ServerLevel level, LivingEntity living, DamageSource source, boolean explosion) {
        if (living instanceof EnderDragon dragon) {
            dragon.hurt(level, dragon.head, source, 1000.0F);
            if (explosion) {
                dragon.setHealth(0.0F);
            }
        } else {
            if (living instanceof WitherBoss wither && explosion) {
                wither.setInvulnerableTicks(0);
            }
            living.hurtServer(level, source, 1000.0F);
        }
    }

    void finishExplosion(ServerLevel level) {
        level.explode(this, getX(), getY(), getZ(), 6.0F,
                blockSuctionAllowed(level) ? Level.ExplosionInteraction.BLOCK : Level.ExplosionInteraction.NONE);
        Player owner = owner(level);
        DamageSource source = owner == null ? damageSources().fellOutOfWorld() : ModDamageTypes.source(owner);
        AABB blast = AABB.ofSize(position(), 8.0, 8.0, 8.0);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, blast, BlackHoleSuction::canAffectLiving)) {
            damageLiving(level, living, source, true);
        }
        discard();
    }

    @Override
    public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float amount) {
        return false;
    }
}
