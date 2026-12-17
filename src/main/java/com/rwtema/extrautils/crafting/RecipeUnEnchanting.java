package com.rwtema.extrautils.crafting;

import com.gamerforea.extrautilities.EventConfig;
import com.rwtema.extrautils.ExtraUtils;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;

import java.util.LinkedHashMap;
import java.util.Map;

public class RecipeUnEnchanting implements IRecipe
{
	@Override
	public boolean matches(InventoryCrafting inventorycrafting, World world)
	{
		return this.getCraftingResult(inventorycrafting) != null;
	}

	@Override
	public ItemStack getCraftingResult(InventoryCrafting inventorycrafting)
	{
		if (inventorycrafting.getSizeInventory() != 9)
			return null;
		int curRow = -1;

		for (int x = 0; x < 3; ++x)
		{
			for (int y = 0; y < 3; ++y)
			{
				ItemStack stack = inventorycrafting.getStackInRowAndColumn(x, y);

				// TODO gamerforEA add condition [2]
				if (stack != null && stack.stackSize > 0)
				{
					if (curRow == -1)
					{
						if (y != 0)
							return null;

						curRow = x;
					}
					else if (x != curRow)
						return null;
				}
				else if (curRow == x)
					return null;
			}
		}

		if (curRow == -1)
			return null;
		ItemStack upStack = inventorycrafting.getStackInRowAndColumn(curRow, 0);
		ItemStack middleStack = inventorycrafting.getStackInRowAndColumn(curRow, 1);
		ItemStack downStack = inventorycrafting.getStackInRowAndColumn(curRow, 2);
		if (middleStack.getItem() != ExtraUtils.divisionSigil)
			return null;
		if (middleStack.hasTagCompound() && middleStack.getTagCompound().hasKey("damage"))
		{
			Item upItem = upStack.getItem();
			Item downItem = downStack.getItem();
			if (upItem == Items.iron_ingot && downItem == Items.diamond)
				return null;

			// TODO gamerforEA code start
			if (EventConfig.disableSigilStack)
			{
				if (upStack.stackSize != 1)
					return null;
				if (downStack.stackSize != 1)
					return null;
			}
			if (upItem.hasContainerItem(upStack))
				return null;
			if (downItem.hasContainerItem(downStack))
				return null;
			// TODO gamerforEA code end

			Map<Integer, Integer> upEnchantments = EnchantmentHelper.getEnchantments(upStack);
			Map<Integer, Integer> downEnchantments = EnchantmentHelper.getEnchantments(downStack);
			if (downEnchantments == null || downEnchantments.isEmpty())
			{
				if (downItem == Items.book && upItem != Items.book && upEnchantments != null && !upEnchantments.isEmpty())
				{
					LinkedHashMap<Integer, Integer> re = new LinkedHashMap<>();

					for (Integer o : upEnchantments.keySet())
					{
						int id = o;
						int level = upEnchantments.get(id);
						if (level > 1)
							re.put(id, level - 1);
					}

					ItemStack r = upStack.copy();
					if (r.hasTagCompound())
						r.getTagCompound().removeTag("ench");

					EnchantmentHelper.setEnchantments(re, r);

					// TODO gamerforEA code start
					r.stackSize = 1;
					// TODO gamerforEA code end

					return r;
				}

				if (upEnchantments == null || upEnchantments.isEmpty())
					return null;
			}

			LinkedHashMap<Integer, Integer> re = new LinkedHashMap<>();
			boolean overlap = false;

			for (Integer o : upEnchantments.keySet())
			{
				int id = o;
				int level = upEnchantments.get(id);
				if (downEnchantments != null && downEnchantments.containsKey(id))
				{
					overlap = true;
					level = level - downEnchantments.get(id);
					if (level > 0)
						re.put(id, level);
				}
				else
					re.put(id, level);
			}

			if (!overlap)
				return null;
			ItemStack r = upStack.copy();

			// TODO gamerforEA code start
			r.stackSize = 1;
			// TODO gamerforEA code end

			if (r.hasTagCompound())
				r.getTagCompound().removeTag("ench");

			EnchantmentHelper.setEnchantments(re, r);
			return r;
		}
		return null;
	}

	@Override
	public int getRecipeSize()
	{
		return 3;
	}

	@Override
	public ItemStack getRecipeOutput()
	{
		return null;
	}
}
