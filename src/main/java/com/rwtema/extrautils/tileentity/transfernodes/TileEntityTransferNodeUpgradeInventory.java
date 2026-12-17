package com.rwtema.extrautils.tileentity.transfernodes;

import cofh.api.energy.IEnergyContainerItem;
import cofh.api.energy.IEnergyHandler;
import com.rwtema.extrautils.ExtraUtils;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

// TODO gamerforEA tiny optimizations
public class TileEntityTransferNodeUpgradeInventory extends InventoryBasic
{
	// TODO gamerforEA code start
	private static final Item REDSTONE_TORCH = Item.getItemFromBlock(Blocks.redstone_torch);
	// TODO gamerforEA code end

	private final boolean isEnergy;
	public TileEntityTransferNode node;

	public TileEntityTransferNodeUpgradeInventory(int par3, TileEntityTransferNode node)
	{
		super("Upgrade Inventory", true, par3);
		this.node = node;
		this.isEnergy = node.getNode() instanceof IEnergyHandler;
	}

	@Override
	public boolean isItemValidForSlot(int slot, ItemStack stack)
	{
		return stack != null && (this.pipeType(stack) > 0 || this.isEnergy(stack) || this.hasUpgradeNo(stack));
	}

	public boolean hasUpgradeNo(ItemStack stack)
	{
		if (stack == null)
			return false;

		Item item = stack.getItem();

		// TODO gamerforEA code replace, old code:
		// return item != null && (item == Items.glowstone_dust || item == ExtraUtils.nodeUpgrade || item == Item.getItemFromBlock(Blocks.redstone_torch));
		return item != null && (item == Items.glowstone_dust || item == ExtraUtils.nodeUpgrade || item == REDSTONE_TORCH);
		// TODO gamerforEA code end
	}

	public int getUpgradeNo(ItemStack stack)
	{
		Item item = stack.getItem();

		// TODO gamerforEA code replace, old code:
		// return item == Items.glowstone_dust ? -1 : item == Item.getItemFromBlock(Blocks.redstone_torch) ? -2 : stack.getItemDamage();
		return item == Items.glowstone_dust ? -1 : item == REDSTONE_TORCH ? -2 : stack.getItemDamage();
		// TODO gamerforEA code end
	}

	public boolean isEnergy(ItemStack item)
	{
		return this.isEnergy && item.getItem() instanceof IEnergyContainerItem;
	}

	public int pipeType(ItemStack stack)
	{
		if (stack == null)
			return -1;

		Item item = stack.getItem();
		if (item instanceof ItemBlock && ((ItemBlock) item).field_150939_a instanceof BlockTransferPipe)
		{
			int i = stack.getItemDamage() + ((BlockTransferPipe) ((ItemBlock) item).field_150939_a).pipePage * 16;
			return this.isValidPipeType(i) ? i : -1;
		}

		return -1;
	}

	public boolean isValidPipeType(int i)
	{
		return (i <= 0 || i > 7) && i != 9 && i != 15;
	}

	@Override
	public void markDirty()
	{
		this.node.calcUpgradeModifiers();
		this.node.markDirty();
		super.markDirty();
	}
}
