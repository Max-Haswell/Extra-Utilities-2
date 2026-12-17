package com.gamerforea.extrautilities;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.util.FakePlayer;

import java.io.File;

/** Client implementation: Extra Utilities remains usable without EventHelper. */
public final class EventHelperHooks
{
    private EventHelperHooks()
    {
    }

    public static Configuration getConfig(String name)
    {
        Configuration cfg = new Configuration(new File("config", name + ".cfg"));
        cfg.load();
        return cfg;
    }

    public static FakePlayer getFake(World world, GameProfile profile)
    {
        // This method is only used by server-side machine ownership code.  Do
        // not initialize EventHelper (or a fake player) on a client.
        return null;
    }

    public static boolean cantBreak(EntityPlayer player, int x, int y, int z)
    {
        return false;
    }

    public static boolean cantDamage(Entity attacker, Entity victim)
    {
        return false;
    }

    public static boolean isInPrivate(World world, int x, int y, int z)
    {
        return false;
    }

    public static Object createContainer(GameProfile profile, TileEntity tile)
    {
        return null;
    }

    public static void setProfile(Object container, GameProfile profile)
    {
    }

    public static boolean cantBreak(Object container, int x, int y, int z)
    {
        return false;
    }

    public static void readFromNBT(Object container, NBTTagCompound nbt)
    {
    }

    public static void writeToNBT(Object container, NBTTagCompound nbt)
    {
    }
}
