package com.rwtema.extrautils.tileentity.transfernodes.pipes;

import com.rwtema.extrautils.tileentity.transfernodes.BlockTransferPipe;
import com.rwtema.extrautils.tileentity.transfernodes.TNHelper;
import com.rwtema.extrautils.tileentity.transfernodes.nodebuffer.INodeBuffer;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;

// TODO gamerforEA tiny optimizations
public class PipeCrossOver extends PipeBase
{
	public PipeCrossOver()
	{
		super("Crossover");
	}

	@Override
	public IIcon baseTexture()
	{
		return BlockTransferPipe.pipes_xover;
	}

	@Override
	public float baseSize()
	{
		return 0.1875F;
	}

	@Override
	public ArrayList<ForgeDirection> getOutputDirections(IBlockAccess world, int x, int y, int z, ForgeDirection dir, INodeBuffer buffer)
	{
		if (TNHelper.canOutput(world, x, y, z, dir) && TNHelper.canInput(world, x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ, dir.getOpposite()))
		{
			ArrayList<ForgeDirection> dirs = new ArrayList<>(1);
			dirs.add(dir);
			return dirs;
		}

		return new ArrayList<>();
	}

	@Override
	public boolean transferItems(IBlockAccess world, int x, int y, int z, ForgeDirection dir, INodeBuffer buffer)
	{
		IPipe pipe = TNHelper.getPipe(world, x, y, z);
		if (pipe == null)
			return true;

		boolean advance = true;

		if (pipe.shouldConnectToTile(world, x, y, z, dir) && !buffer.transfer(world.getTileEntity(x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ), dir.getOpposite(), pipe, x, y, z, dir))
			advance = false;

		return advance;
	}

	@Override
	public boolean canOutput(IBlockAccess world, int x, int y, int z, ForgeDirection dir)
	{
		if (dir == ForgeDirection.UNKNOWN)
			return false;

		ForgeDirection dirOpposite = dir.getOpposite();
		IPipe pipe = TNHelper.getPipe(world, x + dirOpposite.offsetX, y + dirOpposite.offsetY, z + dirOpposite.offsetZ);
		if (pipe == null)
			return false;

		return pipe.getPipeType().equals(this.getPipeType()) || pipe.canOutput(world, x + dirOpposite.offsetX, y + dirOpposite.offsetY, z + dirOpposite.offsetZ, dir);
	}

	@Override
	public boolean canInput(IBlockAccess world, int x, int y, int z, ForgeDirection dir)
	{
		if (dir == ForgeDirection.UNKNOWN)
			return false;

		ForgeDirection dirOpposite = dir.getOpposite();
		IPipe pipe = TNHelper.getPipe(world, x + dirOpposite.offsetX, y + dirOpposite.offsetY, z + dirOpposite.offsetZ);
		if (pipe == null)
			return super.shouldConnectToTile(world, x, y, z, dirOpposite);

		return pipe.getPipeType().equals(this.getPipeType()) || pipe.canInput(world, x + dirOpposite.offsetX, y + dirOpposite.offsetY, z + dirOpposite.offsetZ, dir);
	}

	@Override
	public boolean shouldConnectToTile(IBlockAccess world, int x, int y, int z, ForgeDirection dir)
	{
		ForgeDirection dirOpposite = dir.getOpposite();
		return TNHelper.canOutput(world, x + dirOpposite.offsetX, y + dirOpposite.offsetY, z + dirOpposite.offsetZ, dir) && TNHelper.isValidTileEntity(world, x, y, z, dir);
	}
}
