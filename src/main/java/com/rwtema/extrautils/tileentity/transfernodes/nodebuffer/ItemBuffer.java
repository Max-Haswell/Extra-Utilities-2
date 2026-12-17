package com.rwtema.extrautils.tileentity.transfernodes.nodebuffer;

import com.rwtema.extrautils.helper.XUHelper;
import com.rwtema.extrautils.tileentity.transfernodes.InvHelper;
import com.rwtema.extrautils.tileentity.transfernodes.TNHelper;
import com.rwtema.extrautils.tileentity.transfernodes.pipes.IPipe;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

// TODO gamerforEA tiny optimizations
public class ItemBuffer implements INodeBuffer
{
	public INode node;
	public ItemStack item = null;

	@Override
	public boolean transfer(TileEntity tile, ForgeDirection side, IPipe insertingPipe, int x, int y, int z, ForgeDirection travelDir)
	{
		if (this.item != null && tile instanceof IInventory && side != ForgeDirection.UNKNOWN)
		{
			boolean nonSided = !(tile instanceof ISidedInventory);
			IInventory inv = TNHelper.getInventory(tile);
			int empty = -1;
			int filter = -1;
			int maxStack = Math.min(this.item.getMaxStackSize(), inv.getInventoryStackLimit());
			if (insertingPipe != null)
				filter = insertingPipe.limitTransfer(tile, side, this);

			if (filter < 0)
				filter = maxStack;
			else if (filter == 0)
				return true;

			// TODO gamerforEA code replace, old code:
			// boolean flag = true;
			boolean flag = false;
			// TODO gamerforEA code end

			for (int i : InvHelper.getSlots(inv, side.ordinal()))
			{
				ItemStack dest = inv.getStackInSlot(i);
				if (dest == null)
				{
					if (empty == -1 && inv.isItemValidForSlot(i, this.item) && (nonSided || ((ISidedInventory) inv).canInsertItem(i, this.item, side.ordinal())))
						empty = i;
				}
				else if (maxStack - dest.stackSize > 0 && filter > 0)
					if (InvHelper.canStack(this.item, dest) && inv.isItemValidForSlot(i, this.item) && (nonSided || ((ISidedInventory) inv).canInsertItem(i, this.item, side.ordinal())))
					{
						int l = Math.min(Math.min(this.item.stackSize, maxStack - dest.stackSize), filter);
						if (l > 0)
						{
							dest.stackSize += l;
							this.item.stackSize -= l;
							filter -= l;
							flag = true;
							if (this.item.stackSize <= 0)
							{
								this.item = null;
								break;
							}

							if (filter <= 0)
								break;
						}
					}
			}

			if (filter > 0 && this.item != null && empty != -1 && inv.isItemValidForSlot(empty, this.item) && (nonSided || ((ISidedInventory) inv).canInsertItem(empty, this.item, side.ordinal())))
			{
				if (filter < this.item.stackSize)
					inv.setInventorySlotContents(empty, this.item.splitStack(filter));
				else
				{
					inv.setInventorySlotContents(empty, this.item);
					this.item = null;
				}

				flag = true;
			}

			if (flag)
				inv.markDirty();
		}

		return true;
	}

	@Override
	public ItemStack getBuffer()
	{
		return this.item;
	}

	@Override
	public String getBufferType()
	{
		return "items";
	}

	@Override
	public void setBuffer(Object buffer)
	{
		if (buffer == null || buffer instanceof ItemStack)
			this.item = (ItemStack) buffer;

	}

	@Override
	public void readFromNBT(NBTTagCompound tags)
	{
		if (tags.hasKey("bufferItem"))
			this.item = ItemStack.loadItemStackFromNBT(tags.getCompoundTag("bufferItem"));
		else
			this.item = null;

	}

	@Override
	public void writeToNBT(NBTTagCompound tags)
	{
		if (this.item != null)
		{
			NBTTagCompound nbttagcompound1 = new NBTTagCompound();
			this.item.writeToNBT(nbttagcompound1);
			tags.setTag("bufferItem", nbttagcompound1);
		}

	}

	@Override
	public boolean isEmpty()
	{
		if (this.item == null)
			return true;
		if (this.item.stackSize == 0)
		{
			this.item = null;
			return true;
		}
		return false;
	}

	@Override
	public void setNode(INode node)
	{
		this.node = node;
	}

	@Override
	public INode getNode()
	{
		return this.node;
	}

	@Override
	public boolean transferTo(INodeBuffer receptor, int no)
	{
		if (this.item != null && this.item.stackSize != 0 && this.getBufferType().equals(receptor.getBufferType()))
		{
			ItemStack buffer = (ItemStack) receptor.getBuffer();
			ItemStack newbuffer;
			if (buffer == null)
			{
				newbuffer = this.item.copy();
				newbuffer.stackSize = 0;
			}
			else
				newbuffer = buffer.copy();

			if (receptor.getNode() instanceof IInventory && ((IInventory) receptor.getNode()).isItemValidForSlot(0, this.item))
				return false;

			if (XUHelper.canItemsStack(this.item, newbuffer))
			{
				int m = newbuffer.getMaxStackSize() - newbuffer.stackSize;
				if (no < m)
					m = no;

				if (this.item.stackSize < m)
					m = this.item.stackSize;

				if (m <= 0)
					return false;

				newbuffer.stackSize += m;
				receptor.setBuffer(newbuffer);
				receptor.markDirty();
				this.item.stackSize -= m;
				if (this.item.stackSize == 0)
					this.item = null;
			}

			return true;
		}
		return false;
	}

	@Override
	public Object recieve(Object a)
	{
		if (!(a instanceof ItemStack))
			return a;

		ItemStack i = (ItemStack) a;
		if (this.item == null)
		{
			this.item = i;
			return null;
		}

		if (XUHelper.canItemsStack(i, this.item))
		{
			int m = this.item.getMaxStackSize() - this.item.stackSize;
		}

		return i;
	}

	@Override
	public void markDirty()
	{
		this.node.bufferChanged();
	}

	@Override
	public boolean shouldSearch()
	{
		return !this.isEmpty();
	}
}
