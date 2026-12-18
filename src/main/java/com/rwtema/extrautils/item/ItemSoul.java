package com.rwtema.extrautils.item;

import com.gamerforea.extrautilities.EventConfig;
import com.gamerforea.extrautilities.ExtendedPlayer;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.rwtema.extrautils.ExtraUtils;
import com.rwtema.extrautils.helper.XUHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

public class ItemSoul extends Item
{
	public static final UUID uuid = UUID.fromString("12345678-9182-3532-aaaa-aaabacadabaa");

	public ItemSoul()
	{
		this.setUnlocalizedName("extrautils:mini-soul");
		this.setTextureName("extrautils:mini-soul");
		this.setCreativeTab(ExtraUtils.creativeTabExtraUtils);
		this.setMaxStackSize(1);
		this.setHasSubtypes(true);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void getSubItems(Item item, CreativeTabs p_150895_2_, List list)
	{
		list.add(new ItemStack(item, 1, 0));
		list.add(new ItemStack(item, 1, 3));
	}

	@Override
	public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player)
	{
		if (world.isRemote)
			return stack;
		if (!EntityPlayerMP.class.equals(player.getClass()))
			return stack;
		if (player.capabilities.isCreativeMode && stack.getItemDamage() == 3)
		{
			AttributeModifier mod = player.getAttributeMap().getAttributeInstanceByName(SharedMonsterAttributes.maxHealth.getAttributeUnlocalizedName()).getModifier(uuid);
			if (mod != null)
				player.getAttributeMap().getAttributeInstanceByName(SharedMonsterAttributes.maxHealth.getAttributeUnlocalizedName()).removeModifier(mod);

			--stack.stackSize;
			return stack;
		}
		if (stack.getItemDamage() != 0 && stack.getItemDamage() != 3)
			return stack;
		if (stack.hasTagCompound())
		{
			NBTTagCompound tag = stack.getTagCompound();
			if (tag.hasKey("owner_id") && player.getGameProfile().getId() != null)
			{
				if (!player.getGameProfile().getId().toString().equals(tag.getString("owner_id")))
					return stack;
			}
			else if (tag.hasKey("owner") && !player.getCommandSenderName().equals(tag.getString("owner")))
				return stack;
		}

		/* TODO gamerforEA code replace, old code:
		double attrAmount = 0.0D;
		IAttributeInstance a = player.getAttributeMap().getAttributeInstanceByName(SharedMonsterAttributes.maxHealth.getAttributeUnlocalizedName());
		AttributeModifier attr = a.getModifier(uuid);
		if (attr != null)
			attrAmount = attr.getAmount();

		if (attrAmount > -0.1D)
			return stack;

		attrAmount = attrAmount + 0.1D;
		a.removeModifier(attr);
		a.applyModifier(new AttributeModifier(uuid, "Missing Soul", attrAmount, 2)); */
		if (!restoreSoul(player))
			return stack;
		// TODO gamerforEA code end

		player.addChatComponentMessage(new ChatComponentText("You feel strangely refreshed (+10% Max Health)"));
		--stack.stackSize;
		return stack;
	}

	// TODO gamerforEA code start
	public static boolean restoreSoul(EntityPlayer player)
	{
		double attrAmount = 0.0D;
		IAttributeInstance a = player.getAttributeMap().getAttributeInstanceByName(SharedMonsterAttributes.maxHealth.getAttributeUnlocalizedName());
		AttributeModifier attr = a.getModifier(uuid);
		if (attr != null)
			attrAmount = attr.getAmount();

		if (attrAmount > -0.1D)
			return false;

		attrAmount = attrAmount + 0.1D;
		a.removeModifier(attr);
		a.applyModifier(new AttributeModifier(uuid, "Missing Soul", attrAmount, 2));

		return true;
	}
	// TODO gamerforEA code end

