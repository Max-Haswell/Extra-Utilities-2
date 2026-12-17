package com.rwtema.extrautils.tileentity.generators;

import cofh.api.energy.EnergyStorage;
import cofh.api.energy.IEnergyHandler;
import cofh.api.energy.IEnergyReceiver;
import com.rwtema.extrautils.sounds.ISoundTile;
import com.rwtema.extrautils.sounds.Sounds;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;

import java.util.Random;

public class TileEntityGenerator extends TileEntity implements IEnergyHandler, ISoundTile
{
	public static final int capacity = 100000;
	public EnergyStorage storage = new EnergyStorage(100000);
	public byte rotation = 0;
	public double coolDown = 0.0D;
	int c = -1;
	public boolean initPower = true;
	public boolean playSound = false;
	private int multiplier = -1;
	private double divisor = -1.0D;
	public static ResourceLocation hum = new ResourceLocation("extrautils", "ambient.hum");
	private boolean shouldInit = true;

	public EnergyStorage getStorage()
	{
		if (this.initPower && this.worldObj != null && !this.worldObj.isRemote && this.worldObj.blockExists(this.x(), this.y(), this.z()))
		{
			this.initPower = false;
			this.storage.setCapacity(100000 * this.getMultiplier());
			this.storage.setMaxTransfer(100000 * this.getMultiplier());
		}

		return this.storage;
	}

	public int getMultiplier()
	{
		if (this.multiplier == -1)
		{
			Block b = this.getBlockType();
			if (b instanceof BlockGenerator)
				this.multiplier = ((BlockGenerator) b).numGenerators;
			else
				this.multiplier = 1;
		}

		return this.multiplier;
	}

	@Override
	public void invalidate()
	{
		super.invalidate();
	}

	public double getDivisor()
	{
		if (this.divisor == -1.0D)
			this.divisor = 1.0D / (double) this.getMultiplier();

		return this.divisor;
	}

	public static int getFurnaceBurnTime(ItemStack item)
	{
		return item == null ? 0 : item.getItem() == Items.lava_bucket ? 0 : TileEntityFurnace.getItemBurnTime(item);
	}

	@Override
	public TileEntity getTile()
	{
		return this;
	}

	@Override
	public ResourceLocation getSound()
	{
		return hum;
	}

	@Override
	public boolean shouldSoundPlay()
	{
		return this.playSound;
	}

	public static String getCoolDownString(double time)
	{
		String s = String.format("%.1f", Double.valueOf(time % 60.0D)) + "s";
		int t = (int) time / 60;
		if (t == 0)
			return s;
		else
		{
			s = t % 60 + "m " + s;
			t = t / 60;
			if (t == 0)
				return s;
			else
			{
				s = t % 24 + "h " + s;
				t = t / 24;
				if (t == 0)
					return s;
				else
				{
					s = t + "d " + s;
					return s;
				}
			}
		}
	}

	public int x()
	{
		return this.xCoord;
	}

	public int y()
	{
		return this.yCoord;
	}

	public int z()
	{
		return this.zCoord;
	}

	public boolean isPowered()
	{
		return this.worldObj.isBlockIndirectlyGettingPowered(this.x(), this.y(), this.z());
	}

	public String getBlurb(double coolDown, double energy)
	{
		return coolDown == 0.0D ? "" : "PowerLevel:\n" + String.format("%.1f", Double.valueOf(energy)) + "\nTime Remaining:\n" + getCoolDownString(coolDown);
	}

	public double stepCoolDown()
	{
		return 1.0D;
	}

	public int getCompLevel()
	{
		if (this.c == -1)
			this.c = this.getStorage().getEnergyStored() * 15 / this.getStorage().getMaxEnergyStored();

		return this.c;
	}

	public void checkCompLevel()
	{
		if (this.getCompLevel() != this.getStorage().getEnergyStored() * 15 / this.getStorage().getMaxEnergyStored())
		{
			this.c = this.getStorage().getEnergyStored() * 15 / this.getStorage().getMaxEnergyStored();
			this.worldObj.notifyBlocksOfNeighborChange(this.x(), this.y(), this.z(), this.getBlockType());
		}

	}

	public boolean shouldProcess()
	{
		return false;
	}

