package net.mtm101.tinkeringwcreate.smelterytank;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.mtm101.tinkeringwcreate.registers.ModBlockEntities;

public class SmelteryTankBlock extends AbstractHeatingTankBlock<SmelteryTankBlockEntity>
{
    public static final int ITEMS_PER_BLOCK = 4;
    public static final int MB_PER_BLOCK = 1080;

    public SmelteryTankBlock(Properties pProperties) {
        super(pProperties);
    }

    @Override
    public boolean checkIfOurBlockEntity(BlockEntity ent) {
        return ent instanceof SmelteryTankBlockEntity;
    }

    public static boolean isSmelteryTank(BlockState state) {
        return state.getBlock() instanceof SmelteryTankBlock;
    }

    @Override
    public Class<SmelteryTankBlockEntity> getBlockEntityClass() {
        return SmelteryTankBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SmelteryTankBlockEntity> getBlockEntityType() {
        return ModBlockEntities.SMELTERY_TANK_BLOCK_ENTITY.get();
    }
}
