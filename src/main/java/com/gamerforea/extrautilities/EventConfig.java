package com.gamerforea.extrautilities;

import com.google.common.collect.Sets;
import com.rwtema.extrautils.LogHelper;
import net.minecraft.entity.Entity;
import net.minecraftforge.common.config.Configuration;

import java.util.Set;

import static net.minecraftforge.common.config.Configuration.CATEGORY_GENERAL;

public final class EventConfig
{
	private static final String CATEGORY_ENERGY = "energy";
	private static final String CATEGORY_OTHER = "other";

	public static final Set<Class<? extends Entity>> goldenLassoBlackList = Sets.newHashSet();
	public static final Set<Class<? extends Entity>> cursedEarthBlackList = Sets.newHashSet();
	public static final Set<String> quarryWorldWhiteList = Sets.newHashSet();

	public static int enderQuarryMaxSize = 64;
	public static boolean enderQuarryOnlyPrivate = false;
	public static boolean enderPumpOnlyPrivate = false;

	public static boolean enderPumpChunkLoading = true;
	public static boolean enderQuarryChunkLoading = true;

	public static boolean skipTicksTransferNode = false;
	public static int skipTicksAmountTransferNode = 1;

	public static boolean cursedEarthSpreading = true;
	public static boolean kikokuBypassArmor = true;

	public static String siegeWorldName = "DIM1";
	public static boolean disableSigilStack = false;

	public static int maxNodeUpgradeCount = Integer.MAX_VALUE;

	public static float toIC2Multiplier = 0.25F;
	public static float fromIC2Multiplier = 4;

	public static int soulRestorationTime = 0;

	public static boolean fastSpikeDamage = true;

	//Pa4ok
	public static boolean disableCursedEarth = true;
	public static int spikeEntityDamageDelay = 10;
	//

	private static boolean initialized;

	public static void init()
	{
		if (initialized)
			return;

		try
		{
			try
			{
				goldenLassoBlackList.add((Class<? extends Entity>) Class.forName("noppes.npcs.entity.EntityNPCInterface"));
			}
			catch (Throwable ignored)
			{
			}

			Configuration cfg = EventHelperHooks.getConfig("ExtraUtilities");
			String c = CATEGORY_GENERAL;
			readClassSet(cfg, "goldenLassoBlackList", c, "Чёрный список сущностей для Золотого лассо", goldenLassoBlackList, Entity.class);
			readClassSet(cfg, "cursedEarthBlackList", c, "Чёрный список сущностей для Проклятой земли", cursedEarthBlackList, Entity.class);
			readStringSet(cfg, "quarryWorldWhiteList", c, "Белый список миров для Карьера (если пустой, то разрешены все миры)", quarryWorldWhiteList);

			enderQuarryMaxSize = cfg.getInt("enderQuarryMaxSize", c, enderQuarryMaxSize, 3, Integer.MAX_VALUE, "Максимальный размер Карьера Края");
			enderQuarryOnlyPrivate = cfg.getBoolean("enderQuarryOnlyPrivate", c, enderQuarryOnlyPrivate, "Карьер может работать только в привате владельца");
			enderPumpOnlyPrivate = cfg.getBoolean("enderPumpOnlyPrivate", c, enderPumpOnlyPrivate, "Помпа может работать только в привате владельца");

			enderPumpChunkLoading = cfg.getBoolean("enderPumpChunkLoading", c, enderPumpChunkLoading, "Прогрузка чанков Помпой");
			enderQuarryChunkLoading = cfg.getBoolean("enderQuarryChunkLoading", c, enderQuarryChunkLoading, "Прогрузка чанков Карьером Края");

			skipTicksTransferNode = cfg.getBoolean("skipTicksTransferNode", c, skipTicksTransferNode, "Пропускать тики при обработке сетей труб");
			skipTicksAmountTransferNode = cfg.getInt("skipTicksAmountTransferNode", c, skipTicksAmountTransferNode, 1, Integer.MAX_VALUE, "Количество пропускаемых тиков");

			cursedEarthSpreading = cfg.getBoolean("cursedEarthSpreadingNode", c, cursedEarthSpreading, "Распространение Проклятой земли");
			kikokuBypassArmor = cfg.getBoolean("kikokuBypassArmor", c, kikokuBypassArmor, "Включить игнорирование брони Kikoku");

			siegeWorldName = cfg.getString("siegeWorldName", c, siegeWorldName, "Игровой мир, в котором проводится ритуал стабилизации Сигила деления");
			disableSigilStack = cfg.getBoolean("disableSigilStack", c, disableSigilStack, "Выключить работу со стаками для Сигила деления");

			maxNodeUpgradeCount = cfg.getInt("maxNodeUpgradeCount", c, maxNodeUpgradeCount, 0, Integer.MAX_VALUE, "Максимальный количество улучшений у Узлах передачи");

			toIC2Multiplier = cfg.getFloat("toIC2Multiplier", CATEGORY_ENERGY, toIC2Multiplier, 0, Float.MAX_VALUE, "Коэффициент при конвертации энергии RF в EU");
			fromIC2Multiplier = cfg.getFloat("fromIC2Multiplier", CATEGORY_ENERGY, fromIC2Multiplier, 0, Float.MAX_VALUE, "Коэффициент при конвертации энергии EU в RF");

			soulRestorationTime = cfg.getInt("soulRestorationTime", CATEGORY_OTHER, soulRestorationTime, 0, Integer.MAX_VALUE, "Время восстановления здоровья после крафта Фрагмента души (в минутах) (0 - выключено)");

			fastSpikeDamage = cfg.getBoolean("fastSpikeDamage", c, fastSpikeDamage, "Быстрое нанесение урона шипами (повышает производительность, но отключает некоторые проверки)");

			//Pa4ok
			disableCursedEarth = cfg.getBoolean("disableCursedEarth", c, disableCursedEarth, "[Pa4ok] Полностью отключить проклятую землю (та что уже стоит превратится в обычную)");
			spikeEntityDamageDelay = cfg.getInt("spikeEntityDamageDelay", c, spikeEntityDamageDelay, 0, Integer.MAX_VALUE, "[Pa4ok] Задержка для каждой ентити между нанесением урона шипами");
			//
			
			cfg.save();
			initialized = true;
		}
		catch (Exception exception)
		{
			LogHelper.errorThrowable("Failed to load ExtraUtilities event config; using default values", exception);
		}
	}