	@Override
	@SideOnly(Side.CLIENT)
	public boolean hasEffect(ItemStack par1ItemStack, int pass)
	{
		return par1ItemStack.getItemDamage() == 3;
	}

	@Override
	public void onCreated(ItemStack stack, World world, EntityPlayer player)
	{
		super.onCreated(stack, world, player);
		stack.setItemDamage(1);
		if (world.isRemote || !XUHelper.isPlayerFake(player))
		{
			NBTTagCompound tag = stack.getTagCompound();
			if (tag == null)
				tag = new NBTTagCompound();

			tag.setString("owner", player.getCommandSenderName());
			if (player.getGameProfile().getId() != null)
				tag.setString("owner_id", player.getGameProfile().getId().toString());

			stack.setTagCompound(tag);
			if (!world.isRemote)
				player.attackEntityFrom(DamageSource.magic, 0.0F);

			double attrAmount = 0.0D;
			IAttributeInstance a = player.getAttributeMap().getAttributeInstanceByName(SharedMonsterAttributes.maxHealth.getAttributeUnlocalizedName());
			AttributeModifier attr = a.getModifier(uuid);
			if (attr != null)
				attrAmount = attr.getAmount();

			attrAmount -= 0.1D;
			double c = Math.min(Math.min(a.getBaseValue() * (1.0D + attrAmount), a.getAttributeValue()), 20.0D * (1.0D + attrAmount));
			if (c >= 6.0D)
			{
				stack.setItemDamage(0);
				if (!world.isRemote)
				{
					// A player who already carries this penalty would make
					// applyModifier throw IllegalArgumentException("Modifier is
					// already applied on this attribute!") on the second soul
					// crafted; drop the previous modifier first so the new
					// amount replaces it instead.
					if (attr != null)
						a.removeModifier(attr);

					Multimap<String, AttributeModifier> multimap = HashMultimap.create();
					multimap.put(SharedMonsterAttributes.maxHealth.getAttributeUnlocalizedName(), new AttributeModifier(uuid, "Missing Soul", attrAmount, 2));
					player.getAttributeMap().applyAttributeModifiers(multimap);
					player.addChatComponentMessage(new ChatComponentText("You feel diminished (-10% Max Health)"));

					// TODO gamerforEA code start
					if (EventConfig.soulRestorationTime > 0)
						ExtendedPlayer.get(player).getSoulDamageTimeList().add(System.currentTimeMillis());
					// TODO gamerforEA code end
				}
			}

			player.inventory.markDirty();
		}
	}

	public static void updatePlayer(Entity player)
	{
		if (player instanceof EntityPlayerMP)
			((EntityPlayerMP) player).mcServer.getConfigurationManager().syncPlayerInventory((EntityPlayerMP) player);

	}

	@Override
	public void onUpdate(ItemStack item, World par2World, Entity par3Entity, int par4, boolean par5)
	{
		super.onUpdate(item, par2World, par3Entity, par4, par5);
		if (item.getItemDamage() == 2 && par3Entity instanceof EntityPlayerMP)
		{
			this.onCreated(item, par2World, (EntityPlayer) par3Entity);
			updatePlayer(par3Entity);
		}

	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack item, EntityPlayer player, List par3List, boolean par4)
	{
		super.addInformation(item, player, par3List, par4);
		NBTTagCompound tag = item.getTagCompound();
		if (item.getItemDamage() == 3)
			par3List.add("Soul of a forgotten deity");

		if (item.getItemDamage() == 1)
			par3List.add("Soul is too weak and has been spread too thin");

		if (tag != null)
			if (tag.hasKey("owner"))
				par3List.add("Owner: " + tag.getString("owner"));
	}

	@Override
	public boolean hasCustomEntity(ItemStack stack)
	{
		return true;
	}

	@Override
	public Entity createEntity(World world, Entity location, ItemStack itemstack)
	{
		if (itemstack.getItemDamage() == 2)
			location.setDead();

		return null;
	}
}
