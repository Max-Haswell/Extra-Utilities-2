package com.rwtema.extrautils.tileentity.endercollector;

import com.rwtema.extrautils.EventHandlerEntityItemStealer;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.WeakHashMap;

public class CollectorHandler
{
	public static final WeakHashMap<World, WeakHashMap<TileEnderCollector, Object>> map = new WeakHashMap<>();
	public static CollectorHandler INSTANCE = new CollectorHandler();
	public static boolean dontCollect;
	private static final ArrayList<TileEnderCollector> collectors = new ArrayList<>(1);

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onEntityJoinWorld(EntityJoinWorldEvent event)
	{
		if (!event.entity.worldObj.isRemote)
			if (!dontCollect)
				if (!map.isEmpty())
				{
					WeakHashMap<TileEnderCollector, Object> map = CollectorHandler.map.get(event.entity.worldObj);
					if (map != null && !map.isEmpty())
					{
						Entity entity = event.entity;
						if (EventHandlerEntityItemStealer.isEntityItem(entity.getClass()))
						{
							ItemStack stack = entity.getDataWatcher().getWatchableObjectItemStack(10);
							if (stack != null)
							{
								// TODO gamerforEA code replace, old code:
								// collectors.clear();
								ArrayList<TileEnderCollector> collectors = new ArrayList<>();
								// TODO gamerforEA code end

								for (TileEnderCollector tileEnderCollector : map.keySet())
								{
									if (tileEnderCollector.inRange(entity))
										collectors.add(tileEnderCollector);
								}

								if (!collectors.isEmpty())
								{
									if (collectors.size() == 1)
										collectors.get(0).grabEntity((EntityItem) entity);
									else
									{
										Collections.shuffle(collectors);
										EntityItem entityItem = (EntityItem) entity;

										for (TileEnderCollector collector : collectors)
										{
											collector.grabEntity(entityItem);
											if (entity.isDead)
												break;
										}
									}

									// TODO gamerforEA code clear:
									// collectors.clear();

									if (entity.isDead)
										event.setCanceled(true);

								}
							}
						}
					}
				}
	}

	public static void register(TileEnderCollector tile)
	{
		World worldObj = tile.getWorldObj();
		if (worldObj != null && !worldObj.isRemote)
			getWorldMap(tile).put(tile, null);
	}

	public static void unregister(TileEnderCollector tile)
	{
		World worldObj = tile.getWorldObj();
		if (worldObj != null && !worldObj.isRemote)
			getWorldMap(tile).remove(tile);
	}

	public static WeakHashMap<TileEnderCollector, Object> getWorldMap(TileEnderCollector tile)
	{
		return map.computeIfAbsent(tile.getWorldObj(), k -> new WeakHashMap<>());
	}

	static
	{
		MinecraftForge.EVENT_BUS.register(INSTANCE);
	}
}
