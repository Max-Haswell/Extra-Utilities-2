package com.rwtema.extrautils.item;

import com.gamerforea.extrautilities.EventConfig;
import com.gamerforea.extrautilities.EventHelperHooks;
import com.rwtema.extrautils.ExtraUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.entity.*;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAmbientCreature;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.Facing;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import java.util.List;

public class ItemGoldenLasso extends Item
{
	public ItemGoldenLasso()
	{
		this.setCreativeTab(ExtraUtils.creativeTabExtraUtils);
		this.maxStackSize = 1;
		this.setHasSubtypes(true);
		this.setUnlocalizedName("extrautils:golden_lasso");
		this.setTextureName("extrautils:golden_lasso");
	}

	@Override
	public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase target)
	{
		if (stack.hasTagCompound())
		{
			if (stack.getItemDamage() != 0)
				return false;
			stack.setTagCompound(null);
		}

		// TODO gamerforEA code start
		if (target == null || !target.isEntityAlive())
			return false;
		// TODO gamerforEA code end

		if (!(target instanceof EntityCreature) && !(target instanceof EntityAmbientCreature))
			return false;
		if (target instanceof EntityMob)
			return false;
		if (((EntityLiving) target).getAttackTarget() != null)
			return false;

		// TODO gamerforEA code start
		if (EventConfig.inList(EventConfig.goldenLassoBlackList, target))
			return false;
		if (EventHelperHooks.cantDamage(player, target))
			return false;
		// TODO gamerforEA code end

		NBTTagCompound entityTags = new NBTTagCompound();
		entityTags.setBoolean("com.rwtema.extrautils.goldenlasso", true);
		if (!target.writeMountToNBT(entityTags))
			return false;
		if (!entityTags.hasKey("com.rwtema.extrautils.goldenlasso") | !entityTags.getBoolean("com.rwtema.extrautils.goldenlasso"))
			return false;
		String name = "";
		if (((EntityLiving) target).hasCustomNameTag())
			name = ((EntityLiving) target).getCustomNameTag();

		if (!target.worldObj.isRemote)
			target.setDead();

		stack.setTagCompound(entityTags);
		if (name.equals(""))
		{
			if (target instanceof EntityVillager)
				stack.setItemDamage(2);
			else
				stack.setItemDamage(1);
		}
		else
		{
			stack.setStackDisplayName(name);
			stack.setItemDamage(2);
		}

		return true;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean hasEffect(ItemStack par1ItemStack, int pass)
	{
		return par1ItemStack.getItemDamage() != 0;
	}

	@Override
	public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float sideX, float sideY, float sideZ)
	{
		if (stack.getItemDamage() == 0 | !stack.hasTagCompound())
		{
			stack.setItemDamage(0);
			return false;
		}
		if (!stack.getTagCompound().hasKey("id"))
		{
			stack.setItemDamage(0);
			return false;
		}
		if (world.isRemote)
			return true;
		Block block = world.getBlock(x, y, z);
		x = x + Facing.offsetsXForSide[side];
		y = y + Facing.offsetsYForSide[side];
		z = z + Facing.offsetsZForSide[side];
		double d0 = 0.0D;
		if (side == 1 && block != null && block.getRenderType() == 11)
			d0 = 0.5D;

		NBTTagCompound tags = stack.getTagCompound();
		tags.setTag("Pos", this.newDoubleNBTList(x + 0.5D, y + d0, z + 0.5D));
		tags.setTag("Motion", this.newDoubleNBTList(0.0D, 0.0D, 0.0D));
		tags.setFloat("FallDistance", 0.0F);
		tags.setInteger("Dimension", world.provider.dimensionId);
		Entity entity = EntityList.createEntityFromNBT(tags, world);
		if (entity == null)
			return false;
		if (entity instanceof EntityLiving && stack.hasDisplayName())
			((EntityLiving) entity).setCustomNameTag(stack.getDisplayName());

		if (!world.spawnEntityInWorld(entity))
			return false;
		stack.setTagCompound(null);
		stack.setItemDamage(0);
		if (player.capabilities.isCreativeMode)
			player.setCurrentItemOrArmor(0, new ItemStack(ExtraUtils.goldenLasso, 1, 0));

		player.inventory.markDirty();
		return true;
	}

	protected NBTTagList newDoubleNBTList(double... par1ArrayOfDouble)
	{
		NBTTagList nbttaglist = new NBTTagList();

		for (double d1 : par1ArrayOfDouble)
		{
			nbttaglist.appendTag(new NBTTagDouble(d1));
		}

		return nbttaglist;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack par1ItemStack, EntityPlayer par2EntityPlayer, List par3List, boolean par4)
	{
		if (par1ItemStack.hasTagCompound() && par1ItemStack.getTagCompound().hasKey("id"))
		{
			par3List.set(0, ((String) par3List.get(0)).replaceFirst(EnumChatFormatting.ITALIC + par1ItemStack.getDisplayName() + EnumChatFormatting.RESET, this.getItemStackDisplayName(par1ItemStack)));
			String animal_name = StatCollector.translateToLocal("entity." + par1ItemStack.getTagCompound().getString("id") + ".name");
			par3List.add(animal_name);
			if (par1ItemStack.hasDisplayName())
				if (par1ItemStack.getTagCompound().hasKey("spoiler"))
					par3List.add("*this " + animal_name.toLowerCase() + " has chosen a new name*");
				else
					par3List.add(par1ItemStack.getDisplayName());
		}
	}
}
