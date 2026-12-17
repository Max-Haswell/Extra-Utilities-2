package com.gamerforea.extrautilities;

import com.gamerforea.eventhelper.fake.FakePlayerContainer;
import com.gamerforea.eventhelper.fake.FakePlayerContainerTileEntity;
import com.gamerforea.eventhelper.util.EventUtils;
import com.gamerforea.eventhelper.util.FastUtils;
import com.mojang.authlib.GameProfile;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.util.FakePlayer;

/** Server implementation of the optional/common EventHelper bridge. */
public final class EventHelperHooks
{
    private EventHelperHooks()
    {
    }

    public static Configuration getConfig(String name)
    {
        return FastUtils.getConfig(name);
    }

    public static FakePlayer getFake(World world, GameProfile profile)
    {
        return FastUtils.getFake(world, profile);
    }

    public static boolean cantBreak(EntityPlayer player, int x, int y, int z)
    {
        return EventUtils.cantBreak(player, x, y, z);
    }

    public static boolean cantDamage(Entity attacker, Entity victim)
    {
        return EventUtils.cantDamage(attacker, victim);
    }

    public static boolean isInPrivate(World world, int x, int y, int z)
    {
        return EventUtils.isInPrivate(world, x, y, z);
    }

    public static Object createContainer(GameProfile profile, TileEntity tile)
    {
        return new FakePlayerContainerTileEntity(profile, tile);
    }

    public static void setProfile(Object container, GameProfile profile)
    {
        if (container != null)
            ((FakePlayerContainer) container).setProfile(profile);
    }

    public static boolean cantBreak(Object container, int x, int y, int z)
    {
        return container != null && ((FakePlayerContainer) container).cantBreak(x, y, z);
    }

    public static void readFromNBT(Object container, NBTTagCompound nbt)
    {
        if (container != null)
            ((FakePlayerContainer) container).readFromNBT(nbt);
    }

    public static void writeToNBT(Object container, NBTTagCompound nbt)
    {
        if (container != null)
            ((FakePlayerContainer) container).writeToNBT(nbt);
    }
}
