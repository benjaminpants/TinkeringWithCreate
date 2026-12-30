package net.mtm101.tinkeringwcreate.smelteryemulation;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;

public class ArchivedSmelteryData
{
    public ArrayList<ItemStack> itemStacks = new ArrayList<>();
    public ArrayList<FluidStack> fluidStacks = new ArrayList<>();
    public int fluidAmount = 0;
    public int itemAmount = 0;
}
