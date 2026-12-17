package com.rwtema.extrautils.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class BlockSpikeDiamond extends BlockSpike {
	public ItemStack lootah = newLootah();

	public static ItemStack newLootah() {
		ItemStack lootah = new ItemStack(Items.diamond_sword);
		lootah.setItemDamage(lootah.getMaxDamage());
		return lootah;
	}

	public BlockSpikeDiamond() {
		super(new ItemStack(Items.diamond_sword));
		this.setBlockName("extrautils:spike_base_diamond");
		this.setBlockTextureName("extrautils:spike_base_diamond");
	}

	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister par1IIconRegister) {
		super.registerBlockIcons(par1IIconRegister);
		this.ironIcon = par1IIconRegister.registerIcon("extrautils:spike_side_diamond");
	}

	public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity target) 
	{
		if(!world.isRemote && world instanceof WorldServer) {
			boolean flag = false;
			if(target instanceof EntityLivingBase) 
			{
				//Pa4ok
				if(!this.checkSpikeDamageDelay(((EntityLivingBase)target))) {
					return;
				}
				//

				TileEntity tile = world.getTileEntity(x, y, z);
				float damage = this.getDamageMultipliers(10.0F, tile, (EntityLivingBase)target);
				float h = ((EntityLivingBase)target).getHealth();
				if(h <= damage && !(target instanceof EntityPlayer)) {
					if(h > 0.5F) {
						flag = target.attackEntityFrom(DamageSource.generic, h - 0.001F);
					} else {
						flag = this.doPlayerLastHit((WorldServer)world, target, tile);
					}
				} else {
					flag = target.attackEntityFrom(DamageSource.cactus, damage - 0.01F);
				}

				if(flag) {
					this.doPostAttack(world, target, tile, x, y, z);
				}
			}

		}
	}
}
