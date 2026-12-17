package com.rwtema.extrautils.tileentity.endercollector;

import com.rwtema.extrautils.helper.XUHelper;
import com.rwtema.extrautils.helper.XURandom;
import com.rwtema.extrautils.item.ItemNodeUpgrade;
import com.rwtema.extrautils.network.NetworkHandler;
import com.rwtema.extrautils.network.packets.PacketParticleCurve;
import com.rwtema.extrautils.network.packets.PacketParticleLine;
import com.rwtema.extrautils.network.packets.PacketTempChat;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.Facing;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.LinkedList;
import java.util.ListIterator;
import java.util.Random;

public class TileEnderCollector extends TileEntity
{
	int range = 8;
	AxisAlignedBB bounds;
	boolean isStuffed = false;
	boolean init = false;
	LinkedList<ItemStack> items = new LinkedList();
	private static final Vec3[] sides = { Vec3.createVectorHelper(0.0D, -1.0D, 0.0D), Vec3.createVectorHelper(0.0D, 1.0D, 0.0D), Vec3.createVectorHelper(0.0D, 0.0D, -1.0D), Vec3.createVectorHelper(0.0D, 0.0D, 1.0D), Vec3.createVectorHelper(-1.0D, 0.0D, 0.0D), Vec3.createVectorHelper(1.0D, 0.0D, 0.0D) };
	ItemStack filter;
	private Random rand = XURandom.getInstance();

	public void setRange(int r)
	{
		this.range = r;
		this.bounds = AxisAlignedBB.getBoundingBox((double) ((float) this.xCoord - (float) r / 2.0F), (double) ((float) this.yCoord - (float) r / 2.0F), (double) ((float) this.zCoord - (float) r / 2.0F), (double) ((float) this.xCoord + (float) r / 2.0F + 1.0F), (double) ((float) this.yCoord + (float) r / 2.0F + 1.0F), (double) ((float) this.zCoord + (float) r / 2.0F + 1.0F));
	}

	@Override
	public void updateEntity()
	{
		if (!this.worldObj.isRemote)
		{
			this.init = true;
			if (!this.isStuffed && this.worldObj.getTotalWorldTime() % 40L == 0L)
			{
				if (this.bounds == null)
					this.setRange(this.range);

				for (EntityItem entityItem : (Iterable<? extends EntityItem>) this.worldObj.getEntitiesWithinAABB(EntityItem.class, this.bounds))
				{
					this.grabEntity(entityItem);
				}
			}

			if (!this.items.isEmpty())
			{
				if (this.isStuffed && this.worldObj.getTotalWorldTime() % 10L != 0L)
					return;

				int side = this.getBlockMetadata() % 6;

				/* TODO gamerforEA code replace, old code:
				ListIterator<ItemStack> iterator = this.items.listIterator();
				TileEntity tile = this.worldObj.getTileEntity(this.xCoord + Facing.offsetsXForSide[side], this.yCoord + Facing.offsetsYForSide[side], this.zCoord + Facing.offsetsZForSide[side]);
				if (tile instanceof IInventory)
				{
					IInventory inventory = (IInventory) tile;
					while (iterator.hasNext())
					{
						ItemStack next = iterator.next();
						next = XUHelper.invInsert(inventory, next.copy(), side ^ 1);
						if (next != null)
							iterator.set(next);
						else
							iterator.remove();
					}
				} */
				int x = this.xCoord + Facing.offsetsXForSide[side];
				int y = this.yCoord + Facing.offsetsYForSide[side];
				int z = this.zCoord + Facing.offsetsZForSide[side];
				if (this.worldObj.blockExists(x, y, z))
				{
					TileEntity tile = this.worldObj.getTileEntity(x, y, z);
					if (tile instanceof IInventory)
					{
						IInventory inventory = (IInventory) tile;
						LinkedList<ItemStack> items = this.items;
						this.items = new LinkedList<>();
						for (ListIterator<ItemStack> iterator = items.listIterator(); iterator.hasNext(); )
						{
							ItemStack next = iterator.next();
							next = XUHelper.invInsert(inventory, next.copy(), side ^ 1);
							if (next != null)
								iterator.set(next);
							else
								iterator.remove();
						}
						items.addAll(this.items);
						this.items = items;
					}
				}
				// TODO gamerforEA code end
			}

			this.isStuffed = !this.items.isEmpty();
			this.updateMeta();
		}
	}

	public void updateMeta()
	{
		int oldMeta = this.getBlockMetadata();
		int newMeta = oldMeta % 6 + (this.isStuffed ? 6 : 0);
		if (newMeta != oldMeta)
			this.changeMeta(newMeta);

	}

	public void changeMeta(int newMeta)
	{
		this.worldObj.setBlockMetadataWithNotify(this.xCoord, this.yCoord, this.zCoord, newMeta, 2);
	}

