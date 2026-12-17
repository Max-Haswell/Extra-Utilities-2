package com.rwtema.extrautils.item;

import com.gamerforea.extrautilities.EventHelperHooks;
import com.google.common.base.Throwables;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.rwtema.extrautils.ExtraUtils;
import com.rwtema.extrautils.ExtraUtilsMod;
import com.rwtema.extrautils.helper.XUHelper;
import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.BaseAttribute;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.Action;

import java.util.UUID;

public class ItemGlove extends ItemSword
{
	public static final int INVALID_METADATA = 32767;
	static ToolMaterial materialWool = EnumHelper.addToolMaterial("wool", 0, 0, 0.0F, 0.0F, 0);
	IIcon glove1;
	IIcon glove2;
	static int genericDmg = 0;
	public static BaseAttribute woolProtection = new RangedAttribute("extrautils.freezeProtection", 0.0D, -1.7976931348623157E308D, Double.MAX_VALUE);
	UUID freezeUUID = UUID.fromString("EC21E5A7-1E80-4913-b55C-6ABD8EC8EA90");

	public ItemGlove()
	{
		super(materialWool);
		this.setCreativeTab(ExtraUtils.creativeTabExtraUtils);
		this.setUnlocalizedName("extrautils:glove");
		this.setTextureName("extrautils:glove");
		this.setHasSubtypes(false);
		this.setMaxStackSize(1);
	}

	@Override
	public boolean hasCustomEntity(ItemStack stack)
	{
		return stack != null && stack.getItemDamage() == 32767;
	}

	@Override
	public Entity createEntity(World world, Entity location, ItemStack itemstack)
	{
		if (itemstack.getItemDamage() == 32767)
			location.setDead();

		return null;
	}

	@Override
	public void registerIcons(IIconRegister register)
	{
		this.glove1 = register.registerIcon("extrautils:glove_1");
		this.glove2 = register.registerIcon("extrautils:glove_2");
	}

