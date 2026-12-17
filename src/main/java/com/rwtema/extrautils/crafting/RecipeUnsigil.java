package com.rwtema.extrautils.crafting;

import com.rwtema.extrautils.ExtraUtils;
import com.rwtema.extrautils.helper.XURandom;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;

import java.util.Random;

public class RecipeUnsigil implements IRecipe
{
	Random rand = XURandom.getInstance();

	@Override
	public boolean matches(InventoryCrafting inv, World world)
	{
		boolean hasSigil = false;

		for (int i = 0; i < inv.getSizeInventory(); ++i)
		{
			ItemStack stack = inv.getStackInSlot(i);
			if (stack != null)
			{
				if (stack.getItem() == ExtraUtils.divisionSigil)
				{
					if (stack.hasTagCompound())
						return false;

					// TODO gamerforEA code start
					if (hasSigil)
						return false;
					// TODO gamerforEA code end

					hasSigil = true;
				}
				// TODO gamerforEA code start
				else
					return false;
				// TODO gamerforEA code end
			}
		}

		return hasSigil;
	}

	@Override
	public ItemStack getCraftingResult(InventoryCrafting inventorycrafting)
	{
		return new ItemStack(Items.iron_ingot, 1 + this.rand.nextInt(1 + this.rand.nextInt(1 + this.rand.nextInt(1 + this.rand.nextInt(1 + this.rand.nextInt(63))))));
	}

	@Override
	public int getRecipeSize()
	{
		return 1;
	}

	@Override
	public ItemStack getRecipeOutput()
	{
		return new ItemStack(Items.iron_ingot, 1);
	}
}