	public static <T> boolean inList(Set<Class<? extends T>> blackList, T instance)
	{
		if (instance == null)
			return false;
		for (Class<? extends T> classInList : blackList)
		{
			if (classInList.isInstance(instance))
				return true;
		}
		return false;
	}

	public static <T> boolean inList(Set<Class<? extends T>> blackList, Class<? extends T> clazz)
	{
		if (clazz == null)
			return false;
		for (Class<? extends T> classInList : blackList)
		{
			if (classInList.isAssignableFrom(clazz))
				return true;
		}
		return false;
	}

	private static <T> void readClassSet(Configuration cfg, String name, String category, String comment, Set<Class<? extends T>> def, Class<? extends T> rootClass)
	{
		Set<String> names = Sets.newHashSet();
		for (Class<?> clazz : def)
		{
			names.add(clazz.getName());
		}
		readStringSet(cfg, name, category, comment, names);

		def.clear();
		for (String className : names)
		{
			try
			{
				Class<?> clazz = Class.forName(className);
				if (rootClass.isAssignableFrom(clazz))
					def.add((Class<T>) clazz);
			}
			catch (ClassNotFoundException ignored)
			{
			}
		}
	}

	private static void readStringSet(Configuration cfg, String name, String category, String comment, Set<String> def)
	{
		Set<String> temp = getStringSet(cfg, name, category, comment, def);
		def.clear();
		def.addAll(temp);
	}

	private static Set<String> getStringSet(Configuration cfg, String name, String category, String comment, Set<String> def)
	{
		return getStringSet(cfg, name, category, comment, def.toArray(new String[0]));
	}

	private static Set<String> getStringSet(Configuration cfg, String name, String category, String comment, String... def)
	{
		return Sets.newHashSet(cfg.getStringList(name, category, def, comment));
	}

	static
	{
		init();
	}
}