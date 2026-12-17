package com.rwtema.extrautils.tileentity.transfernodes.pipes;

import com.rwtema.extrautils.tileentity.transfernodes.BlockTransferPipe;
import com.rwtema.extrautils.tileentity.transfernodes.TNHelper;
import com.rwtema.extrautils.tileentity.transfernodes.nodebuffer.INodeBuffer;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

// TODO gamerforEA tiny optimizations
public class PipeCrossOver extends PipeBase
{
	private static final int MAX_CONNECTION_QUERY_DEPTH = 256;
	private static final ThreadLocal<Set<ConnectionQuery>> CONNECTION_QUERIES = new ThreadLocal<>();

	private static final class ConnectionQuery
	{
		private final IBlockAccess world;
		private final int x;
		private final int y;
		private final int z;
		private final ForgeDirection direction;
		private final boolean output;

		private ConnectionQuery(IBlockAccess world, int x, int y, int z, ForgeDirection direction, boolean output)
		{
			this.world = world;
			this.x = x;
			this.y = y;
			this.z = z;
			this.direction = direction;
			this.output = output;
		}

		@Override
		public boolean equals(Object object)
		{
			if (this == object)
				return true;
			if (!(object instanceof ConnectionQuery))
				return false;

			ConnectionQuery that = (ConnectionQuery) object;
			return this.world == that.world && this.x == that.x && this.y == that.y && this.z == that.z && this.direction == that.direction && this.output == that.output;
		}

		@Override
		public int hashCode()
		{
			int result = System.identityHashCode(this.world);
			result = 31 * result + this.x;
			result = 31 * result + this.y;
			result = 31 * result + this.z;
			result = 31 * result + this.direction.ordinal();
			return 31 * result + (this.output ? 1 : 0);
		}
	}

	private static Set<ConnectionQuery> startConnectionQuery(ConnectionQuery query)
	{
		Set<ConnectionQuery> queries = CONNECTION_QUERIES.get();
		if (queries == null)
		{
			queries = new HashSet<>();
			CONNECTION_QUERIES.set(queries);
		}
		if (queries.size() >= MAX_CONNECTION_QUERY_DEPTH || !queries.add(query))
			return null;
		return queries;
	}

	private static void finishConnectionQuery(ConnectionQuery query, Set<ConnectionQuery> queries)
	{
		queries.remove(query);
		if (queries.isEmpty())
			CONNECTION_QUERIES.remove();
	}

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

		ConnectionQuery query = new ConnectionQuery(world, x, y, z, dir, true);
		Set<ConnectionQuery> queries = startConnectionQuery(query);
		if (queries == null)
			return false;

		try
		{
			ForgeDirection dirOpposite = dir.getOpposite();
			IPipe pipe = TNHelper.getPipe(world, x + dirOpposite.offsetX, y + dirOpposite.offsetY, z + dirOpposite.offsetZ);
			if (pipe == null)
				return false;

			return pipe.getPipeType().equals(this.getPipeType()) || pipe.canOutput(world, x + dirOpposite.offsetX, y + dirOpposite.offsetY, z + dirOpposite.offsetZ, dir);
		}
		finally
		{
			finishConnectionQuery(query, queries);
		}
	}

	@Override
	public boolean canInput(IBlockAccess world, int x, int y, int z, ForgeDirection dir)
	{
		if (dir == ForgeDirection.UNKNOWN)
			return false;

		ConnectionQuery query = new ConnectionQuery(world, x, y, z, dir, false);
		Set<ConnectionQuery> queries = startConnectionQuery(query);
		if (queries == null)
			return false;

		try
		{
			ForgeDirection dirOpposite = dir.getOpposite();
			IPipe pipe = TNHelper.getPipe(world, x + dirOpposite.offsetX, y + dirOpposite.offsetY, z + dirOpposite.offsetZ);
			if (pipe == null)
				return super.shouldConnectToTile(world, x, y, z, dirOpposite);

			return pipe.getPipeType().equals(this.getPipeType()) || pipe.canInput(world, x + dirOpposite.offsetX, y + dirOpposite.offsetY, z + dirOpposite.offsetZ, dir);
		}
		finally
		{
			finishConnectionQuery(query, queries);
		}
	}

	@Override
	public boolean shouldConnectToTile(IBlockAccess world, int x, int y, int z, ForgeDirection dir)
	{
		ForgeDirection dirOpposite = dir.getOpposite();
		return TNHelper.canOutput(world, x + dirOpposite.offsetX, y + dirOpposite.offsetY, z + dirOpposite.offsetZ, dir) && TNHelper.isValidTileEntity(world, x, y, z, dir);
	}
}