	@Override
	@SideOnly(Side.CLIENT)
	public IIcon getIconFromDamageForRenderPass(int p_77618_1_, int p_77618_2_)
	{
		return p_77618_2_ == 0 ? this.glove1 : this.glove2;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public int getColorFromItemStack(ItemStack p_82790_1_, int pass)
	{
		int dmg = p_82790_1_.getItemDamage();
		return XUHelper.dyeCols[getColIndex(pass, dmg)];
	}

	public static int getColIndex(int pass, int dmg)
	{
		if (isInvalidDamage(dmg))
			dmg = genericDmg;

		return pass == 0 ? dmg & 15 : dmg >> 4 & 15;
	}

	public static boolean isInvalidDamage(int dmg)
	{
		return dmg < 0 || dmg > 255;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean requiresMultipleRenderPasses()
	{
		return true;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public int getRenderPasses(int metadata)
	{
		return 2;
	}

	@Override
	public String getUnlocalizedName(ItemStack p_77667_1_)
	{
		return isInvalidDamage(p_77667_1_.getItemDamage()) ? super.getUnlocalizedName(p_77667_1_) + ".english" : super.getUnlocalizedName(p_77667_1_);
	}

	@SubscribeEvent
	public void repair(AnvilUpdateEvent event)
	{
	}

	@SubscribeEvent
	public void attack(PlayerInteractEvent event)
	{
		if (event.action == Action.LEFT_CLICK_BLOCK)
		{
			EntityPlayer player = event.entityPlayer;
			if (event.world != null && !event.world.isRemote)
				if (player instanceof EntityPlayerMP)
				{
					ItemStack heldItem = player.getHeldItem();
					if (heldItem != null && heldItem.getItem() == this)
						if (heldItem.getItemDamage() == 32767)
							heldItem.stackSize = 0;
						else
						{
							int i = player.inventory.currentItem;
							if (i < 9 && i >= 0)
							{
								int x = event.x;
								int y = event.y;
								int z = event.z;

								// TODO gamerforEA code start
								if (EventHelperHooks.cantBreak(player, x, y, z))
									return;
								// TODO gamerforEA code end

								event.setCanceled(true);
								ItemStack item = heldItem.copy();
								heldItem.setItemDamage(32767);
								player.inventory.setInventorySlotContents(i, null);
								int side = event.face;

								try
								{
									PlayerInteractEvent e = ForgeEventFactory.onPlayerInteract(player, Action.LEFT_CLICK_BLOCK, x, y, z, side, player.worldObj);
									boolean result = !e.isCanceled() && event.useBlock != Result.DENY;
									if (result)
									{
										Block block = event.world.getBlock(x, y, z);
										block.onBlockClicked(event.world, x, y, z, player);
									}
								}
								catch (Exception var13)
								{
									for (int j = 0; j < player.inventory.getSizeInventory(); ++j)
									{
										ItemStack stackInSlot = player.inventory.getStackInSlot(j);
										if (stackInSlot != null && stackInSlot.getItem() == this && stackInSlot.getItemDamage() == 32767)
											player.inventory.setInventorySlotContents(j, null);
									}

									if (player.inventory.getStackInSlot(i) == null)
										player.inventory.setInventorySlotContents(i, item);
									else if (!player.inventory.addItemStackToInventory(item))
										player.dropPlayerItemWithRandomChoice(item, false);

									throw Throwables.propagate(var13);
								}

								((EntityPlayerMP) player).playerNetServerHandler.sendPacket(new S23PacketBlockChange(x, y, z, event.world));
								ItemStack newItem = player.inventory.getStackInSlot(i);
								player.inventory.setInventorySlotContents(i, item);
								if (newItem != null && !player.inventory.addItemStackToInventory(newItem.copy()))
									player.dropPlayerItemWithRandomChoice(newItem.copy(), false);

								((EntityPlayerMP) player).mcServer.getConfigurationManager().syncPlayerInventory((EntityPlayerMP) player);
							}
						}
				}
		}
	}

	@Override
	public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ)
	{
		if (player == null)
			return false;
		ItemStack heldItem = player.getHeldItem();
		if (heldItem != null && heldItem.getItem() == this)
		{
			if (ExtraUtilsMod.proxy.isAltSneaking())
			{
				if (world.isRemote)
				{
					ExtraUtilsMod.proxy.sendAltUsePacket(x, y, z, side, stack, hitX, hitY, hitZ);
					return true;
				}
				return false;
			}
			if (heldItem.getItemDamage() == 32767)
			{
				heldItem.stackSize = 0;
				return true;
			}
			int i = player.inventory.currentItem;
			if (i < 9 && i >= 0)
			{
				// TODO gamerforEA code start
				if (EventHelperHooks.cantBreak(player, x, y, z))
					return false;
				// TODO gamerforEA code end

				ItemStack item = heldItem.copy();
				heldItem.setItemDamage(32767);
				player.inventory.setInventorySlotContents(i, null);

				try
				{
					PlayerInteractEvent event = ForgeEventFactory.onPlayerInteract(player, Action.RIGHT_CLICK_BLOCK, x, y, z, side, player.worldObj);
					boolean result = !event.isCanceled() && event.useBlock != Result.DENY;
					if (result)
					{
						Block block = world.getBlock(x, y, z);
						block.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
					}
				}
				catch (Exception var17)
				{
					for (int j = 0; j < player.inventory.getSizeInventory(); ++j)
					{
						ItemStack stackInSlot = player.inventory.getStackInSlot(j);
						if (stackInSlot != null && stackInSlot.getItem() == this && stackInSlot.getItemDamage() == 32767)
							player.inventory.setInventorySlotContents(j, null);
					}

					if (player.inventory.getStackInSlot(i) == null)
						player.inventory.setInventorySlotContents(i, item);
					else if (!player.inventory.addItemStackToInventory(item))
						player.dropPlayerItemWithRandomChoice(item, false);

					throw Throwables.propagate(var17);
				}

				ItemStack newItem = player.inventory.getStackInSlot(i);
				player.inventory.setInventorySlotContents(i, item);
				if (newItem != null && !player.inventory.addItemStackToInventory(newItem.copy()))
					player.dropPlayerItemWithRandomChoice(newItem.copy(), false);

				if (player.worldObj.isRemote)
					ExtraUtilsMod.proxy.sendUsePacket(x, y, z, side, item, hitX, hitY, hitZ);
				else
				{
					if (player instanceof EntityPlayerMP)
						((EntityPlayerMP) player).mcServer.getConfigurationManager().syncPlayerInventory((EntityPlayerMP) player);

					player.openContainer.detectAndSendChanges();
				}

				return true;
			}
			return false;
		}
		return false;
	}

	@Override
	public boolean doesSneakBypassUse(World world, int x, int y, int z, EntityPlayer player)
	{
		return true;
	}

	@Override
	public Multimap getAttributeModifiers(ItemStack stack)
	{
		Multimap multimap = HashMultimap.create();
		multimap.put(woolProtection.getAttributeUnlocalizedName(), new AttributeModifier(this.freezeUUID, "Weapon modifier", 0.001D, 0));
		return multimap;
	}

	@Override
	public EnumAction getItemUseAction(ItemStack p_77661_1_)
	{
		return EnumAction.none;
	}

	@Override
	public ItemStack onItemRightClick(ItemStack p_77659_1_, World p_77659_2_, EntityPlayer p_77659_3_)
	{
		return p_77659_1_;
	}

	@Override
	public boolean hitEntity(ItemStack p_77644_1_, EntityLivingBase p_77644_2_, EntityLivingBase p_77644_3_)
	{
		return true;
	}

	@Override
	public boolean onBlockDestroyed(ItemStack p_150894_1_, World p_150894_2_, Block p_150894_3_, int p_150894_4_, int p_150894_5_, int p_150894_6_, EntityLivingBase p_150894_7_)
	{
		return true;
	}

	@Override
	public int getMaxItemUseDuration(ItemStack p_77626_1_)
	{
		return 0;
	}

	@Override
	public int getItemEnchantability()
	{
		return 2;
	}

	@Override
	public boolean isItemTool(ItemStack p_77616_1_)
	{
		return true;
	}

	@Override
	public boolean getIsRepairable(ItemStack p_82789_1_, ItemStack p_82789_2_)
	{
		return false;
	}

	static
	{
		materialWool.setRepairItem(new ItemStack(Blocks.wool));
	}
}