	@Override
	public void updateEntity()
	{
		if (this.worldObj.isRemote)
		{
			if (this.shouldInit)
			{
				this.shouldInit = false;
				Sounds.addGenerator(this);
			}

		}
		else
		{
			if (this.coolDown > 0.0D)
				if (this.coolDown > 1.0D)
				{
					this.getStorage().receiveEnergy((int) Math.floor(this.genLevel() * (double) this.getMultiplier()), false);
					this.coolDown -= this.stepCoolDown();
				}
				else
				{
					this.getStorage().receiveEnergy((int) Math.floor(this.coolDown * this.genLevel() * (double) this.getMultiplier()), false);
					this.coolDown = 0.0D;
				}
			else
				this.coolDown = 0.0D;

			this.doSpecial();
			if (this.shouldProcess() && (this.getStorage().getEnergyStored() == 0 || (double) this.getStorage().getEnergyStored() < Math.min((double) (this.getStorage().getMaxEnergyStored() - 1000), (double) this.getStorage().getMaxEnergyStored() - (double) this.getMultiplier() * this.genLevel())))
				this.processInput();

			if (this.coolDown > 0.0D != this.playSound)
			{
				this.worldObj.markBlockForUpdate(this.x(), this.y(), this.z());
				this.playSound = this.coolDown > 0.0D;
			}

			if (this.shouldTransmit() && this.getStorage().getEnergyStored() > 0)
				this.transmitEnergy();

			this.checkCompLevel();
		}
	}

	public void doSpecial()
	{
	}

	@SideOnly(Side.CLIENT)
	public void doRandomDisplayTickR(Random random)
	{
	}

