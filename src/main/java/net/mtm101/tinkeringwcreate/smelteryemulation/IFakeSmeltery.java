package net.mtm101.tinkeringwcreate.smelteryemulation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.module.MeltingModule;
import slimeknights.tconstruct.smeltery.block.entity.module.MeltingModuleInventory;
import slimeknights.tconstruct.smeltery.block.entity.module.MultitankFuelModule;
import slimeknights.tconstruct.smeltery.block.entity.tank.SmelteryTank;

public interface IFakeSmeltery {
    void setFakeMultiblock(FakeMultiblock us);
    void publicTick();
    void updateContentSize(int mb, int items);
    MeltingModuleInventory getMeltingInventory();
    SmelteryTank<HeatingStructureBlockEntity> getTank();
    void saveSynced(CompoundTag compound);
    void saveAdditional(CompoundTag compound);
    void load(CompoundTag nbt);
    void setLevel(Level pLevel);
    MultitankFuelModule getFuelModule();
    void setTempAndRate(int temp, int rate);
    default ArchivedSmelteryData archiveData()
    {
        ArchivedSmelteryData toReturn = new ArchivedSmelteryData();
        MeltingModuleInventory inv = getMeltingInventory();
        for (int i = 0; i < inv.getSlots(); i++)
        {
            MeltingModule moduleAt = inv.getModule(i);
            if (moduleAt.isEmpty()) continue;
            toReturn.itemStacks.add(moduleAt.getStack().copy());
            toReturn.itemAmount += moduleAt.getStack().getCount();
        }
        SmelteryTank<HeatingStructureBlockEntity> tank = getTank();
        for (int i = 0; i < tank.getTanks(); i++)
        {
            if (tank.getFluidInTank(i).isEmpty()) continue;
            toReturn.fluidStacks.add(tank.getFluidInTank(i).copy());
            toReturn.fluidAmount += tank.getFluidInTank(i).getAmount();
        }
        return toReturn;
    }
}
