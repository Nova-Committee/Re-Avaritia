package committee.nova.mods.avaritia.common.item.resources;

import committee.nova.mods.avaritia.api.common.item.BaseItem;
import committee.nova.mods.avaritia.common.entity.EndestPearlEntity;
import committee.nova.mods.avaritia.init.registry.ModRarities;
import committee.nova.mods.avaritia.util.ToolUtils;
import net.minecraft.core.Direction;
//? if 26.4 {
import net.minecraft.core.Holder;
//?}
import net.minecraft.core.Position;
//? if 26.4 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.ShootProjectileDispenseBehavior;
//?}
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

//? if 26.4 {
import java.util.List;
//?}

/**
 * Description:
 * @author cnlimiter
 * Date: 2022/4/3 0:31
 * Version: 1.0
 */
public class EndestPearlItem extends BaseItem implements ProjectileItem {
    public EndestPearlItem() {
        super(properties -> properties
                .rarity(ModRarities.EPIC)
                .stacksTo(16)
                //? if 26.4 {
                .component(DataComponents.DISPENSE_BEHAVIOR,
                        Holder.direct(List.of(ShootProjectileDispenseBehavior.DEFAULT)))
                //?}
        );
    }

    @Override
    public @NotNull Projectile asProjectile(@NotNull Level level, Position pos, @NotNull ItemStack stack, @NotNull Direction direction) {
        EndestPearlEntity pearl = new EndestPearlEntity(level, pos.x(), pos.y(), pos.z());
        pearl.setItem(stack);
        return pearl;
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level world, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        ToolUtils.pearlAttack(player, stack, world);
        return InteractionResult.SUCCESS;
    }
}
