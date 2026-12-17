package com.rwtema.extrautils.item;

import com.rwtema.extrautils.ActivationRitual;
import com.rwtema.extrautils.EventHandlerSiege;
import com.rwtema.extrautils.ExtraUtils;
import com.rwtema.extrautils.network.packets.PacketTempChatMultiline;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.BlockEnchantmentTable;
import net.minecraft.client.Minecraft;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;

import java.util.List;

public class ItemDivisionSigil extends Item
{
	public static int maxdamage = 256;

	public ItemDivisionSigil()
	{
		this.setMaxStackSize(1);
		this.setUnlocalizedName("extrautils:divisionSigil");
		this.setTextureName("extrautils:divisionSigil");
		this.setCreativeTab(ExtraUtils.creativeTabExtraUtils);
	}

	public static ItemStack newActiveSigil()
	{
		ItemStack item = new ItemStack(ExtraUtils.divisionSigil);
		NBTTagCompound t = new NBTTagCompound();
		t.setInteger("damage", maxdamage);
		item.setTagCompound(t);
		return item;
	}

	public static ItemStack newStableSigil()
	{
		ItemStack item = new ItemStack(ExtraUtils.divisionSigil);
		NBTTagCompound t = new NBTTagCompound();
		t.setBoolean("stable", true);
		item.setTagCompound(t);
		return item;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean hasEffect(ItemStack par1ItemStack, int pass)
	{
		return par1ItemStack.hasTagCompound() && (par1ItemStack.getTagCompound().hasKey("damage") || par1ItemStack.getTagCompound().hasKey("stable")) || Minecraft.getMinecraft().theWorld != null && ActivationRitual.checkTime(Minecraft.getMinecraft().theWorld.getWorldTime()) == 0;
	}

	@Override
	public String getUnlocalizedName(ItemStack item)
	{
		String name = this.getUnlocalizedName();
		if (item.hasTagCompound())
		{
			if (item.getTagCompound().hasKey("stable"))
				return name + ".stable";

			if (item.getTagCompound().hasKey("damage"))
				return name + ".active";
		}

		return name;
	}

	@Override
	public boolean doesContainerItemLeaveCraftingGrid(ItemStack par1ItemStack)
	{
		return false;
	}

	@Override
	public ItemStack onItemRightClick(ItemStack par1ItemStack, World par2World, EntityPlayer par3EntityPlayer)
	{
		return par1ItemStack;
	}

	@Override
	public ItemStack getContainerItem(ItemStack stack)
	{
		/* TODO gamerforEA code replace, old code:
		if (stack.hasTagCompound())
		{
			if (stack.getTagCompound().hasKey("damage"))
			{
				int damage = stack.getTagCompound().getInteger("damage");
				--damage;
				if (damage <= 0)
				{
					stack.getTagCompound().removeTag("damage");
					if (stack.getTagCompound().hasNoTags())
						stack.setTagCompound(null);
				}
				else
					stack.getTagCompound().setInteger("damage", damage);

				return stack;
			}
		}
		return stack; */
		if (this.hasContainerItem(stack))
		{
			stack = stack.copy();
			if (stack.hasTagCompound())
			{
				NBTTagCompound nbt = stack.getTagCompound();
				if (nbt.hasKey("damage"))
				{
					int damage = nbt.getInteger("damage") - 1;
					if (damage <= 0)
					{
						nbt.removeTag("damage");
						if (nbt.hasNoTags())
							stack.setTagCompound(null);
					}
					else
						nbt.setInteger("damage", damage);
				}
			}
			return stack;
		}
		return null;
		// TODO gamerforEA code end
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void getSubItems(Item par1, CreativeTabs par2CreativeTabs, List par3List)
	{
		par3List.add(new ItemStack(par1, 1, 0));
		par3List.add(newActiveSigil());
		par3List.add(newStableSigil());
	}

	@Override
	public boolean hasContainerItem(ItemStack stack)
	{
		if (stack.hasTagCompound())
		{
			NBTTagCompound nbt = stack.getTagCompound();
			return nbt.hasKey("damage") || nbt.hasKey("stable");
		}

		return false;
	}

	@Override
	public boolean onItemUse(ItemStack item, EntityPlayer player, World world, int x, int y, int z, int side, float par8, float par9, float par10)
	{
		if (world.isRemote)
		{
			// TODO gamerforEA code replace, old code:
			// if ((!item.hasTagCompound() || !item.getTagCompound().hasKey("damage")) && world.getBlock(x, y, z) == Blocks.enchanting_table)
			if ((!item.hasTagCompound() || !item.getTagCompound().hasKey("damage")) && world.getBlock(x, y, z) instanceof BlockEnchantmentTable)
			// TODO gamerforEA code end
			{
				boolean flag = true;
				PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("Activation Ritual"));
				if (ActivationRitual.redstoneCirclePresent(world, x, y, z))
				{
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- Altar has a redstone circle"));
					if (ActivationRitual.altarOnEarth(world, x, y, z))
						PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- Altar and Circle placed on dirt"));
					else
					{
						flag = false;
						PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("! Altar and Circle not placed on dirt"));
					}
				}
				else
				{
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("! Altar does not have a redstone circle"));
					flag = false;
				}

				if (ActivationRitual.altarCanSeeMoon(world, x, y, z))
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- Altar can see the moon"));
				else
				{
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("! Altar cannot see the moon"));
					flag = false;
				}

				if (ActivationRitual.naturalEarth(world, x, y, z))
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- Altar has sufficient natural earth"));
				else
				{
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("! Area lacks sufficient natural earth"));
					flag = false;
				}

