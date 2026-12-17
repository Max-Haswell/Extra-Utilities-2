package com.rwtema.extrautils.tileentity.transfernodes;

import cofh.api.energy.IEnergyConnection;
import com.rwtema.extrautils.helper.XURandom;
import com.rwtema.extrautils.tileentity.transfernodes.pipes.IPipe;
import com.rwtema.extrautils.tileentity.transfernodes.pipes.IPipeBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.inventory.InventoryLargeChest;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import java.util.*;

public class TNHelper
{
	public static Random rand = XURandom.getInstance();
	public static Set<Block> pipeBlocks = new HashSet<>();
	public static List<ForgeDirection> directions = new ArrayList<>();

	public static IInventory getInventory(TileEntity tile)
	{
		if (tile instanceof IInventory)
		{
			if (tile instanceof TileEntityChest)
			{
				World world = tile.getWorldObj();
				int x = tile.xCoord;
				int y = tile.yCoord;
				int z = tile.zCoord;
				Block blockID = world.getBlock(x, y, z);
				if (!world.isAirBlock(x, y, z) && blockID instanceof BlockChest)
				{
					if (world.getBlock(x - 1, y, z) == blockID)
						return new InventoryLargeChest("container.chestDouble", (TileEntityChest) world.getTileEntity(x - 1, y, z), (IInventory) tile);

					if (world.getBlock(x + 1, y, z) == blockID)
						return new InventoryLargeChest("container.chestDouble", (IInventory) tile, (TileEntityChest) world.getTileEntity(x + 1, y, z));

					if (world.getBlock(x, y, z - 1) == blockID)
						return new InventoryLargeChest("container.chestDouble", (TileEntityChest) world.getTileEntity(x, y, z - 1), (IInventory) tile);

					if (world.getBlock(x, y, z + 1) == blockID)
						return new InventoryLargeChest("container.chestDouble", (IInventory) tile, (TileEntityChest) world.getTileEntity(x, y, z + 1));
				}
			}

			return (IInventory) tile;
		}
		return null;
	}

	public static boolean isValidTileEntity(IBlockAccess world, int x, int y, int z, ForgeDirection dir)
	{
		int xx = x + dir.offsetX;
		int yy = y + dir.offsetY;
		int zz = z + dir.offsetZ;

		// TODO gamerforEA code replace, old code:
		// return getPipe(world, xx, yy, zz) == null && isValidTileEntity(world.getTileEntity(xx, yy, zz), dir.getOpposite().ordinal());
		TileEntity tile = world.getTileEntity(xx, yy, zz);
		return getPipe(world, xx, yy, zz, tile) == null && isValidTileEntity(tile, dir.getOpposite().ordinal());
		// TODO gamerforEA code end
	}

	public static boolean isValidTileEntity(TileEntity inv, int side)
	{
		if (inv == null)
			return false;

		String classname = inv.getClass().toString();
		if (classname.contains("thermalexpansion") && classname.contains("conduit"))
			return false;

		ForgeDirection forgeSide = ForgeDirection.getOrientation(side);

		if (inv instanceof IFluidHandler)
		{
			FluidTankInfo[] t = ((IFluidHandler) inv).getTankInfo(forgeSide);
			if (t != null && t.length != 0)
				return true;
		}

		if (inv instanceof IInventory && ((IInventory) inv).getSizeInventory() > 0)
		{
			if (!(inv instanceof ISidedInventory))
				return true;

			int[] t = ((ISidedInventory) inv).getAccessibleSlotsFromSide(side);
			if (t != null && t.length != 0)
				return true;
		}

		return isRFEnergy(inv, forgeSide);
	}

	public static boolean isRFEnergy(TileEntity inv, ForgeDirection forgeSide)
	{
		return inv instanceof IEnergyConnection && ((IEnergyConnection) inv).canConnectEnergy(forgeSide);
	}

	public static boolean isEnergy(TileEntity inv, ForgeDirection forgeSide)
	{
		return isRFEnergy(inv, forgeSide);
	}

	public static void initBlocks()
	{
		for (Object aBlockRegistry : Block.blockRegistry)
		{
			Block i = (Block) aBlockRegistry;
			if (i instanceof IPipe || i instanceof IPipeBlock)
				pipeBlocks.add(i);
		}

	}

