package net.mtm101.tinkeringwcreate.smelterytank;

import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.mtm101.tinkeringwcreate.smelteryemulation.ArchivedSmelteryData;
import slimeknights.tconstruct.smeltery.block.controller.ControllerBlock;
import slimeknights.tconstruct.smeltery.block.entity.module.MeltingModuleInventory;

import java.util.ArrayList;
import java.util.HashSet;

public abstract class AbstractHeatingTankBlock<T extends AbstractHeatingTankBlockEntity> extends Block implements IBE<T>, IWrenchable
{
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    public static final BooleanProperty BOTTOM = BooleanProperty.create("bottom");
    public static final EnumProperty<FluidTankBlock.Shape> SHAPE = EnumProperty.create("shape", FluidTankBlock.Shape.class);
    public static final BooleanProperty IN_STRUCTURE = ControllerBlock.IN_STRUCTURE;

    public AbstractHeatingTankBlock(Properties pProperties) {
        super(pProperties);
        registerDefaultState(defaultBlockState().setValue(TOP, true)
                .setValue(BOTTOM, true)
                .setValue(SHAPE, FluidTankBlock.Shape.WINDOW)
                .setValue(IN_STRUCTURE, true));
    }

    @Override
    public VoxelShape getVisualShape(BlockState pState, BlockGetter pReader, BlockPos pPos, CollisionContext pContext) {
        return Shapes.empty();
    }

