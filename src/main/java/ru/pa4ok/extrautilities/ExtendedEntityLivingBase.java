package ru.pa4ok.extrautilities;

import com.rwtema.extrautils.ExtraUtilsMod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;

public class ExtendedEntityLivingBase implements IExtendedEntityProperties
{
	public static final String EXT_PROP_NAME = ExtraUtilsMod.modId + "_EntityLivingBase";
	private final EntityLivingBase entity;

	public int spikeDelay = 0;
	
	@Override
	public void init(Entity entity, World world) {}
	
	public ExtendedEntityLivingBase(EntityLivingBase entity)
	{
		this.entity = entity;
	}
	
	@Override
	public void saveNBTData(NBTTagCompound nbt) 
	{
		NBTTagCompound props = new NBTTagCompound();
		props.setInteger("spikeDelay", spikeDelay);
		nbt.setTag(EXT_PROP_NAME, props);
	}

	@Override
	public void loadNBTData(NBTTagCompound nbt) 
	{
		NBTTagCompound props = (NBTTagCompound)nbt.getTag(EXT_PROP_NAME);
		if(props != null) {
			spikeDelay = props.getInteger("spikeDelay");
		}
	}
	
	public static final void register(EntityLivingBase entity)
	{
		entity.registerExtendedProperties(ExtendedEntityLivingBase.EXT_PROP_NAME, new ExtendedEntityLivingBase(entity));
	}
	
	public static final ExtendedEntityLivingBase get(EntityLivingBase entity)
	{
		return (ExtendedEntityLivingBase)entity.getExtendedProperties(EXT_PROP_NAME);
	}
}
