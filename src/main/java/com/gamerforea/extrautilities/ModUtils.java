package com.gamerforea.extrautilities;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import java.util.UUID;

public final class ModUtils
{
	public static final GameProfile profile = new GameProfile(UUID.fromString("213134b3-66f4-4c24-8182-486a13bab901"), "[ExtraUtilities]");
	public static FakePlayer getModFake(World world)
	{
		// EventHelper owns a world/profile cache. Never reuse one fake player
		// by mutating its world: a machine can run in several dimensions.
		return EventHelperHooks.getFake(world, profile);
	}

	public static void init()
	{
		EventConfig.init();
		FixEventHandler.init();
	}
}