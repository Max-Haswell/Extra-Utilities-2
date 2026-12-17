package com.rwtema.extrautils.tileentity;

import com.rwtema.extrautils.network.XUPacketBase;
import com.rwtema.extrautils.network.packets.PacketVillager;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.village.MerchantRecipeList;

import java.util.ArrayList;
import java.util.List;

public class TileEntityTradingPost extends TileEntity
{
	public static int maxRange = 32;
	public int[] ids = null;
	public MerchantRecipeList[] data = null;

	@Override
	public boolean canUpdate()
	{
		return false;
	}

	public AxisAlignedBB getAABB()
	{
		return AxisAlignedBB.getBoundingBox(this.xCoord + 0.5D - maxRange, 0.0D, this.zCoord + 0.5D - maxRange, this.xCoord + 0.5D + maxRange, 255.0D, this.zCoord + 0.5D + maxRange);
	}

	public List<IMerchant> getVillagers()
	{
		List<IMerchant> traders = new ArrayList<>();
		for (Object entity : this.worldObj.getEntitiesWithinAABB(IMerchant.class, this.getAABB()))
		{
			IMerchant villager = (IMerchant) entity;
			if (this.isValidVillager(villager, true))
				traders.add(villager);
		}
		return traders;
	}

	public boolean isValidVillager(IMerchant villager, boolean locationAlreadyChecked)
	{
		return villager instanceof EntityLiving && !((EntityLiving) villager).isChild() && (locationAlreadyChecked || this.getAABB().isVecInside(Vec3.createVectorHelper(((EntityLiving) villager).posX, ((EntityLiving) villager).posY, ((EntityLiving) villager).posZ)));
	}

	public XUPacketBase getTradePacket(EntityPlayer player)
	{
		List<IMerchant> traders = this.getVillagers();
		if (traders == null || traders.isEmpty())
			return null;

		NBTTagCompound packet = new NBTTagCompound();
		packet.setInteger("player_id", player.getEntityId());
		int count = 0;
		for (IMerchant trader : traders)
		{
			if (!(trader instanceof EntityLiving))
				continue;

			// Some compatibility mods expose a merchant without a recipe list.
			// Do not let that malformed entry disconnect the player using the post.
			MerchantRecipeList recipes = trader.getRecipes(null);
			if (recipes == null)
				continue;

			packet.setInteger("i" + count, ((EntityLiving) trader).getEntityId());
			packet.setTag("t" + count, recipes.getRecipiesAsTags());
			++count;
		}

		if (count == 0)
			return null;
		packet.setInteger("n", count);
		return new PacketVillager(this.xCoord, this.yCoord, this.zCoord, packet);
	}

	public double distSq(double x, double y, double z)
	{
		x -= this.xCoord + 0.5D;
		y -= this.yCoord + 0.5D;
		z -= this.zCoord + 0.5D;
		return x * x + y * y + z * z;
	}

	public int toInt(Object value)
	{
		return value instanceof Double ? (int) Math.floor((Double) value) : value instanceof Float ? (int) Math.floor((Float) value) : value instanceof Integer ? (Integer) value : value instanceof String ? Integer.parseInt((String) value) : 0;
	}
}