	public boolean inRange(Entity entity)
	{
		if (!this.isStuffed && this.init && !this.tileEntityInvalid)
		{
			if (this.bounds == null)
				this.setRange(this.range);

			return this.bounds.intersectsWith(entity.boundingBox);
		}
		return false;
	}

	@Override
	public void invalidate()
	{
		super.invalidate();
		CollectorHandler.unregister(this);
	}

	@Override
	public void onChunkUnload()
	{
		CollectorHandler.unregister(this);
	}

	@Override
	public void setWorldObj(World p_145834_1_)
	{
		super.setWorldObj(p_145834_1_);
		if (!this.worldObj.isRemote)
			CollectorHandler.register(this);

	}

	public void grabEntity(EntityItem entity)
	{
		if (!entity.isDead)
		{
			int side = this.getBlockMetadata() % 6;
			if (!this.worldObj.isAirBlock(this.xCoord + Facing.offsetsXForSide[side], this.yCoord + Facing.offsetsYForSide[side], this.zCoord + Facing.offsetsZForSide[side]))
			{
				TileEntity tileEntity = this.worldObj.getTileEntity(this.xCoord + Facing.offsetsXForSide[side], this.yCoord + Facing.offsetsYForSide[side], this.zCoord + Facing.offsetsZForSide[side]);
				if (tileEntity instanceof IInventory)
				{
					IInventory inv = (IInventory) tileEntity;
					ItemStack stack = entity.getDataWatcher().getWatchableObjectItemStack(10);
					if (stack != null)
						if (this.filter == null || ItemNodeUpgrade.matchesFilterItem(stack, this.filter))
						{
							ItemStack itemStack = XUHelper.simInvInsert(inv, stack, side ^ 1);
							if (itemStack == null || itemStack.stackSize != stack.stackSize)
							{
								this.items.add(stack);
								this.signalChange(entity);
								entity.setEntityItemStack(null);
								entity.setDead();
							}
						}
				}
			}
		}
	}

	public void signalChange(EntityItem item)
	{
		int side = this.getBlockMetadata() % 6;
		NetworkHandler.sendToAllAround(new PacketParticleCurve(item, Vec3.createVectorHelper((double) this.xCoord + 0.5D - (double) ForgeDirection.getOrientation(side).offsetX * 0.4D, (double) this.yCoord + 0.5D - (double) ForgeDirection.getOrientation(side).offsetY * 0.4D, (double) this.zCoord + 0.5D - (double) ForgeDirection.getOrientation(side).offsetZ * 0.4D), sides[side]), this.worldObj.provider.dimensionId, (double) this.xCoord, (double) this.yCoord, (double) this.zCoord, 32.0D);
	}