	public static IPipe getPipe(IBlockAccess world, int x, int y, int z)
	{
		if (world == null)
			return null;

		if (y >= 0 && y < 256)
		{
			/* TODO gamerforEA code replace, old code:
			TileEntity tile = world.getTileEntity(x, y, z);
			if (tile != null)
			{
				if (tile instanceof IPipe)
					return (IPipe) tile;

				if (tile instanceof IPipeBlock)
					return ((IPipeBlock) tile).getPipe(world.getBlockMetadata(x, y, z));
			}

			Block id = world.getBlock(x, y, z);
			if (!id.isAir(world, x, y, z) && pipeBlocks.contains(id))
			{
				if (id instanceof IPipe)
					return (IPipe) id;

				if (id instanceof IPipeBlock)
					return ((IPipeBlock) id).getPipe(world.getBlockMetadata(x, y, z));
			}

			return null; */
			return getPipe(world, x, y, z, world.getTileEntity(x, y, z));
			// TODO gamerforEA code end
		}

		return null;
	}

	// TODO gamerforEA code start
	public static IPipe getPipe(IBlockAccess world, int x, int y, int z, TileEntity tile)
	{
		if (world == null)
			return null;

		if (y >= 0 && y < 256)
		{
			if (tile != null)
			{
				if (tile instanceof IPipe)
					return (IPipe) tile;

				if (tile instanceof IPipeBlock)
					return ((IPipeBlock) tile).getPipe(world.getBlockMetadata(x, y, z));
			}

			Block id = world.getBlock(x, y, z);
			if (!id.isAir(world, x, y, z) && pipeBlocks.contains(id))
			{
				if (id instanceof IPipe)
					return (IPipe) id;

				if (id instanceof IPipeBlock)
					return ((IPipeBlock) id).getPipe(world.getBlockMetadata(x, y, z));
			}

			return null;
		}

		return null;
	}
	// TODO gamerforEA code end

	public static boolean canInput(IBlockAccess world, int x, int y, int z, ForgeDirection dir)
	{
		IPipe pipe = getPipe(world, x, y, z);
		return pipe != null && pipe.canInput(world, x, y, z, dir);
	}

	public static boolean canOutput(IBlockAccess world, int x, int y, int z, ForgeDirection dir)
	{
		IPipe pipe = getPipe(world, x, y, z);
		return pipe != null && pipe.canOutput(world, x, y, z, dir);
	}

	public static boolean doesPipeConnect(IBlockAccess world, int x, int y, int z, ForgeDirection dir)
	{
		// TODO gamerforEA code replace, old code:
		// return canOutput(world, x, y, z, dir) && canInput(world, x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ, dir.getOpposite()) || canInput(world, x, y, z, dir) && canOutput(world, x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ, dir.getOpposite());
		IPipe pipe = getPipe(world, x, y, z);
		if (pipe == null)
			return false;
		return pipe.canOutput(world, x, y, z, dir) && canInput(world, x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ, dir.getOpposite()) || pipe.canInput(world, x, y, z, dir) && canOutput(world, x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ, dir.getOpposite());
		// TODO gamerforEA code end
	}

	public static ForgeDirection[] randomDirections()
	{
		/* TODO gamerforEA code replace, old code:
		Collections.shuffle(directions, rand);
		return directions.toArray(new ForgeDirection[0]); */
		ForgeDirection[] directions = ForgeDirection.VALID_DIRECTIONS.clone();
		shuffle(directions, rand);
		return directions;
		// TODO gamerforEA code end
	}

	// TODO gamerforEA code start
	private static <T> void shuffle(T[] array, Random random)
	{
		for (int i = array.length; i > 1; i--)
		{
			swap(array, i - 1, random.nextInt(i));
		}
	}

	private static <T> void swap(T[] array, int i, int j)
	{
		T temp = array[i];
		array[i] = array[j];
		array[j] = temp;
	}
	// TODO gamerforEA code end

	static
	{
		for (int i = 0; i < 6; ++i)
		{
			directions.add(ForgeDirection.getOrientation(i));
		}
	}
}
