package com.rwtema.extrautils.block;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.gamerforea.extrautilities.EventConfig;
import com.rwtema.extrautils.ExtraUtils;
import com.rwtema.extrautils.ExtraUtilsProxy;
import com.rwtema.extrautils.tileentity.TileEntityEnchantedSpike;

import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.Facing;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import ru.pa4ok.extrautilities.ExtendedEntityLivingBase;

public class BlockSpike extends Block
{
	public static final Field experienceField = ReflectionHelper.findField(EntityLiving.class, "experienceValue", "field_70728_aV");
	protected IIcon ironIcon;
	public final ItemStack swordStack;
	public Item itemSpike;

	public BlockSpike()
	{
		this(Material.iron, new ItemStack(Items.iron_sword));
	}

	public BlockSpike(ItemStack swordStack)
	{
		this(Material.iron, swordStack);
	}

	public BlockSpike(Material material, ItemStack swordStack)
	{
		super(material);
		this.setBlockName("extrautils:spike_base");
		this.setBlockTextureName("extrautils:spike_base");
		this.setHardness(5.0F);
		this.setResistance(500.0F);
		this.setCreativeTab(ExtraUtils.creativeTabExtraUtils);
		this.setStepSound(Block.soundTypeMetal);
		this.swordStack = swordStack;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister par1IIconRegister)
	{
		super.registerBlockIcons(par1IIconRegister);
		this.ironIcon = par1IIconRegister.registerIcon("extrautils:spike_side");
	}

	@Override
	@SideOnly(Side.CLIENT)
	public IIcon getIcon(int par1, int par2)
	{
		int side = par2 % 6;
		return par1 == Facing.oppositeSide[side] ? this.blockIcon : this.ironIcon;
	}

	@Override
	public boolean renderAsNormalBlock()
	{
		return false;
	}

	@Override
	public boolean isOpaqueCube()
	{
		return false;
	}

	@Override
	public int getRenderType()
	{
		return ExtraUtilsProxy.spikeBlockID;
	}

	@Override
	public int onBlockPlaced(World par1World, int par2, int par3, int par4, int par5, float par6, float par7, float par8, int par9)
	{
		int meta = par5 % 6;
		int flag = 0;
		ForgeDirection side = ForgeDirection.getOrientation(meta);
		if (!par1World.isSideSolid(par2 - side.offsetX, par3 - side.offsetY, par4 - side.offsetZ, side.getOpposite()))
			for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS)
			{
				if (side != dir)
				{
					if (par1World.isSideSolid(par2 - dir.offsetX, par3 - dir.offsetY, par4 - dir.offsetZ, dir.getOpposite()))
						return flag + dir.ordinal();

					if (par1World.getBlock(par2 - dir.offsetX, par3 - dir.offsetY, par4 - dir.offsetZ) == this)
						par5 = par1World.getBlockMetadata(par2 - dir.offsetX, par3 - dir.offsetY, par4 - dir.offsetZ) % 6;
				}
			}

