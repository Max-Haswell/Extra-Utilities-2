package com.rwtema.extrautils.item;

import com.gamerforea.extrautilities.EventHelperHooks;
import com.rwtema.extrautils.ChunkPos;
import com.rwtema.extrautils.ExtraUtils;
import com.rwtema.extrautils.ExtraUtilsMod;
import com.rwtema.extrautils.helper.XUHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Facing;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public class ItemBuildersWand extends Item implements IItemMultiTransparency
{
	public int maxBlocks = 9;
	private IIcon[] icons;

	public ItemBuildersWand(int par2)
	{
		this.maxStackSize = 1;
		this.setUnlocalizedName("extrautils:builderswand");
		this.maxBlocks = par2;
		this.setCreativeTab(ExtraUtils.creativeTabExtraUtils);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean hasEffect(ItemStack par1ItemStack, int pass)
	{
		return false;
	}

	public boolean hitEntity(ItemStack par1ItemStack, EntityLiving par2EntityLiving, EntityLiving par3EntityLiving)
	{
		return true;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean isFull3D()
	{
		return true;
	}

	@Override
	public EnumAction getItemUseAction(ItemStack par1ItemStack)
	{
		return EnumAction.none;
	}

	@Override
	public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ)
	{
		this.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
		if (world.isRemote)
			ExtraUtilsMod.proxy.sendUsePacket(x, y, z, side, stack, hitX, hitY, hitZ);

		return true;
	}

	@Override
	public boolean onItemUse(ItemStack wand, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ)
	{
		if (world.isRemote)
			return true;

		if (!player.capabilities.allowEdit)
			return false;

		Block block = world.getBlock(x, y, z);
		if (world.isAirBlock(x, y, z))
			return false;

		List<ChunkPos> blocks = this.getPotentialBlocks(player, world, x, y, z, side);
		if (blocks.isEmpty())
			return false;

		int data = -1;
		Item item = Item.getItemFromBlock(block);
		if (item.getHasSubtypes())
			data = block.getDamageValue(world, x, y, z);

		for (ChunkPos temp : blocks)
		{
			int slot = 0;
			for (; slot < player.inventory.getSizeInventory() && (player.inventory.getStackInSlot(slot) == null || player.inventory.getStackInSlot(slot).getItem() != item || !(data == -1 | data == player.inventory.getStackInSlot(slot).getItemDamage())); ++slot)
			{
			}

			if (slot >= player.inventory.getSizeInventory())
				break;

			// TODO gamerforEA code start
			if (EventHelperHooks.cantBreak(player, temp.x, temp.y, temp.z))
				continue;
			// TODO gamerforEA code end

			ItemStack stackInSlot = player.inventory.getStackInSlot(slot);
			if (player.capabilities.isCreativeMode)
				stackInSlot = stackInSlot.copy();

			if (stackInSlot.tryPlaceItemIntoWorld(player, world, temp.x, temp.y, temp.z, side, hitX, hitY, hitZ) && !player.capabilities.isCreativeMode && stackInSlot.stackSize == 0)
				player.inventory.setInventorySlotContents(slot, null);
		}

		player.inventory.markDirty();
		if (player instanceof EntityPlayerMP)
			((EntityPlayerMP) player).mcServer.getConfigurationManager().syncPlayerInventory((EntityPlayerMP) player);

		return true;
	}

	public List<ChunkPos> getPotentialBlocks(EntityPlayer player, World world, int x, int y, int z, int face)
	{
		List<ChunkPos> blocks = new ArrayList<>();
		if (world == null)
			return blocks;

		if (player != null && !XUHelper.isPlayerFake(player))
		{
			Block block = world.getBlock(x, y, z);
			if (block.isAir(world, x, y, z))
				return blocks;

			Item item = Item.getItemFromBlock(block);
			if (item == null)
				return blocks;

			int data = -1;
			if (item.getHasSubtypes())
				data = block.getDamageValue(world, x, y, z);

			int numBlocks = 0;
			ItemStack genericStack = null;

			for (int i = 0; i < player.inventory.getSizeInventory(); ++i)
			{
				ItemStack stackInSlot = player.inventory.getStackInSlot(i);
				if (stackInSlot != null)
				{
					if (stackInSlot.getItem() == item && (data == -1 || data == stackInSlot.getItemDamage()))
					{
						genericStack = stackInSlot;
						if (player.capabilities.isCreativeMode)
						{
							numBlocks = this.maxBlocks;
							break;
						}

						numBlocks += stackInSlot.stackSize;
					}

					if (numBlocks >= this.maxBlocks)
					{
						numBlocks = this.maxBlocks;
						break;
					}
				}
			}

			int dx = Facing.offsetsXForSide[face];
			int dy = Facing.offsetsYForSide[face];
			int dz = Facing.offsetsZForSide[face];
			int mx = dx == 0 ? 1 : 0;
			int my = dy == 0 ? 1 : 0;
			int mz = dz == 0 ? 1 : 0;
			boolean hollow = false;
			if (ExtraUtilsMod.proxy.isAltSneaking())
				if (player.isSneaking())
					hollow = true;
				else
				{
					if (face <= 1)
						return blocks;

					mx = 0;
					mz = 0;
					my = 1;
				}
			else if (player.isSneaking())
			{
				if (face <= 1)
					return blocks;

				my = 0;
			}

			if (numBlocks > 0 && block.canPlaceBlockOnSide(world, x + dx, y + dy, z + dz, face) & y + dy < 255)
			{
				AxisAlignedBB aabb = block.getCollisionBoundingBoxFromPool(world, x, y, z);
				if (!this.checkAAB(world, aabb, dx, dy, dz))
					return blocks;

				blocks.add(new ChunkPos(x + dx, y + dy, z + dz));

				for (int i = 0; i < blocks.size() & blocks.size() < numBlocks; ++i)
				{
					for (int ax = -mx; ax <= mx; ++ax)
					{
						for (int ay = -my; ay <= my; ++ay)
						{
							for (int az = -mz; az <= mz; ++az)
							{
								if (blocks.size() >= numBlocks)
									break;

								ChunkPos origin = blocks.get(i);
								ChunkPos temp = new ChunkPos(origin.x + ax, origin.y + ay, origin.z + az);
								if (player.canPlayerEdit(temp.x, temp.y, temp.z, face, genericStack) && !blocks.contains(temp) && world.getBlock(temp.x - dx, temp.y - dy, temp.z - dz) == block && block.canPlaceBlockOnSide(world, temp.x, temp.y, temp.z, face) && (data == -1 || data == block.getDamageValue(world, temp.x - dx, temp.y - dy, temp.z - dz)) && this.checkAAB(world, aabb, temp.x - x, temp.y - y, temp.z - z) && !blocks.contains(temp))
									blocks.add(temp);
							}
						}
					}
				}

				return blocks;
			}

			return blocks;
		}

		return blocks;
	}

	public boolean checkAAB(World world, AxisAlignedBB bounds, int dx, int dy, int dz)
	{
		return bounds == null || world.checkNoEntityCollision(bounds.getOffsetBoundingBox((double) dx, (double) dy, (double) dz));
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerIcons(IIconRegister par1IIconRegister)
	{
		this.icons = new IIcon[2];
		this.itemIcon = this.icons[0] = par1IIconRegister.registerIcon(this.getUnlocalizedName().substring(5));
		this.icons[1] = par1IIconRegister.registerIcon(this.getUnlocalizedName().substring(5) + "1");
	}

	@Override
	public int numIcons(ItemStack item)
	{
		return 2;
	}

	@Override
	public IIcon getIconForTransparentRender(ItemStack item, int pass)
	{
		return this.icons[pass];
	}

	@Override
	public float getIconTransparency(ItemStack item, int pass)
	{
		return pass == 1 ? 0.5F : 1.0F;
	}
}
