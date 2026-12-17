package com.gamerforea.extrautilities;

import com.rwtema.extrautils.item.ItemSoul;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gnu.trove.iterator.TLongIterator;
import gnu.trove.list.TLongList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.util.concurrent.TimeUnit;

public final class FixEventHandler
{
	private FixEventHandler()
	{
	}

	public static void init()
	{
		FixEventHandler handler = new FixEventHandler();
		FMLCommonHandler.instance().bus().register(handler);
		MinecraftForge.EVENT_BUS.register(handler);
	}

	@SubscribeEvent
	public void onEntityConstruct(EntityEvent.EntityConstructing event)
	{
		if (event.entity instanceof EntityPlayer)
			ExtendedPlayer.register((EntityPlayer) event.entity);
	}

	@SubscribeEvent
	public void onPlayerClone(PlayerEvent.Clone event)
	{
		ExtendedPlayer.get(event.entityPlayer).cloneFrom(ExtendedPlayer.get(event.original));
	}

	@SubscribeEvent
	public void onPlayerJoin(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event)
	{
		long soulRestorationTime = TimeUnit.MINUTES.toMillis(EventConfig.soulRestorationTime);
		if (soulRestorationTime > 0)
		{
			EntityPlayer player = event.player;
			ExtendedPlayer extendedPlayer = ExtendedPlayer.get(player);
			TLongList soulDamageTimeList = extendedPlayer.getSoulDamageTimeList();
			if (!soulDamageTimeList.isEmpty())
			{
				boolean soulRestored = false;

				long currentTime = System.currentTimeMillis();
				for (TLongIterator iterator = soulDamageTimeList.iterator(); iterator.hasNext(); )
				{
					long soulDamageTime = iterator.next();
					if (currentTime - soulDamageTime >= soulRestorationTime)
					{
						iterator.remove();
						if (ItemSoul.restoreSoul(player))
							soulRestored = true;
					}
				}

				if (soulRestored)
					player.addChatComponentMessage(new ChatComponentText("You feel strangely refreshed (+10% Max Health)"));
			}
		}
	}
}