    @Override
    public float getShadeBrightness(BlockState pState, BlockGetter pLevel, BlockPos pPos) {
        return 1.0F;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> p_206840_1_)
    {
        p_206840_1_.add(TOP, BOTTOM, SHAPE, IN_STRUCTURE);
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE)
            return state;
        boolean x = mirror == Mirror.FRONT_BACK;
        switch (state.getValue(SHAPE)) {
            case WINDOW_NE:
                return state.setValue(SHAPE, x ? FluidTankBlock.Shape.WINDOW_NW : FluidTankBlock.Shape.WINDOW_SE);
            case WINDOW_NW:
                return state.setValue(SHAPE, x ? FluidTankBlock.Shape.WINDOW_NE : FluidTankBlock.Shape.WINDOW_SW);
            case WINDOW_SE:
                return state.setValue(SHAPE, x ? FluidTankBlock.Shape.WINDOW_SW : FluidTankBlock.Shape.WINDOW_NE);
            case WINDOW_SW:
                return state.setValue(SHAPE, x ? FluidTankBlock.Shape.WINDOW_SE : FluidTankBlock.Shape.WINDOW_NW);
            default:
                return state;
        }
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        for (int i = 0; i < rotation.ordinal(); i++)
            state = rotateOnce(state);
        return state;
    }

    private BlockState rotateOnce(BlockState state) {
        switch (state.getValue(SHAPE)) {
            case WINDOW_NE:
                return state.setValue(SHAPE, FluidTankBlock.Shape.WINDOW_SE);
            case WINDOW_NW:
                return state.setValue(SHAPE, FluidTankBlock.Shape.WINDOW_NE);
            case WINDOW_SE:
                return state.setValue(SHAPE, FluidTankBlock.Shape.WINDOW_SW);
            case WINDOW_SW:
                return state.setValue(SHAPE, FluidTankBlock.Shape.WINDOW_NW);
            default:
                return state;
        }
    }

    @Override
    public VoxelShape getBlockSupportShape(BlockState pState, BlockGetter pReader, BlockPos pPos) {
        return Shapes.block();
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        withBlockEntityDo(context.getLevel(), context.getClickedPos(), T::toggleWindows);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean moved) {
        if (oldState.getBlock() == state.getBlock())
            return;
        if (moved)
            return;
        withBlockEntityDo(world, pos, T::updateConnectivity);
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader world, BlockPos pos, Entity entity) {
        SoundType soundType = super.getSoundType(state, world, pos, entity);
        if (entity != null && entity.getPersistentData()
                .contains("SilenceTankSound"))
            return FluidTankBlock.SILENCED_METAL;
        return soundType;
    }

    public abstract boolean checkIfOurBlockEntity(BlockEntity ent);

    @Override
    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.hasBlockEntity() && (state.getBlock() != newState.getBlock() || !newState.hasBlockEntity())) {
            BlockEntity be = world.getBlockEntity(pos);
            if (!checkIfOurBlockEntity(be))
                return;

            AbstractHeatingTankBlockEntity tankBE = (AbstractHeatingTankBlockEntity)be;
            // before we attempt to split, store all the BlockEntities in the current structure, so we can attempt redistribution logic
            // (only if we are the controller)
            int height = tankBE.getHeight();
            int width = tankBE.getWidth();
            ArrayList<AbstractHeatingTankBlockEntity> blockEntitiesToFill = null;
            ArchivedSmelteryData archive = null;
            if (tankBE.isController() && !(height == 1 && width == 1))
            {
                archive = tankBE.getFakeEntity().archiveData();
                blockEntitiesToFill = new ArrayList<>();
                Direction.Axis axis = tankBE.getMainConnectionAxis();
                BlockPos origin = tankBE.getBlockPos();
                for (int yOffset = 0; yOffset < height; yOffset++) {
                    for (int xOffset = 0; xOffset < width; xOffset++) {
                        for (int zOffset = 0; zOffset < width; zOffset++) {

                            BlockPos bPos = switch (axis) {
                                case X -> origin.offset(yOffset, xOffset, zOffset);
                                case Y -> origin.offset(xOffset, yOffset, zOffset);
                                case Z -> origin.offset(xOffset, zOffset, yOffset);
                            };

                            AbstractHeatingTankBlockEntity partAt = ConnectivityHandler.partAt(be.getType(), world, bPos);
                            if (partAt == null)
                                continue;
                            if (!partAt.getController().equals(origin))
                                continue;
                            blockEntitiesToFill.add(partAt); // to process later
                        }
                    }
                }
            }
            world.removeBlockEntity(pos);
            ConnectivityHandler.splitMulti(tankBE);
            if (blockEntitiesToFill == null) return; // we have nothing to process, do nothing
            // figure out what fluids to redistribute.
            HashSet<AbstractHeatingTankBlockEntity> redistributeTargets = new HashSet<>(); // list of all found (unique) controllers
            for (AbstractHeatingTankBlockEntity blockE: blockEntitiesToFill)
            {
                if (blockE == be) continue; // we are not a valid redistribution target we are about to be destroyed
                if (!checkIfOurBlockEntity(be)) continue; // not us
                if (blockE.isController())
                {
                    redistributeTargets.add(blockE);
                    blockE.InitializeFakeEntity();
                }
            }
            int itemsToGivePer = (int)Math.ceil(archive.itemAmount / (double)redistributeTargets.size());
            int fluidToGivePer = (int)Math.ceil(archive.fluidAmount / (double)redistributeTargets.size());
            while (!archive.itemStacks.isEmpty() || !archive.fluidStacks.isEmpty())
            {
                for (AbstractHeatingTankBlockEntity blockE: redistributeTargets)
                {
                    int fluidGiven = 0;
                    int itemsGiven = 0;
                    while (fluidGiven < fluidToGivePer)
                    {
                        if (archive.fluidStacks.isEmpty()) break;
                        int chosenFluidIndex = world.getRandom().nextInt(archive.fluidStacks.size());
                        FluidStack retrievedStack = archive.fluidStacks.get(chosenFluidIndex);
                        int amountTaken = Math.min(retrievedStack.getAmount(), fluidToGivePer);
                        FluidStack fillStack = retrievedStack.copy();
                        fillStack.setAmount(amountTaken);
                        retrievedStack.shrink(amountTaken);
                        fluidGiven += amountTaken;
                        if (retrievedStack.isEmpty())
                        {
                            archive.fluidStacks.remove(retrievedStack);
                        }
                        blockE.getFakeEntity().getTank().fill(fillStack, IFluidHandler.FluidAction.EXECUTE);
                    }
                    while (itemsGiven < itemsToGivePer)
                    {
                        if (archive.itemStacks.isEmpty()) break;
                        int chosenItemIndex = world.getRandom().nextInt(archive.itemStacks.size());
                        ItemStack retrievedStack = archive.itemStacks.get(chosenItemIndex);
                        ItemStack fillStack = retrievedStack.split(itemsToGivePer);
                        int amountTaken = fillStack.getCount();
                        if (retrievedStack.isEmpty())
                        {
                            archive.itemStacks.remove(retrievedStack);
                        }
                        MeltingModuleInventory meltingInv = blockE.getFakeEntity().getMeltingInventory();
                        for (int i = 0; i < meltingInv.getSlots(); i++)
                        {
                            if (!meltingInv.validSlot(i)) continue;
                            if (!meltingInv.getStackInSlot(i).isEmpty()) continue;
                            amountTaken = meltingInv.insertItem(i, fillStack, false).getCount();
                            break;
                        }
                        itemsGiven += amountTaken;
                    }
                }
            }
            for (AbstractHeatingTankBlockEntity blockE: redistributeTargets)
            {
                blockE.updateToClients();
            }
        }
    }
}