		return flag + par5;
	}

	@Override
	public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest)
	{
		if (!player.capabilities.isCreativeMode && this.canHarvestBlock(player, world.getBlockMetadata(x, y, z)))
		{
			ArrayList<ItemStack> items = this.getDrops(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
			if (!world.setBlockToAir(x, y, z))
				return false;
			if (!world.isRemote)
				for (ItemStack item : items)
				{
					this.dropBlockAsItem(world, x, y, z, item);
				}

			return true;
		}
		return super.removedByPlayer(world, player, x, y, z, willHarvest);
	}

	@Override
	public void harvestBlock(World par1World, EntityPlayer par2EntityPlayer, int par3, int par4, int par5, int par6)
	{
		par2EntityPlayer.addStat(StatList.mineBlockStatArray[getIdFromBlock(this)], 1);
		par2EntityPlayer.addExhaustion(0.025F);
	}

	@Override
	public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z)
	{
		return this.getDrops(world, x, y, z, world.getBlockMetadata(x, y, z), 0).get(0);
	}

	@Override
	public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player)
	{
		return this.getDrops(world, x, y, z, world.getBlockMetadata(x, y, z), 0).get(0);
	}

	@Override
	protected ItemStack createStackedBlock(int p_149644_1_)
	{
		return new ItemStack(this.itemSpike, 1, 0);
	}

	@Override
	public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int metadata, int fortune)
	{
		ArrayList<ItemStack> ret = new ArrayList();
		Item item = this.getItemDropped(metadata, world.rand, fortune);
		ItemStack stack = new ItemStack(item, 1, this.damageDropped(metadata));
		TileEntity tile = world.getTileEntity(x, y, z);
		if (tile instanceof TileEntityEnchantedSpike)
			stack.setTagCompound(((TileEntityEnchantedSpike) tile).getEnchantmentTagList());

		ret.add(stack);
		return ret;
	}

	@Override
	public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase entity, ItemStack stack)
	{
		NBTTagList enchantments = stack.getEnchantmentTagList();
		if (enchantments != null)
		{
			int newmeta = 6 + world.getBlockMetadata(x, y, z) % 6;
			world.setBlock(x, y, z, this, newmeta, 2);
			TileEntity tile = world.getTileEntity(x, y, z);
			if (tile instanceof TileEntityEnchantedSpike)
				((TileEntityEnchantedSpike) tile).setEnchantmentTagList(enchantments);
		}

	}

	@Override
	public AxisAlignedBB getCollisionBoundingBoxFromPool(World par1World, int par2, int par3, int par4)
	{
		double h = 0.0625D;
		int side = par1World.getBlockMetadata(par2, par3, par4) % 6;
		switch (side)
		{
		case 0:
			return AxisAlignedBB.getBoundingBox((double) par2 + h, (double) par3 + h, (double) par4 + h, (double) par2 + 1.0D - h, (double) par3 + 1.0D, (double) par4 + 1.0D - h);
		case 1:
			return AxisAlignedBB.getBoundingBox((double) par2 + h, (double) par3, (double) par4 + h, (double) par2 + 1.0D - h, (double) par3 + 1.0D - h, (double) par4 + 1.0D - h);
		case 2:
			return AxisAlignedBB.getBoundingBox((double) par2 + h, (double) par3 + h, (double) par4 + h, (double) par2 + 1.0D - h, (double) par3 + 1.0D - h, (double) par4 + 1.0D);
		case 3:
			return AxisAlignedBB.getBoundingBox((double) par2 + h, (double) par3 + h, (double) par4, (double) par2 + 1.0D - h, (double) par3 + 1.0D - h, (double) par4 + 1.0D - h);
		case 4:
			return AxisAlignedBB.getBoundingBox((double) par2 + h, (double) par3 + h, (double) par4 + h, (double) par2 + 1.0D, (double) par3 + 1.0D - h, (double) par4 + 1.0D - h);
		case 5:
			return AxisAlignedBB.getBoundingBox((double) par2, (double) par3 + h, (double) par4 + h, (double) par2 + 1.0D - h, (double) par3 + 1.0D - h, (double) par4 + 1.0D - h);
		default:
			return AxisAlignedBB.getBoundingBox((double) par2 + h, (double) par3 + h, (double) par4 + h, (double) par2 + 1.0D - h, (double) par3 + 1.0D - h, (double) par4 + 1.0D - h);
		}
	}

	@Override
	public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity target)
	{
		if (!world.isRemote && world instanceof WorldServer)
		{
			FakePlayer fakeplayer = FakePlayerFactory.getMinecraft((WorldServer) world);
			if (target instanceof EntityLivingBase)
			{
				//Pa4ok
				if(!this.checkSpikeDamageDelay(((EntityLivingBase)target))) {
					return;
				}
				//

				TileEntity tile = world.getTileEntity(x, y, z);
				float damage = this.getDamageMultipliers(4.0F, tile, (EntityLivingBase) target);
				float h = ((EntityLivingBase) target).getHealth();
				boolean flag;
				if (h <= damage && !(target instanceof EntityPlayer))
					if (world.rand.nextInt(5) == 0)
						flag = this.doPlayerLastHit(world, target, tile);
					else
						flag = target.attackEntityFrom(DamageSource.cactus, 400.0F);
				else
					flag = target.attackEntityFrom(DamageSource.cactus, damage - 0.001F);

				if (flag)
				{
					this.doPostAttack(world, target, tile, x, y, z);
					if (target instanceof EntityLiving)
						try
					{
							experienceField.setInt(target, 0);
					}
					catch (IllegalAccessException var12)
					{
					}
				}

			}
		}
	}

	public void doPostAttack(World world, Entity target, TileEntity tile, int x, int y, int z)
	{
		if (tile instanceof TileEntityEnchantedSpike)
		{
			ItemStack stack = this.swordStack.copy();
			stack.setTagCompound(((TileEntityEnchantedSpike) tile).getEnchantmentTagList());
			int i = EnchantmentHelper.getEnchantmentLevel(Enchantment.knockback.effectId, stack);
			if (i > 0)
			{
				int m = world.getBlockMetadata(x, y, z) % 6;
				float dx = (float) Facing.offsetsXForSide[m];
				float dz = (float) Facing.offsetsZForSide[m];
				target.addVelocity((double) (-dx * (float) i * 0.5F), 0.1D, (double) (-dz * (float) i * 0.5F));
			}

			int j = EnchantmentHelper.getEnchantmentLevel(Enchantment.fireAspect.effectId, stack);
			if (j > 0)
				target.setFire(j * 4);

		}
	}

	public Item getSwordItem()
	{
		return Items.iron_sword;
	}

	public float getDamageMultipliers(float f, TileEntity tile, EntityLivingBase target)
	{
		if (!(tile instanceof TileEntityEnchantedSpike))
			return f;
		ItemStack swordStack = new ItemStack(this.getSwordItem(), 1, 0);
		swordStack.setTagCompound(((TileEntityEnchantedSpike) tile).getEnchantmentTagList());
		float f1 = EnchantmentHelper.func_152377_a(swordStack, target.getCreatureAttribute());
		if (f1 > 0.0F)
			f += f1;

		return f;
	}

	@Override
	public void addCollisionBoxesToList(World par1World, int par2, int par3, int par4, AxisAlignedBB par5AxisAlignedBB, List par6List, Entity par7Entity)
	{
		if (par7Entity instanceof EntityItem)
		{
			AxisAlignedBB axisalignedbb1 = AxisAlignedBB.getBoundingBox((double) par2, (double) par3, (double) par4, (double) (par2 + 1), (double) (par3 + 1), (double) (par4 + 1));
			if (axisalignedbb1 != null && par5AxisAlignedBB.intersectsWith(axisalignedbb1))
				par6List.add(axisalignedbb1);
		}
		else
			super.addCollisionBoxesToList(par1World, par2, par3, par4, par5AxisAlignedBB, par6List, par7Entity);

	}

	@Override
	public boolean isSideSolid(IBlockAccess world, int x, int y, int z, ForgeDirection side)
	{
		return world.getBlockMetadata(x, y, z) % 6 == side.getOpposite().ordinal();
	}

	@Override
	public boolean canPlaceTorchOnTop(World world, int x, int y, int z)
	{
		return world.getBlockMetadata(x, y, z) % 6 == 1 || super.canPlaceTorchOnTop(world, x, y, z);
	}

	@Override
	public boolean hasTileEntity(int metadata)
	{
		return metadata >= 6;
	}

	@Override
	public TileEntity createTileEntity(World world, int metadata)
	{
		return new TileEntityEnchantedSpike();
	}

	public boolean doPlayerLastHit(World world, Entity target, TileEntity tile)
	{
		FakePlayer fakePlayer = FakePlayerFactory.getMinecraft((WorldServer) world);

		boolean attacked = false;

		// TODO gamerforEA code start
		if (EventConfig.fastSpikeDamage)
		{
			if (!(tile instanceof TileEntityEnchantedSpike))
				return target.attackEntityFrom(DamageSource.cactus, 400);

			NBTTagCompound enchantmentTagList = ((TileEntityEnchantedSpike) tile).getEnchantmentTagList();
			if (enchantmentTagList == null || enchantmentTagList.hasNoTags())
				return target.attackEntityFrom(DamageSource.cactus, 400);

			try
			{
				ItemStack stack = this.swordStack.copy();
				stack.setTagCompound(enchantmentTagList);

				fakePlayer.setCurrentItemOrArmor(0, stack);
				boolean b = target.attackEntityFrom(DamageSource.causePlayerDamage(fakePlayer), 400.0F);

				if (target.isEntityAlive())
				{
					fakePlayer.setCurrentItemOrArmor(0, null);
					b = target.attackEntityFrom(DamageSource.cactus, 400.0F) | b;
				}

				attacked = b;
			}
			finally
			{
				fakePlayer.setCurrentItemOrArmor(0, null);
			}
		}
		// TODO gamerforEA code end
		else
			try
		{
				ItemStack stack = this.swordStack.copy();
				if (tile instanceof TileEntityEnchantedSpike)
					stack.setTagCompound(((TileEntityEnchantedSpike) tile).getEnchantmentTagList());

				fakePlayer.setCurrentItemOrArmor(0, stack);
				boolean b = target.attackEntityFrom(DamageSource.causePlayerDamage(fakePlayer), 400.0F);
				fakePlayer.setCurrentItemOrArmor(0, null);
				b = target.attackEntityFrom(DamageSource.causePlayerDamage(fakePlayer), 400.0F) | b;
				b = target.attackEntityFrom(DamageSource.cactus, 400.0F) | b;

				attacked = b;
		}
		finally
		{
			fakePlayer.setCurrentItemOrArmor(0, null);
		}

		return attacked;
	}

	@Override
	public Item getItemDropped(int p_149650_1_, Random p_149650_2_, int p_149650_3_)
	{
		return this.itemSpike;
	}

	public static class DamageSourceSpike extends EntityDamageSource
	{
		public DamageSourceSpike(String p_i1567_1_, Entity p_i1567_2_)
		{
			super(p_i1567_1_, p_i1567_2_);
		}
	}

	//Pa4ok
	protected boolean checkSpikeDamageDelay(EntityLivingBase entity)
	{
		if(EventConfig.spikeEntityDamageDelay > 0)
		{
			ExtendedEntityLivingBase props = ExtendedEntityLivingBase.get(entity);
			if(props != null) 
			{
				if(props.spikeDelay > 0) {
					props.spikeDelay--;
					return false;
				} else {
					props.spikeDelay = EventConfig.spikeEntityDamageDelay;
					return true;
				}
			}
		}

		return true;
	}
	//
}