	private void transmitEnergy()
	{
		for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS)
		{
			int xx = this.x() + side.offsetX;
			int yy = this.y() + side.offsetY;
			int zz = this.z() + side.offsetZ;

			// TODO gamerforEA code replace, old code:
			// TileEntity tile = this.worldObj.getTileEntity(xx, yy, zz);
			TileEntity tile = this.worldObj.blockExists(xx, yy, zz) ? this.worldObj.getTileEntity(xx, yy, zz) : null;
			// TODO gamerforEA code end

			if (!(tile instanceof TileEntityGenerator) && tile instanceof IEnergyReceiver)
				this.getStorage().extractEnergy(((IEnergyReceiver) tile).receiveEnergy(side.getOpposite(), this.getStorage().extractEnergy(this.transferLimit() * this.getMultiplier(), true), false), false);
		}

	}

	public int transferLimit()
	{
		return this.getStorage().getMaxEnergyStored();
	}

	public boolean shouldTransmit()
	{
		return true;
	}

	public int getMaxCoolDown()
	{
		return 200;
	}

	public double getNerfVisor()
	{
		return this.getMultiplier() == 1 ? 1.0D : this.getMultiplier() <= 8 ? 1.0D : 1.0D;
	}

	public final boolean addCoolDown(double coolDown, boolean simulate)
	{
		if (!simulate)
			this.coolDown += coolDown * this.getDivisor() * this.getNerfVisor();

		return true;
	}

	public boolean processInput()
	{
		return false;
	}

	public double genLevel()
	{
		return 0.0D;
	}

	public FluidTank[] getTanks()
	{
		return new FluidTank[0];
	}

	public InventoryGeneric getInventory()
	{
		return null;
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		super.readFromNBT(nbt);
		int energy = nbt.getInteger("Energy");
		if (energy > this.storage.getMaxEnergyStored())
		{
			this.storage.setCapacity(energy);
			this.initPower = true;
		}

		this.storage.setEnergyStored(energy);
		if (this.getInventory() != null)
			this.getInventory().readFromNBT(nbt);

		/* TODO gamerforEA code replace, old code:
		if (this.getTanks() != null)
			for (int i = 0; i < this.getTanks().length; ++i)
			{
				this.getTanks()[i].readFromNBT(nbt.getCompoundTag("Tank_" + i));
			} */
		FluidTank[] tanks = this.getTanks();
		if (tanks != null)
			for (int i = 0; i < tanks.length; ++i)
			{
				tanks[i].readFromNBT(nbt.getCompoundTag("Tank_" + i));
			}
		// TODO gamerforEA code end

		this.rotation = (byte) nbt.getInteger("rotation");
		this.coolDown = nbt.getDouble("coolDown");
		this.playSound = this.coolDown > 0.0D;
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt)
	{
		this.getStorage().writeToNBT(nbt);
		if (this.getInventory() != null)
			this.getInventory().writeToNBT(nbt);

		/* TODO gamerforEA code replace, old code:
		if (this.getTanks() != null)
			for (int i = 0; i < this.getTanks().length; ++i)
			{
				NBTTagCompound t = new NBTTagCompound();
				this.getTanks()[i].writeToNBT(t);
				nbt.setTag("Tank_" + i, t);
			} */
		FluidTank[] tanks = this.getTanks();
		if (tanks != null)
			for (int i = 0; i < tanks.length; ++i)
			{
				NBTTagCompound t = new NBTTagCompound();
				tanks[i].writeToNBT(t);
				nbt.setTag("Tank_" + i, t);
			}
		// TODO gamerforEA code end

		nbt.setInteger("rotation", this.rotation);
		nbt.setDouble("coolDown", this.coolDown);
		super.writeToNBT(nbt);
		NBTTagCompound backup = new NBTTagCompound();
		super.writeToNBT(backup);
		nbt.setTag("backup", backup);
	}

	@Override
	public Packet getDescriptionPacket()
	{
		NBTTagCompound t = new NBTTagCompound();
		t.setByte("d", this.rotation);
		t.setBoolean("s", this.coolDown > 0.0D);
		this.playSound = this.coolDown > 0.0D;
		return new S35PacketUpdateTileEntity(this.x(), this.y(), this.z(), 4, t);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt)
	{
		if (this.worldObj.isRemote)
		{
			NBTTagCompound tags = pkt.func_148857_g();
			if (tags.hasKey("d"))
			{
				if (tags.getByte("d") != this.rotation)
					this.worldObj.markBlockForUpdate(this.x(), this.y(), this.z());

				this.rotation = tags.getByte("d");
			}

			if (tags.hasKey("s"))
			{
				this.playSound = tags.getBoolean("s");
				Sounds.refresh();
			}

		}
	}

	@Override
	public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate)
	{
		return 0;
	}

	@Override
	public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate)
	{
		return this.shouldTransmit() ? this.getStorage().extractEnergy(Math.min(this.transferLimit() * this.getMultiplier(), maxExtract), simulate) : 0;
	}

	@Override
	public boolean canConnectEnergy(ForgeDirection from)
	{
		return true;
	}

	@Override
	public int getEnergyStored(ForgeDirection from)
	{
		return this.getStorage().getEnergyStored();
	}

	@Override
	public int getMaxEnergyStored(ForgeDirection from)
	{
		return this.getStorage().getMaxEnergyStored();
	}

	public int fill(ForgeDirection from, FluidStack resource, boolean doFill)
	{
		int c = 0;

		for (FluidTank tank : this.getTanks())
		{
			c += tank.fill(resource, doFill);
		}

		return c;
	}

	public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain)
	{
		return null;
	}

	public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain)
	{
		return null;
	}

	public boolean canFill(ForgeDirection from, Fluid fluid)
	{
		return true;
	}

	public boolean canDrain(ForgeDirection from, Fluid fluid)
	{
		return false;
	}

	public FluidTankInfo[] getTankInfo(ForgeDirection from)
	{
		/* TODO gamerforEA code replace, old code:
		FluidTankInfo[] info = new FluidTankInfo[this.getTanks().length];

		for (int i = 0; i < this.getTanks().length; ++i)
		{
			info[i] = this.getTanks()[i].getInfo();
		} */
		FluidTank[] tanks = this.getTanks();
		FluidTankInfo[] info = new FluidTankInfo[tanks.length];

		for (int i = 0; i < tanks.length; ++i)
		{
			info[i] = tanks[i].getInfo();
		}
		// TODO gamerforEA code end

		return info;
	}

	public boolean canExtractItem(int i, ItemStack itemstack, int j)
	{
		return true;
	}

	public void readInvFromTags(NBTTagCompound tags)
	{
		if (tags.hasKey("Energy"))
			this.getStorage().readFromNBT(tags);

	}

	public void writeInvToTags(NBTTagCompound tags)
	{
		if (this.getStorage().getEnergyStored() > 0)
			this.getStorage().writeToNBT(tags);

	}
}
