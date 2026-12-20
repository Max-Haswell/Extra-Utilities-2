package com.gamerforea.extrautilities;

import com.rwtema.extrautils.LogHelper;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.event.entity.player.PlayerLoggedInEvent;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Автопроверка обновлений форка по странице релизов
 * https://github.com/Max-Haswell/Extra-Utilities-2/releases.
 *
 * <p>Проверка стартует при полном запуске сервера (результат — в консоли) и
 * при входе игрока в мир (результат — в чат игроку). Запрос идёт в фоновом
 * потоке с кэшем, чтобы не блокировать сервер и не опрашивать GitHub при
 * частых входах.</p>
 */
public class UpdateChecker
{
	public static final String RELEASES_URL = "https://github.com/Max-Haswell/Extra-Utilities-2/releases";
	// GitHub отвечает на /releases/latest редиректом на /releases/tag/<тег> —
	// так получаем последний тег без API и без rate limit.
	private static final String LATEST_URL = RELEASES_URL + "/latest";
	private static final String TAG_MARKER = "/releases/tag/";
	private static final long CHECK_INTERVAL_MS = 5L * 60L * 1000L;
	private static final Object LOCK = new Object();

	private static volatile String latestTag = null;
	private static volatile long lastAttemptMs = 0L;
	private static volatile boolean inFlight = false;

	@SubscribeEvent
	public void onPlayerLoggedIn(PlayerLoggedInEvent event)
	{
		if (event.entityPlayer == null || event.entityPlayer.worldObj == null || event.entityPlayer.worldObj.isRemote)
			return;

		check(event.entityPlayer);
	}

	/** Полный запуск сервера: проверка с результатом в консоли. */
	public static void checkOnServerStarted()
	{
		check(null);
	}

	private static void check(final EntityPlayer notify)
	{
		String cached = latestTag;
		if (cached != null && System.currentTimeMillis() - lastAttemptMs < CHECK_INTERVAL_MS)
		{
			deliver(cached, notify);
			return;
		}

		synchronized (LOCK)
		{
			if (inFlight)
				return;
			inFlight = true;
		}

		Thread thread = new Thread(new Runnable()
		{
			@Override
			public void run()
			{
				refreshAndDeliver(notify);
			}
		}, "ExtraUtilsUpdateCheck");
		thread.setDaemon(true);
		thread.start();
	}

	private static void refreshAndDeliver(EntityPlayer notify)
	{
		String tag = null;
		String failure = null;
		try
		{
			tag = fetchLatestTag();
			if (tag == null)
				failure = "не удалось разобрать ответ " + LATEST_URL;
		}
		catch (IOException e)
		{
			failure = e.getMessage();
		}
		catch (Exception e)
		{
			failure = String.valueOf(e);
		}
		finally
		{
			lastAttemptMs = System.currentTimeMillis();
			if (tag != null)
				latestTag = tag;
			inFlight = false;
		}

		if (tag != null)
			deliver(tag, notify);
		else
			LogHelper.info("Проверка обновлений Extra Utilities 2 не выполнена: " + failure);
	}

	private static void deliver(String tag, EntityPlayer notify)
	{
		String current = currentVersion();
		if (!isNewer(tag, current))
		{
			if (notify == null)
				LogHelper.info("Проверка обновлений Extra Utilities 2: версия " + current + " актуальна (на GitHub — " + tag + ")");
			return;
		}

		String message = "Доступна новая версия Extra Utilities 2: " + tag + " (установлена " + current + ") — " + RELEASES_URL;
		if (notify == null)
			LogHelper.info(message);
		else
			notify.addChatComponentMessage(new ChatComponentText(message));
	}

	private static String fetchLatestTag() throws IOException
	{
		HttpURLConnection conn = (HttpURLConnection) new URL(LATEST_URL).openConnection();
		try
		{
			conn.setConnectTimeout(10000);
			conn.setReadTimeout(10000);
			conn.setInstanceFollowRedirects(true);
			conn.setRequestProperty("User-Agent", "ExtraUtilities2-UpdateChecker");

			int code = conn.getResponseCode();
			if (code < 200 || code >= 400)
				return null;

			// После редиректа: /Max-Haswell/Extra-Utilities-2/releases/tag/vNN
			String path = conn.getURL().getPath();
			int i = path.indexOf(TAG_MARKER);
			if (i < 0)
				return null;

			String tag = path.substring(i + TAG_MARKER.length());
			int slash = tag.indexOf('/');
			if (slash >= 0)
				tag = tag.substring(0, slash);

			return tag.isEmpty() ? null : tag;
		}
		finally
		{
			conn.disconnect();
		}
	}

	private static String currentVersion()
	{
		ModContainer container = Loader.instance().getIndexedModList().get("ExtraUtilities");
		if (container != null && container.getVersion() != null && !container.getVersion().isEmpty())
			return container.getVersion();

		return "unknown";
	}

	private static boolean isNewer(String latest, String current)
	{
		int a = versionNumber(latest);
		int b = versionNumber(current);
		if (a >= 0 && b >= 0)
			return a > b;

		return !latest.equalsIgnoreCase(current);
	}

	private static int versionNumber(String tag)
	{
		if (tag == null)
			return -1;

		String s = tag.trim();
		if (s.startsWith("v") || s.startsWith("V"))
			s = s.substring(1);

		try
		{
			return Integer.parseInt(s);
		}
		catch (NumberFormatException e)
		{
			return -1;
		}
	}
}
