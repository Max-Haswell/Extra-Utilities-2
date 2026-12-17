package com.gamerforea.extrautilities;

import com.google.common.base.Preconditions;
import com.google.common.primitives.Longs;
import gnu.trove.list.TLongList;
import gnu.trove.list.array.TLongArrayList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagByteArray;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.util.Constants;

import java.util.Arrays;

public final class ExtendedPlayer implements IExtendedEntityProperties
{
	private static final String PROPERTY_NAME = "ExtraUtilitiesProperties";
	private static final String NBT_SOUL_DAMAGE_TIME_LIST = "SoulDamageTimeList";
	private final TLongList soulDamageTimeList = new TLongArrayList();

	@Override
	public void saveNBTData(NBTTagCompound compound)
	{
		if (!this.soulDamageTimeList.isEmpty())
		{
			/*NBTTagList list = new NBTTagList();
			for (int i = 0; i < this.soulDamageTimeList.size(); i++)
			{
				list.appendTag(new NBTTagLong(this.soulDamageTimeList.get(i)));
			}*/
			int size = this.soulDamageTimeList.size();
			byte[] bytes = new byte[size * Longs.BYTES];
			for (int i = 0; i < size; i++)
			{
				byte[] longBytes = Longs.toByteArray(this.soulDamageTimeList.get(i));
				System.arraycopy(longBytes, 0, bytes, i * Longs.BYTES, Longs.BYTES);
			}
			NBTTagByteArray list = new NBTTagByteArray(bytes);
			compound.setTag(NBT_SOUL_DAMAGE_TIME_LIST, list);
		}
	}

	@Override
	public void loadNBTData(NBTTagCompound compound)
	{
		this.soulDamageTimeList.clear();
		/*if (compound.hasKey(NBT_SOUL_DAMAGE_TIME_LIST, Constants.NBT.TAG_LIST))
		{
			NBTTagList list = compound.getTagList(NBT_SOUL_DAMAGE_TIME_LIST, Constants.NBT.TAG_LONG);
			for (int i = 0; i < list.tagCount(); i++)
			{
				soulDamageTimeList.add();
			}
		}*/
		if (compound.hasKey(NBT_SOUL_DAMAGE_TIME_LIST, Constants.NBT.TAG_BYTE_ARRAY))
		{
			byte[] bytes = compound.getByteArray(NBT_SOUL_DAMAGE_TIME_LIST);
			int size = MathHelper.floor_float((float) bytes.length / Longs.BYTES);
			for (int i = 0; i < size; i++)
			{
				byte[] longBytes = Arrays.copyOfRange(bytes, i * Longs.BYTES, (i + 1) * Longs.BYTES);
				this.soulDamageTimeList.add(Longs.fromByteArray(longBytes));
			}
		}
	}

	@Override
	public void init(Entity entity, World world)
	{
	}

	public void cloneFrom(ExtendedPlayer oldExtendedPlayer)
	{
		if (oldExtendedPlayer == this)
			return;
		this.soulDamageTimeList.clear();
		this.soulDamageTimeList.addAll(oldExtendedPlayer.soulDamageTimeList);
	}

	public TLongList getSoulDamageTimeList()
	{
		return this.soulDamageTimeList;
	}

	public static ExtendedPlayer register(EntityPlayer player)
	{
		ExtendedPlayer extendedPlayer = (ExtendedPlayer) player.getExtendedProperties(PROPERTY_NAME);
		if (extendedPlayer == null)
		{
			extendedPlayer = new ExtendedPlayer();
			player.registerExtendedProperties(PROPERTY_NAME, extendedPlayer);
		}
		return extendedPlayer;
	}

	public static ExtendedPlayer get(EntityPlayer player)
	{
		return (ExtendedPlayer) Preconditions.checkNotNull(player.getExtendedProperties(PROPERTY_NAME), PROPERTY_NAME + " is not registered for player " + player.getCommandSenderName());
	}
}
