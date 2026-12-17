package com.rwtema.extrautils.tileentity.transfernodes;

import cofh.api.energy.*;
import com.gamerforea.extrautilities.EventConfig;
import com.rwtema.extrautils.ChunkPos;
import com.rwtema.extrautils.block.Box;
import com.rwtema.extrautils.block.BoxModel;
import com.rwtema.extrautils.modintegration.IC2EnergyHandler;
import com.rwtema.extrautils.tileentity.transfernodes.nodebuffer.EnergyBuffer;
import com.rwtema.extrautils.tileentity.transfernodes.nodebuffer.INode;
import com.rwtema.extrautils.tileentity.transfernodes.nodebuffer.INodeBuffer;
import com.rwtema.extrautils.tileentity.transfernodes.nodebuffer.INodeEnergy;
import com.rwtema.extrautils.tileentity.transfernodes.pipes.IPipe;
import cpw.mods.fml.common.Loader;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TileEntityTransferNodeEnergy extends TileEntityTransferNode implements INodeEnergy, IEnergyHandler
{
	public static final int RF_PER_MJ = 10;
	public static final int RF_PER_EU = 4;
	public static final double RFtoBC = 0.1D;
	public static final double BCtoRF = 10.0D;
	public EnergyStorage powerHandler;
	public IC2EnergyHandler powerHandlerIC2;
	public int powerInserted;
	public boolean lastStep;
	public List<ChunkPos> searchLocations;
	public List<TileEntityTransferNodeEnergy.EnergyPosition> clientele;
	public List<TileEntityTransferNodeEnergy.EnergyPosition> clientele_temp;
	public Object battery;
	private int search_i;

	public TileEntityTransferNodeEnergy()
	{
		this("Energy", new EnergyBuffer());
	}

	public TileEntityTransferNodeEnergy(String s, INodeBuffer buffer)
	{
		super(s, buffer);
		this.powerHandler = new EnergyStorage(10000);
		this.powerHandlerIC2 = null;
		this.powerInserted = 0;
		this.lastStep = false;
		this.searchLocations = new ArrayList<>();
		this.clientele = new ArrayList<>();
		this.clientele_temp = new ArrayList<>();
		this.battery = null;
		this.pr = 1.0F;
		this.pg = 0.7F;
		this.pb = 0.0F;
		if (Loader.isModLoaded("IC2"))
			this.powerHandlerIC2 = new IC2EnergyHandler(this, 512, 1);

	}

	public static double RFtoBC(int RF)
	{
		return (double) RF * 0.1D;
	}

	public static int toRF2(double BC)
	{
		return (int) Math.floor(BC * 10.0D);
	}

	public static int toRF3(double BC)
	{
		return (int) Math.round(BC * 10.0D);
	}

	public static int BCtoRF(double BC)
	{
		return (int) Math.floor(BC * 10.0D);
	}

	public static double toIC2(int k)
	{
		// TODO gamerforEA code replace, old code:
		// return (double) k / 4.0D;
		return k * EventConfig.toIC2Multiplier;
		// TODO gamerforEA code end
	}

	public static int fromIC2(double t)
	{
		// TODO gamerforEA code replace, old code:
		// return (int) Math.floor(t * 4.0D);
		return MathHelper.floor_double(t * EventConfig.fromIC2Multiplier);
		// TODO gamerforEA code end
	}

	public int numMachines()
	{
		return this.clientele.size();
	}

	@Override
	public void readFromNBT(NBTTagCompound tag)
	{
		super.readFromNBT(tag);
		this.clientele.clear();

		for (int i = 0; tag.hasKey("cx" + i); ++i)
		{
			this.clientele.add(new TileEntityTransferNodeEnergy.EnergyPosition(tag.getInteger("cx" + i), tag.getInteger("cy" + i), tag.getInteger("cz" + i), tag.getByte("cs" + i), tag.getBoolean("ce")));
			this.clientele_temp.add(new TileEntityTransferNodeEnergy.EnergyPosition(tag.getInteger("cx" + i), tag.getInteger("cy" + i), tag.getInteger("cz" + i), tag.getByte("cs" + i), tag.getBoolean("ce")));
		}

		this.powerHandler.readFromNBT(tag);
		if (this.powerHandlerIC2 != null)
			this.powerHandlerIC2.readFromNBT(tag);

	}

	@Override
	public void writeToNBT(NBTTagCompound tag)
	{
		super.writeToNBT(tag);

		for (int i = 0; i < this.clientele.size(); ++i)
		{
			tag.setInteger("cx" + i, this.clientele.get(i).x);
			tag.setInteger("cy" + i, this.clientele.get(i).y);
			tag.setInteger("cz" + i, this.clientele.get(i).z);
			tag.setByte("cs" + i, this.clientele.get(i).side);
			tag.setBoolean("ce", this.clientele.get(i).extract);
		}

		this.powerHandler.writeToNBT(tag);
		if (this.powerHandlerIC2 != null)
		{
			NBTTagCompound nbttagcompound1 = new NBTTagCompound();
			this.powerHandlerIC2.writeToNBT(nbttagcompound1);
			tag.setTag("buffer", nbttagcompound1);
		}

	}

	@Override
	public boolean checkRedstone()
	{
		return false;
	}

	@Override
	public void processBuffer()
	{
		if (this.powerHandlerIC2 != null)
		{
			this.powerHandlerIC2.updateEntity();
			this.powerHandlerIC2.useEnergy(toIC2(this.powerHandler.receiveEnergy(fromIC2(this.powerHandlerIC2.getEnergyStored()), false)));
		}

		if (this.powerHandler.getEnergyStored() > 0)
			for (int i = 0; i < this.upgrades.getSizeInventory(); ++i)
			{
				ItemStack itemstack = this.upgrades.getStackInSlot(i);
				if (itemstack != null && itemstack.getItem() instanceof IEnergyContainerItem)
				{
					int a = ((IEnergyContainerItem) itemstack.getItem()).receiveEnergy(itemstack, this.powerHandler.extractEnergy(10000, true), false);
					this.powerHandler.extractEnergy(a, false);
					if (a > 0)
						this.markDirty();
				}
			}

		if (this.upgradeNo(4) > 0)
			this.powerHandler.setEnergyStored(6400000);

		if (this.coolDown > 0)
			this.coolDown -= this.stepCoolDown;

		while (this.coolDown <= 0)
		{
			this.coolDown += baseMaxCoolDown;
			this.findMachines();
		}

		this.sendEnergy();
	}

	@Override
	public void onChunkUnload()
	{
		if (this.powerHandlerIC2 != null)
			this.powerHandlerIC2.onChunkUnload();

		super.onChunkUnload();
	}

	@Override
	public void invalidate()
	{
		if (this.powerHandlerIC2 != null)
			this.powerHandlerIC2.invalidate();

		super.invalidate();
	}

	private void sendEnergy()
	{
		if (!this.clientele.isEmpty())
		{
			Collections.shuffle(this.clientele);
			List<TileEntityTransferNodeEnergy.EnergyPosition> repeat = new ArrayList<>();
			int m1 = this.powerHandler.getEnergyStored() / this.clientele.size();

			for (TileEntityTransferNodeEnergy.EnergyPosition client : this.clientele)
			{
				int x = this.xCoord + client.x;
				int y = this.yCoord + client.y;
				int z = this.zCoord + client.z;
				TileEntity tile = this.worldObj.getTileEntity(x, y, z);
				ForgeDirection from = ForgeDirection.getOrientation(client.side);
				if (client.extract)
				{
					if (tile instanceof IEnergyProvider && ((IEnergyProvider) tile).canConnectEnergy(from))
					{
						int a = this.powerHandler.receiveEnergy(((IEnergyProvider) tile).extractEnergy(from, this.powerHandler.getMaxEnergyStored(), true), true);
						if (a > 0)
							this.powerHandler.receiveEnergy(((IEnergyProvider) tile).extractEnergy(from, a, false), false);
					}
				}
				else if (this.powerHandler.getEnergyStored() > 0 && tile instanceof IEnergyReceiver && ((IEnergyReceiver) tile).canConnectEnergy(from))
				{
					IEnergyReceiver machine = (IEnergyReceiver) tile;
					int a = machine.receiveEnergy(from, this.powerHandler.getEnergyStored(), true);
					if (a > m1)
					{
						if (m1 >= 1)
						{
							a = machine.receiveEnergy(from, this.powerHandler.extractEnergy(m1, true), false);
							this.powerHandler.extractEnergy(a, false);
						}

						repeat.add(client);
					}
					else if (a > 0)
					{
						a = machine.receiveEnergy(from, this.powerHandler.extractEnergy(a, true), false);
						this.powerHandler.extractEnergy(a, false);
					}
				}
			}

			if (this.powerHandler.getEnergyStored() > 0)
				for (EnergyPosition aRepeat : repeat)
				{
					int x = this.xCoord + aRepeat.x;
					int y = this.yCoord + aRepeat.y;
					int z = this.zCoord + aRepeat.z;
					TileEntity tile = this.worldObj.getTileEntity(x, y, z);
					ForgeDirection from = ForgeDirection.getOrientation(aRepeat.side);
					if (tile instanceof IEnergyReceiver)
					{
						IEnergyReceiver machine = (IEnergyReceiver) tile;
						int e = machine.receiveEnergy(from, this.powerHandler.getEnergyStored(), true);
						if (e > 0)
						{
							int a = machine.receiveEnergy(from, this.powerHandler.extractEnergy(e, true), false);
							this.powerHandler.extractEnergy(a, false);
						}
					}
				}
		}

	}

	public int hashCode()
	{
		return this.xCoord * 8976890 + this.yCoord * 981131 + this.zCoord;
	}

	private void findMachines()
	{
		++this.search_i;
		if (this.searchLocations.isEmpty() || this.search_i >= this.searchLocations.size())
		{
			this.clientele.clear();
			this.clientele.addAll(this.clientele_temp);
			this.clientele_temp.clear();
			this.search_i = 0;
			this.searchLocations.clear();
			this.searchLocations.add(new ChunkPos(0, 0, 0));
		}

		this.pipe_x = this.searchLocations.get(this.search_i).x;
		this.pipe_y = this.searchLocations.get(this.search_i).y;
		this.pipe_z = this.searchLocations.get(this.search_i).z;
		int x = this.pipe_x + this.xCoord;
		int y = this.pipe_y + this.yCoord;
		int z = this.pipe_z + this.zCoord;
		this.sendParticleUpdate();
		IPipe pipeBlock = TNHelper.getPipe(this.worldObj, this.xCoord + this.pipe_x, this.yCoord + this.pipe_y, this.zCoord + this.pipe_z);
		if (pipeBlock != null)
			for (int i = 0; i < 6; ++i)
			{
				/* TODO gamerforEA code replace, old code:
				if (pipeBlock.shouldConnectToTile(this.worldObj, x, y, z, ForgeDirection.getOrientation(i)) || pipeBlock instanceof INode && ((INode) pipeBlock).getNodeDir() == ForgeDirection.getOrientation(i))
				{
					TileEntity tile = this.worldObj.getTileEntity(x + Facing.offsetsXForSide[i], y + Facing.offsetsYForSide[i], z + Facing.offsetsZForSide[i]);
					if (TNHelper.isEnergy(tile, ForgeDirection.getOrientation(i).getOpposite()))
					{
						EnergyPosition pos = new EnergyPosition(this.pipe_x + Facing.offsetsXForSide[i], this.pipe_y + Facing.offsetsYForSide[i], this.pipe_z + Facing.offsetsZForSide[i], (byte) Facing.oppositeSide[i], "Energy_Extract".equals(pipeBlock.getPipeType()));
						if (!this.clientele_temp.contains(pos))
							this.clientele_temp.add(pos);
						if (!this.clientele.contains(pos))
							this.clientele.add(pos);
					}
				}
				else if (TNHelper.doesPipeConnect(this.worldObj, x, y, z, ForgeDirection.getOrientation(i)))
					if (!this.searchLocations.contains(new ChunkPos(this.pipe_x + Facing.offsetsXForSide[i], this.pipe_y + Facing.offsetsYForSide[i], this.pipe_z + Facing.offsetsZForSide[i])))
						this.searchLocations.add(new ChunkPos(this.pipe_x + Facing.offsetsXForSide[i], this.pipe_y + Facing.offsetsYForSide[i], this.pipe_z + Facing.offsetsZForSide[i])); */
				ForgeDirection dir = ForgeDirection.getOrientation(i);
				if (pipeBlock.shouldConnectToTile(this.worldObj, x, y, z, dir) || pipeBlock instanceof INode && ((INode) pipeBlock).getNodeDir() == dir)
				{
					TileEntity tile = this.worldObj.getTileEntity(x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ);
					ForgeDirection dirOpposite = dir.getOpposite();
					if (TNHelper.isEnergy(tile, dirOpposite))
					{
						EnergyPosition pos = new EnergyPosition(this.pipe_x + dir.offsetX, this.pipe_y + dir.offsetY, this.pipe_z + dir.offsetZ, (byte) dirOpposite.ordinal(), "Energy_Extract".equals(pipeBlock.getPipeType()));
						if (!this.clientele_temp.contains(pos))
							this.clientele_temp.add(pos);
						if (!this.clientele.contains(pos))
							this.clientele.add(pos);
					}
				}
				else if (TNHelper.doesPipeConnect(this.worldObj, x, y, z, dir))
				{
					ChunkPos pos = new ChunkPos(this.pipe_x + dir.offsetX, this.pipe_y + dir.offsetY, this.pipe_z + dir.offsetZ);
					if (!this.searchLocations.contains(pos))
						this.searchLocations.add(pos);
				}
				// TODO gamerforEA code end
			}

	}

	@Override
	public ForgeDirection getNodeDir()
	{
		return ForgeDirection.UNKNOWN;
	}

	@Override
	public void resetSearch()
	{
		this.powerInserted = 0;
		super.resetSearch();
	}

	@Override
	public TileEntityTransferNodeEnergy getNode()
	{
		return this;
	}

	@Override
	public BoxModel getModel(ForgeDirection dir)
	{
		BoxModel boxes = new BoxModel();
		boxes.add(new Box(0.1875F, 0.3125F, 0.3125F, 0.8125F, 0.6875F, 0.6875F));
		boxes.add(new Box(0.3125F, 0.1875F, 0.3125F, 0.6875F, 0.8125F, 0.6875F));
		boxes.add(new Box(0.3125F, 0.3125F, 0.1875F, 0.6875F, 0.6875F, 0.8125F));
		boxes.add(new Box(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F));
		return boxes;
	}

	@Override
	public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate)
	{
		return this.powerHandler.receiveEnergy(maxReceive, simulate);
	}

	@Override
	public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate)
	{
		return 0;
	}

	@Override
	public boolean canConnectEnergy(ForgeDirection from)
	{
		return true;
	}

	@Override
	public int getEnergyStored(ForgeDirection from)
	{
		return this.powerHandler.getEnergyStored();
	}

	@Override
	public int getMaxEnergyStored(ForgeDirection from)
	{
		return this.powerHandler.getMaxEnergyStored();
	}

	public static class EnergyPosition extends ChunkPos
	{
		public byte side = 7;
		public boolean extract = false;

		public EnergyPosition(int par1, int par2, int par3, byte par4, boolean extract)
		{
			super(par1, par2, par3);
			this.side = par4;
			this.extract = extract;
		}

		public boolean equals(Object o)
		{
			if (this == o)
				return true;
			if (o != null && this.getClass() == o.getClass())
			{
				if (!super.equals(o))
					return false;
				EnergyPosition that = (EnergyPosition) o;
				return this.extract == that.extract && this.side == that.side;
			}
			return false;
		}

		public int hashCode()
		{
			int result = super.hashCode();
			result = 31 * result + this.side;
			result = 31 * result + (this.extract ? 1 : 0);
			return result;
		}
	}
}