	@Override
	public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta, World world, int x, int y, int z)
	{
		return newBlock != oldBlock;
	}

	@Override
	public void readFromNBT(NBTTagCompound tag)
	{
		super.readFromNBT(tag);
		this.range = tag.getByte("Range");
		NBTTagList tagList = tag.getTagList("Items", XUHelper.NBTIds.NBT.id);

		for (int i = 0; i < tagList.tagCount(); ++i)
		{
			ItemStack itemStack = ItemStack.loadItemStackFromNBT(tagList.getCompoundTagAt(i));
			if (itemStack != null)
				this.items.add(itemStack);
		}

		if (tag.hasKey("Filter"))
			this.filter = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Filter"));

	}

	@Override
	public void writeToNBT(NBTTagCompound tag)
	{
		super.writeToNBT(tag);
		NBTTagList list = new NBTTagList();

		for (ItemStack item : this.items)
		{
			list.appendTag(item.writeToNBT(new NBTTagCompound()));
		}

		tag.setTag("Items", list);
		tag.setByte("Range", (byte) this.range);
		if (this.filter != null)
			tag.setTag("Filter", this.filter.writeToNBT(new NBTTagCompound()));

	}

	public void onNeighbourChange()
	{
	}

	public void drawLine(Vec3 a, Vec3 b)
	{
		NetworkHandler.sendToAllAround(new PacketParticleLine(a, b), this.worldObj.provider.dimensionId, (double) this.xCoord, (double) this.yCoord, (double) this.zCoord, 32.0D);
	}

	public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ)
	{
		if (world.isRemote)
			return true;
		if (this.isStuffed)
		{
			this.dropItems();
			return true;
		}
		ItemStack heldItem = player.getHeldItem();
		if (heldItem != null)
		{
			if (this.filter == null && ItemNodeUpgrade.isFilter(heldItem))
			{
				this.filter = heldItem.copy();
				heldItem.stackSize = 0;
				this.worldObj.markBlockForUpdate(x, y, z);
				return true;
			}

			if (this.filter != null && XUHelper.isWrench(heldItem))
			{
				try
				{
					CollectorHandler.dontCollect = true;
					this.dropItem(this.filter.copy());
				}
				finally
				{
					CollectorHandler.dontCollect = false;
				}

				this.filter = null;
				this.worldObj.markBlockForUpdate(x, y, z);
				return true;
			}
		}

		if (!player.isSneaking())
		{
			++this.range;
			if (this.range > 8)
				this.range = 1;
		}
		else
		{
			--this.range;
			if (this.range < 1)
				this.range = 8;
		}

		this.setRange(this.range);
		this.drawCube(this.bounds);
		PacketTempChat.sendChat(player, new ChatComponentText(String.format("Range: %s  (%s, %s, %s -> %s, %s, %s)", (float) this.range / 2.0F, this.bounds.minX, this.bounds.minY, this.bounds.minZ, this.bounds.maxX, this.bounds.maxY, this.bounds.maxZ)));
		return true;
	}

	public void drawCube(AxisAlignedBB b)
	{
		double x0 = b.minX;
		double x1 = b.maxX;
		double y0 = b.minY;
		double y1 = b.maxY;
		double z0 = b.minZ;
		double z1 = b.maxZ;
		Vec3 p000 = Vec3.createVectorHelper(x0, y0, z0);
		Vec3 p001 = Vec3.createVectorHelper(x0, y0, z1);
		Vec3 p010 = Vec3.createVectorHelper(x0, y1, z0);
		Vec3 p011 = Vec3.createVectorHelper(x0, y1, z1);
		Vec3 p100 = Vec3.createVectorHelper(x1, y0, z0);
		Vec3 p101 = Vec3.createVectorHelper(x1, y0, z1);
		Vec3 p110 = Vec3.createVectorHelper(x1, y1, z0);
		Vec3 p111 = Vec3.createVectorHelper(x1, y1, z1);
		Vec3 center = Vec3.createVectorHelper((x0 + x1) / 2.0D, (y0 + y1) / 2.0D, (z0 + z1) / 2.0D);
		this.drawLine(p000, p001);
		this.drawLine(p000, p010);
		this.drawLine(p000, p100);
		this.drawLine(p001, p011);
		this.drawLine(p001, p101);
		this.drawLine(p010, p011);
		this.drawLine(p010, p110);
		this.drawLine(p100, p101);
		this.drawLine(p100, p110);
		this.drawLine(p011, p111);
		this.drawLine(p101, p111);
		this.drawLine(p110, p111);
		this.drawLine(center, p000);
		this.drawLine(center, p001);
		this.drawLine(center, p010);
		this.drawLine(center, p011);
		this.drawLine(center, p100);
		this.drawLine(center, p101);
		this.drawLine(center, p110);
		this.drawLine(center, p111);
	}

	public void dropItems()
	{
		try
		{
			CollectorHandler.dontCollect = true;

			for (ItemStack itemstack : this.items)
			{
				this.dropItem(itemstack);
			}
		}
		finally
		{
			CollectorHandler.dontCollect = false;
		}

		this.items.clear();
		this.isStuffed = false;
	}

	public void dropItem(ItemStack itemstack)
	{
		float dx = this.rand.nextFloat() * 0.8F + 0.1F;
		float dy = this.rand.nextFloat() * 0.8F + 0.1F;
		float dz = this.rand.nextFloat() * 0.8F + 0.1F;

		while (itemstack.stackSize > 0)
		{
			int j1 = this.rand.nextInt(21) + 10;
			if (j1 > itemstack.stackSize)
				j1 = itemstack.stackSize;

			itemstack.stackSize -= j1;
			EntityItem entityitem = new EntityItem(this.worldObj, (double) ((float) this.xCoord + dx), (double) ((float) this.yCoord + dy), (double) ((float) this.zCoord + dz), new ItemStack(itemstack.getItem(), j1, itemstack.getItemDamage()));
			if (itemstack.hasTagCompound())
				entityitem.getEntityItem().setTagCompound((NBTTagCompound) itemstack.getTagCompound().copy());

			entityitem.motionX = this.rand.nextGaussian() * 0.05000000074505806D;
			entityitem.motionY = this.rand.nextGaussian() * 0.05000000074505806D + 0.20000000298023224D;
			entityitem.motionZ = this.rand.nextGaussian() * 0.05000000074505806D;
			this.worldObj.spawnEntityInWorld(entityitem);
		}

	}

	@Override
	public Packet getDescriptionPacket()
	{
		NBTTagCompound t = new NBTTagCompound();
		if (this.filter != null)
			t.setTag("Filter", this.filter.writeToNBT(new NBTTagCompound()));

		return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 4, t);
	}

	@Override
	public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt)
	{
		super.onDataPacket(net, pkt);
		NBTTagCompound tag = pkt.func_148857_g();
		if (tag.hasKey("Filter"))
			this.filter = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Filter"));
		else
			this.filter = null;

	}
}
