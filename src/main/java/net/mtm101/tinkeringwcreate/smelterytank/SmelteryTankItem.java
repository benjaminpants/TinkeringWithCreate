package net.mtm101.tinkeringwcreate.smelterytank;

import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.equipment.symmetryWand.SymmetryWandItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.mtm101.tinkeringwcreate.registers.ModBlockEntities;

public class SmelteryTankItem extends AbstractHeatingTankItem {
    public SmelteryTankItem(Block pBlock, Properties pProperties) {
        super(pBlock, pProperties);
    }

    @Override
    public BlockEntityType getBlockEntityType() {
        return ModBlockEntities.SMELTERY_TANK_BLOCK_ENTITY.get();
    }

    @Override
    public boolean blockStateBelongsToUs(BlockState state) {
        return SmelteryTankBlock.isSmelteryTank(state);
    }
}