				if (ActivationRitual.altarInDarkness_Client(world, x, y, z))
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- Altar is in darkness"));
				else
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("! Altar must not be lit by outside sources"));

				int i = ActivationRitual.checkTime(world.getWorldTime());
				if (i == -1)
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("! Too early, sacrifice must be made at midnight"));
				else if (i == 1)
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("! Too late, sacrifice must be made at midnight"));
				else
				{
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- Time is right"));
					if (flag)
						PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("Perform the sacrifice"));
				}
			}
		}
		else if (item.hasTagCompound() && item.getTagCompound().hasKey("damage") && world.getBlock(x, y, z) == Blocks.beacon)
		{
			PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("Stabilization Ritual"));
			PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText(""));
			if (world.provider.dimensionId != 1)
				if (world.provider.dimensionId == -1)
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- Too hot"));
				else
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- Too much natural earth"));
			else
			{
				int f = 0;
				int e = 0;
				int a = 0;
				int w = 0;
				if (TileEntityHopper.func_145893_b(world, (double) x, (double) y, (double) (z - 5)) != null)
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- To the north, Children of Fire: " + (f = EventHandlerSiege.checkChestFire(TileEntityHopper.func_145893_b(world, (double) x, (double) y, (double) (z - 5)), false)) + " / 12"));
				else
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("! Northern chest not present"));

				if (TileEntityHopper.func_145893_b(world, (double) x, (double) y, (double) (z + 5)) != null)
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- To the south, Gifts of Earth: " + (e = EventHandlerSiege.checkChestEarth(TileEntityHopper.func_145893_b(world, (double) x, (double) y, (double) (z + 5)), false)) + " / 12"));
				else
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("! Southern chest not present"));

				if (TileEntityHopper.func_145893_b(world, (double) (x + 5), (double) y, (double) z) != null)
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- To the east, Descendants of Water: " + (w = EventHandlerSiege.checkChestWater(TileEntityHopper.func_145893_b(world, (double) (x + 5), (double) y, (double) z), false)) + " / 12"));
				else
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("! Eastern chest not present"));

				if (TileEntityHopper.func_145893_b(world, (double) (x - 5), (double) y, (double) z) != null)
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("- To the west, Spices of Air: " + (a = EventHandlerSiege.checkChestAir(TileEntityHopper.func_145893_b(world, (double) (x - 5), (double) y, (double) z), false)) + " / 12"));
				else
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("! Western chest not present"));

				PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText(""));
				int[] k = EventHandlerSiege.getStrength(world, x, y, z);
				if (world.getBlock(x - 1, y, z) != Blocks.tripwire && world.getBlock(x + 1, y, z) != Blocks.tripwire && world.getBlock(x, y, z - 1) != Blocks.tripwire && world.getBlock(x, y, z + 1) != Blocks.tripwire)
				{
					boolean var22 = false;
				}
				else
				{
					boolean var10000 = true;
				}

				if (world.getBlock(x - 1, y, z) != Blocks.redstone_wire && world.getBlock(x + 1, y, z) != Blocks.redstone_wire && world.getBlock(x, y, z - 1) != Blocks.redstone_wire && world.getBlock(x, y, z + 1) != Blocks.redstone_wire)
				{
					boolean var24 = false;
				}
				else
				{
					boolean var23 = true;
				}

				if (k[1] == 0)
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("Ritual Markings: No markings present"));
				else if (k[0] == 0)
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("Ritual Markings: Only 1 type of marking present"));
				else
				{
					StringBuilder t = new StringBuilder(String.valueOf(k[0]));

					for (int i = 1; i < k.length; ++i)
					{
						t.append(" / ").append(k[i]).append(" / 64");
					}

					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("Ritual Markings: Strength - " + t));
				}

				if (f >= 12 && e >= 12 && w >= 12 && a >= 12 && k[0] >= 64)
				{
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText(""));
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("Everything is prepared."));
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText(""));
					PacketTempChatMultiline.addChatComponentMessage(new ChatComponentText("Sacrifice one who would sacrifice himself."));
				}
			}
		}

		PacketTempChatMultiline.sendCached(player);
		return true;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void addInformation(ItemStack par1ItemStack, EntityPlayer par2EntityPlayer, List par3List, boolean par4)
	{
		if (par1ItemStack.hasTagCompound())
		{
			if (par1ItemStack.getTagCompound().hasKey("stable"))
				par3List.add("STABLE");
			else if (par1ItemStack.getTagCompound().hasKey("damage"))
				par3List.add("ACTIVE: Number of uses remaining - " + par1ItemStack.getTagCompound().getInteger("damage"));
		}
		else
		{
			par3List.add("INACTIVE: You must perform Activation Ritual.");
			par3List.add("Sneak right-click on an enchanting table");
			par3List.add("for more details");
		}

	}
}
