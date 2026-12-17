package com.rwtema.extrautils.tileentity.transfernodes.pipes;

import com.rwtema.extrautils.item.ItemNodeUpgrade;
import com.rwtema.extrautils.tileentity.transfernodes.BlockTransferPipe;
import com.rwtema.extrautils.tileentity.transfernodes.TNHelper;
import com.rwtema.extrautils.tileentity.transfernodes.nodebuffer.INodeBuffer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;

// TODO gamerforEA tiny optimizations
public class PipeFilter extends PipeBase
{
	public PipeFilter()
	{
		super("Filter");
	}

	@Override
	public ArrayList<ForgeDirection> getOutputDirections(IBlockAccess world, int x, int y, int z, ForgeDirection dir, INodeBuffer buffer)
	{
		IPipe pipe = TNHelper.getPipe(world, x, y, z);
		if (pipe == null)
			return new ArrayList<>();

		IInventory inv = pipe.getFilterInventory(world, x, y, z);
		if (inv == null)
			return super.getOutputDirections(world, x, y, z, dir, buffer);

		ArrayList<ForgeDirection> dirs = new ArrayList<>();

		/* TODO gamerforEA code replace, old code:
		for (ForgeDirection d : TNHelper.randomDirections())
		{
			if (d != dir.getOpposite() && TNHelper.canOutput(world, x, y, z, d) && TNHelper.canInput(world, x + d.offsetX, y + d.offsetY, z + d.offsetZ, d.getOpposite()))
			{
				ItemStack filter = inv.getStackInSlot(d.ordinal());
				if (filter != null && ItemNodeUpgrade.matchesFilterBuffer(buffer, filter))
					dirs.add(d);
			}
		}

		for (ForgeDirection d : TNHelper.randomDirections())
		{
			if (d != dir.getOpposite() && TNHelper.canOutput(world, x, y, z, d) && TNHelper.canInput(world, x + d.offsetX, y + d.offsetY, z + d.offsetZ, d.getOpposite()) && inv.getStackInSlot(d.ordinal()) == null)
				dirs.add(d);
		} */
		ArrayList<ForgeDirection> emptyDirs = new ArrayList<>();

		for (ForgeDirection d : TNHelper.randomDirections())
		{
			if (d != dir.getOpposite() && TNHelper.canOutput(world, x, y, z, d) && TNHelper.canInput(world, x + d.offsetX, y + d.offsetY, z + d.offsetZ, d.getOpposite()))
			{
				ItemStack filter = inv.getStackInSlot(d.ordinal());
				if (filter == null)
					emptyDirs.add(d);
				else if (ItemNodeUpgrade.matchesFilterBuffer(buffer, filter))
					dirs.add(d);
			}
		}

		if (!emptyDirs.isEmpty())
			dirs.addAll(emptyDirs);
		// TODO gamerforEA code end

		return dirs;
	}

	@Override
	public boolean transferItems(IBlockAccess world, int x, int y, int z, ForgeDirection dir, INodeBuffer buffer)
	{
		IPipe pipe = TNHelper.getPipe(world, x, y, z);
		if (pipe == null)
			return true;

		IInventory inv = pipe.getFilterInventory(world, x, y, z);
		if (inv == null)
			return super.transferItems(world, x, y, z, dir, buffer);

		boolean advance = true;

		for (ForgeDirection d : TNHelper.randomDirections())
		{
			if (d.getOpposite() != dir)
			{
				ItemStack filter = inv.getStackInSlot(d.ordinal());
				if (filter != null && pipe.shouldConnectToTile(world, x, y, z, d) && ItemNodeUpgrade.matchesFilterBuffer(buffer, filter) && !buffer.transfer(world.getTileEntity(x + d.offsetX, y + d.offsetY, z + d.offsetZ), d.getOpposite(), pipe, x, y, z, dir))
					advance = false;
			}
		}

		for (ForgeDirection d : TNHelper.randomDirections())
		{
			if (d.getOpposite() != dir)
			{
				ItemStack filter = inv.getStackInSlot(d.ordinal());
				if (filter == null && pipe.shouldConnectToTile(world, x, y, z, d) && !buffer.transfer(world.getTileEntity(x + d.offsetX, y + d.offsetY, z + d.offsetZ), d.getOpposite(), pipe, x, y, z, dir))
					advance = false;
			}
		}

		return advance;
	}

	@Override
	public IIcon pipeTexture(ForgeDirection dir, boolean blocked)
	{
		return dir.ordinal() == 6 ? BlockTransferPipe.pipes : BlockTransferPipe.pipes_diamond[dir.ordinal()];
	}

	@Override
	public IIcon invPipeTexture(ForgeDirection dir)
	{
		return this.pipeTexture(dir, false);
	}
}
