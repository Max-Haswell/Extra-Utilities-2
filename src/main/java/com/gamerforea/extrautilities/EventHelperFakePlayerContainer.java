package com.gamerforea.extrautilities;

import com.mojang.authlib.GameProfile;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

/**
 * Optional EventHelper-backed owner container used by server-side machines.
 *
 * <p>The common Extra Utilities classes must also be loadable by a client that
 * does not install EventHelper.  The side-specific {@link EventHelperHooks}
 * implementation therefore owns the actual EventHelper object, while this
 * small wrapper keeps that class out of the common field signatures.</p>
 */
public final class EventHelperFakePlayerContainer
{
    private final Object delegate;

    public EventHelperFakePlayerContainer(GameProfile profile, TileEntity tile)
    {
        this.delegate = EventHelperHooks.createContainer(profile, tile);
    }

    public void setProfile(GameProfile profile)
    {
        EventHelperHooks.setProfile(this.delegate, profile);
    }

    public boolean cantBreak(int x, int y, int z)
    {
        return EventHelperHooks.cantBreak(this.delegate, x, y, z);
    }

    public void readFromNBT(NBTTagCompound nbt)
    {
        EventHelperHooks.readFromNBT(this.delegate, nbt);
    }

    public void writeToNBT(NBTTagCompound nbt)
    {
        EventHelperHooks.writeToNBT(this.delegate, nbt);
    }
}
