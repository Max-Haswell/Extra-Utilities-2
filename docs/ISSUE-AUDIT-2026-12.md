# Архивный аудит `rwtema/extrautilities_old_issues`

Дата локального аудита: **2026-12-18**. Текущая ветка: `arena/37828ce3-extra-utilities-2`; поддерживаемая линия fork: Minecraft 1.7.10 / Extra Utilities 1.2.x.

## Охват

Архив получен через GitHub API с поддерживаемой пагинацией, без `--slurp`:

```text
gh api --paginate 'repos/rwtema/extrautilities_old_issues/issues?state=all&per_page=100' | jq -s 'add'
```

- Получено записей: **1858**; из них issue reports: **1855**, pull requests: **3**.
- Все записи по состоянию: open **1229**, closed **629**; closed включает **626** issue reports и **3** pull requests. Число open issue reports совпадает с размером исходного списка (~1229).
- Полный сырой ответ сохраняется локально как `audit/extrautilities_old_issues-all.json` и намеренно игнорируется Git как 10+ MB generated input; локальный `audit/issue-triage.json` также generated и ignored. Версионируемый результат — этот Markdown report.
- Детальный remediation plan для каждого из 1229 open reports: [`docs/OPEN-ISSUES-1229-PLAN-2026-12.md`](OPEN-ISSUES-1229-PLAN-2026-12.md).

## Автоматическая классификация версии

Классификация ищет явные обозначения Minecraft/Forge/версии мода в title и body. `mixed-version-evidence` не считается доказательством применимости: такие reports оставлены для ручного targeted review.

| Scope | Reports |
| current-1.7.10-line | 114 |
| mixed-version-evidence | 1 |
| other-minecraft-version | 251 |
| unspecified-version | 1489 |

## Сопоставление с текущим кодом

### Точечные патчи, ожидающие compile/runtime validation

| Issue | Вывод | Код |
| [#405](https://github.com/rwtema/extrautilities_old_issues/issues/405) | The archived NPE reaches TileEntityTradingPost.getTradePacket; the historical 1.2.12 path dereferenced a null merchant recipe list. | `src/main/java/com/rwtema/extrautils/tileentity/TileEntityTradingPost.java` |
| [#456](https://github.com/rwtema/extrautilities_old_issues/issues/456) | The archived stack is BlockBreakingRegistry.blackList; the overlay dereferences entries.get(block) without a missing-entry guard. | `src/main/java/com/rwtema/extrautils/tileentity/enderquarry/BlockBreakingRegistry.java` |
| [#494](https://github.com/rwtema/extrautilities_old_issues/issues/494) | The archived quarry NPE reaches ItemStack.getMaxStackSize through XUHelper.invInsert; the targeted patch rejects malformed/null/empty drops before that helper call, but still needs runtime confirmation. | `src/main/java/com/rwtema/extrautils/tileentity/enderquarry/TileEntityEnderQuarry.java` |
| [#652](https://github.com/rwtema/extrautilities_old_issues/issues/652) | The archived NPE reaches EventHandlerServer.captureGoldenBagDrop; the drop path now checks the event, entity, player and drops before dereferencing EntityItem. | `src/main/java/com/rwtema/extrautils/EventHandlerServer.java` |
| [#715](https://github.com/rwtema/extrautilities_old_issues/issues/715) | The reported oversized chat packet now takes a bounded readString and a readableBytes-guarded readNBT (null path, same as a missing tag) with an empty chat component fallback, while keeping the 1.2.12 overlay packet API; Forge packet linkage still needs runtime confirmation. | `src/main/java/com/rwtema/extrautils/network/XUPacketBase.java` |
| [#1800](https://github.com/rwtema/extrautilities_old_issues/issues/1800) | The hotbar number-key swap leaves ContainerFilter bound to the replaced item; slotClick, clickItemStack and canInteractWith now revalidate the current filter before writing. | `src/main/java/com/rwtema/extrautils/gui/ContainerFilter.java` |
| [#475](https://github.com/rwtema/extrautilities_old_issues/issues/475) | The archived crafting crash reaches RecipeMagicalWood.getEnchantmentLevel where Enchantment.enchantmentsList[short1] is dereferenced without a null/range check; the src copy now skips unregistered or out-of-range book enchantment ids. | `src/main/java/com/rwtema/extrautils/crafting/RecipeMagicalWood.java` |
| [#481](https://github.com/rwtema/extrautilities_old_issues/issues/481) | Statically confirmed: arrayContain compared element against a[j] (its own array) instead of b[j], so any two ore-dict items matched (filing cabinet accepted stone/sandstone/iron after cobble) and b.length>a.length could index out of bounds; the overlay TileEntityFilingCabinet now intersects a with b. | `src/main/java/com/rwtema/extrautils/tileentity/TileEntityFilingCabinet.java` |
| [#567](https://github.com/rwtema/extrautilities_old_issues/issues/567) | BlockPortal's exit branch called transferPlayerToDimension with the player's position inside the custom dimension as the overworld arrival hint, so returns landed at world spawn or at a foreign portal; the overlay now saves the clicked entry portal into player NBT and restores it before the return transfer. | `src/main/java/com/rwtema/extrautils/block/BlockPortal.java` |
| [#791](https://github.com/rwtema/extrautilities_old_issues/issues/791) | TConstruct builds material.<name> lang keys without the extrautils prefix; our en_US.lang overlay now ships stripped aliases (material.bedrockium, material.magicwood, material.unstableIngot and .ability variants) alongside the original material.extrautils.* keys. | `src/main/resources/assets/extrautils/lang/en_US.lang` |
| [#790](https://github.com/rwtema/extrautilities_old_issues/issues/790) | Statically confirmed: base_array is sized 65536 (16x16x256) but indexed with stride 128 in exactly three places while vanilla MapGenCaves/ravine carve with the standard 256 stride, shifting cave columns into a checkerboard; the overlay ChunkProviderUnderdark now uses stride 256 everywhere. | `src/main/java/com/rwtema/extrautils/worldgen/Underdark/ChunkProviderUnderdark.java` |
| [#1368](https://github.com/rwtema/extrautilities_old_issues/issues/1368) | XUHelper.isPlayerFake treated every non-exact EntityPlayerMP subclass (Galacticraft/PlayerAPI) as fake; the overlay XUHelper now treats EntityPlayerMP subclasses as real unless they are Forge FakePlayer instances (ExU's own AdvFakePlayer extends Forge FakePlayer, so its detection is preserved). | `src/main/java/com/rwtema/extrautils/helper/XUHelper.java` |
| [#411](https://github.com/rwtema/extrautilities_old_issues/issues/411) | The client drum only learns fluid changes through the description packet, but fill marked updates only on an empty->different-fluid transition and drain never called markBlockForUpdate for partial drains; the overlay TileEntityDrum now syncs every real fill and drain. | `src/main/java/com/rwtema/extrautils/tileentity/TileEntityDrum.java` |
| [#836](https://github.com/rwtema/extrautilities_old_issues/issues/836) | The in-game documentation claimed the basic cabinet only accepts the same item ID, while areCloseEnoughForBasic intentionally matches shared ore-dictionary entries; the en_US.lang documentation text now describes both rules. | `src/main/resources/assets/extrautils/lang/en_US.lang` |

Эти 14 reports имеют прямое соответствие между стеком и текущим кодовым путём. Патчи являются targeted source changes, но остаются неподтверждёнными до compile/runtime validation:

- **#405**: null `MerchantRecipeList` у совместимого merchant больше не разрывает соединение; invalid entries пропускаются, а индекс packet entries остаётся плотным.
- **#456**: отсутствующая запись в `BlockBreakingRegistry.entries` теперь означает обычный block, а не `NullPointerException` при тике Ender Quarry.
- **#494**: quarry удаляет malformed/null/empty drops до вызова `XUHelper.invInsert`, где старый stack доходил до `ItemStack.getMaxStackSize` и падал.
- **#652**: `captureGoldenBagDrop` проверяет event/entity/player/drops и null `EntityItem` до чтения `getEntityItem()`; event-ordering с SoulBound/OpenBlocks/Witchery остаётся на runtime validation.
- **#715**: `XUPacketBase.readString/readNBT` ограничены `readableBytes`, malformed chat становится пустым `ChatComponentText`; Forge 1.7.10 packet linkage не подтверждён без java.
- **#1800**: `ContainerFilter.isActiveFilter()` в `slotClick`, `clickItemStack` и `canInteractWith` не даёт stale контейнеру писать ghost entries в заменённый filter; client/server reproduction не выполнена.

### Уже закрытые кодовые пути до этого аудита

| Issue family | Текущее покрытие | Код |
| [#641](https://github.com/rwtema/extrautilities_old_issues/issues/641) | Magnum Torch registry iteration is copy-on-write in EventHandlerServer. | `src/main/java/com/rwtema/extrautils/EventHandlerServer.java` |
| [#491](https://github.com/rwtema/extrautilities_old_issues/issues/491) | PipeCrossOver has a recursion guard and bounded connection-query depth. | `src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeCrossOver.java` |
| [#426](https://github.com/rwtema/extrautilities_old_issues/issues/426) | Same crossover StackOverflow family as #491. | `src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeCrossOver.java` |
| [#536](https://github.com/rwtema/extrautilities_old_issues/issues/536) | Same crossover StackOverflow family as #491. | `src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeCrossOver.java` |
| [#457](https://github.com/rwtema/extrautilities_old_issues/issues/457) | Same crossover StackOverflow family as #491. | `src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeCrossOver.java` |
| [#759](https://github.com/rwtema/extrautilities_old_issues/issues/759) | Fluid retrieval is capped at the destination node's remaining capacity. | `src/main/java/com/rwtema/extrautils/tileentity/transfernodes/nodebuffer/FluidBufferRetrieval.java` |
| [#761](https://github.com/rwtema/extrautilities_old_issues/issues/761) | FluidBuffer now accounts for sorting-pipe deposit capacity and retains a remainder instead of losing it. | `src/main/java/com/rwtema/extrautils/tileentity/transfernodes/nodebuffer/FluidBuffer.java` |
| [#800](https://github.com/rwtema/extrautilities_old_issues/issues/800) | Collector event handling uses a per-event snapshot rather than clearing a shared ArrayList during iteration. | `src/main/java/com/rwtema/extrautils/tileentity/endercollector/CollectorHandler.java` |
| [#883](https://github.com/rwtema/extrautilities_old_issues/issues/883) | Transfer-node extraction batches markDirty calls while a buffer is being processed. | `src/main/java/com/rwtema/extrautils/tileentity/transfernodes/TileEntityTransferNode.java` |
| [#463](https://github.com/rwtema/extrautilities_old_issues/issues/463) | TileEntityGenerator already negotiates through IEnergyReceiver, which covers the reported Ender IO generator handoff; confirm with an integration fixture. | `src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java` |
| [#685](https://github.com/rwtema/extrautilities_old_issues/issues/685) | PipeFilter and PipeCrossOver already use bounded connection-query depth and a recursion guard; keep the existing coverage and add regression checks for the reported loop. | `src/main/java/com/rwtema/extrautils/tileentity/transfernodes/pipes/PipeCrossOver.java` |
| [#492](https://github.com/rwtema/extrautilities_old_issues/issues/492) | Same removed-transferBC family as #532: the crashing MJ path from ExU 1.1.x is absent from both the 1.2.12 overlay and this fork, and transmitEnergy now guards unloaded chunks with blockExists before the IEnergyReceiver handoff. | `src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java` |
| [#532](https://github.com/rwtema/extrautilities_old_issues/issues/532) | The reported Survivalist-generator crash is in transferBC (ExU 1.1.x); neither the 1.2.12 overlay nor this fork contains transferBC, and transmitEnergy guards missing tiles with blockExists before the IEnergyReceiver handoff. | `src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java` |
| [#633](https://github.com/rwtema/extrautilities_old_issues/issues/633) | Same removed-transferBC family as #532; the IC2 report hits the MJ path that no longer exists on this line. | `src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java` |
| [#835](https://github.com/rwtema/extrautilities_old_issues/issues/835) | Same removed-transferBC family as #532; generator output on this line is RF-only through IEnergyReceiver with the blockExists guard. | `src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java` |
| [#1100](https://github.com/rwtema/extrautilities_old_issues/issues/1100) | Works as designed: the FuzzyMeta flag (filter+stick recipe) still compares NBT, and the separate filter+wool recipe sets FuzzyNBT; matching enchanted bows to a plain-bow filter requires the FuzzyNBT flag, so the report is a misunderstanding, not a defect. | `src/main/java/com/rwtema/extrautils/item/ItemNodeUpgrade.java` |
| [#852](https://github.com/rwtema/extrautilities_old_issues/issues/852) | The bundled NEI (2.9.32-GTNH) reads CraftingManager.getRecipeList() live on every query (ShapedRecipeHandler), so registering recipes during preInit does not hide them from the R lookup on this stack. | `src/main/java/com/rwtema/extrautils/ExtraUtilsMod.java` |
| [#465](https://github.com/rwtema/extrautilities_old_issues/issues/465) | The 1.2.1 report does not reproduce statically: TileEntityTransferNodeEnergy.sendEnergy has a complete RF output path (simulate receiveEnergy on IEnergyReceiver, then extract exactly what was accepted, with an even split across clientele), so the output path present on this line is coherent. | `src/main/java/com/rwtema/extrautils/tileentity/transfernodes/TileEntityTransferNodeEnergy.java` |
| [#453](https://github.com/rwtema/extrautilities_old_issues/issues/453) | The flat 100,000 RF/t limit is not present in current code: both extract paths multiply transferLimit() by getMultiplier(), the nether star generator generates 40000*mult RF/t and buffers scale to 100000*mult, so the 8x/64x caps (800k/6.4M) sit above generation on this line. | `src/main/java/com/rwtema/extrautils/tileentity/generators/TileEntityGenerator.java` |
| [#1726](https://github.com/rwtema/extrautilities_old_issues/issues/1726) | The reporter links the resolution on the GregTech side (GT5-Unofficial#43); on our side provideChunk generates stone through y=253 independent of the base_array stride, so ore generation above y=128 is not blocked by Extra Utilities. | `src/main/java/com/rwtema/extrautils/worldgen/Underdark/ChunkProviderUnderdark.java` |

### Отделены как сторонняя интеграция

| Issue | Почему не принимается как ExU-only fix |
| [#452](https://github.com/rwtema/extrautilities_old_issues/issues/452) | The stack terminates in Witchery's TileEntityCauldron.fill; it needs a Witchery-compatible integration reproduction, not an ExU-only change. |
| [#1822](https://github.com/rwtema/extrautilities_old_issues/issues/1822) | The NPE originates in ChromatiCraft ProgressionManager while its tiered block is harvested by the quarry fake player. |
| [#767](https://github.com/rwtema/extrautilities_old_issues/issues/767) | Thaumcraft aspect backtrace versus ExU recipe-injection timing; the issue itself records 'no known solution' dating back to 1.2.4 and needs a minimal Thaumcraft pack to localize the first failing owner. |
| [#782](https://github.com/rwtema/extrautilities_old_issues/issues/782) | The stabilized division sigil reportedly fails only with DragonAPI and TConstruct installed; build a minimal pack with those mods before touching ItemDivisionSigil. |
| [#340](https://github.com/rwtema/extrautilities_old_issues/issues/340) | MFR harvester does not pick the fully grown ender lily; ExU1 ships no HarvestRegistry/MineFactory integration, so this needs a minimal MFR pack to decide whether ExU should register the crop or MFR should detect it. |

### Остаточные current-line candidates

После исключения targeted patches, уже покрытых и сторонних reports осталось **66** current-line candidates с высокосигнальными словами/стеками. Они не превращены автоматически в code changes: для каждого нужен runtime reproduction или полный stack trace.

| Issue | Title | Areas |
| [#162](https://github.com/rwtema/extrautilities_old_issues/issues/162) | 1.1.0c crashes on startup with TiC installed | quarry, energy-generators, filters-and-inventories |
| [#167](https://github.com/rwtema/extrautilities_old_issues/issues/167) | Cursed Earth Crashes World | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#182](https://github.com/rwtema/extrautilities_old_issues/issues/182) | [1.7.10] Crash to Desktop - Generators.  | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#184](https://github.com/rwtema/extrautilities_old_issues/issues/184) | Ender Chest autocrafting crash | quarry, transfer-nodes, energy-generators, mob-spawning, filters-and-inventories |
| [#187](https://github.com/rwtema/extrautilities_old_issues/issues/187) | Server Crashing on v1.1.0e | — |
| [#199](https://github.com/rwtema/extrautilities_old_issues/issues/199) | Crafting recipys disapearing | quarry, fluid-paths, entities-and-spikes |
| [#202](https://github.com/rwtema/extrautilities_old_issues/issues/202) | Version 1.1.0e Startup Error | quarry, energy-generators, filters-and-inventories |
| [#204](https://github.com/rwtema/extrautilities_old_issues/issues/204) | latest Thermal expansion is crashing with XU | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#217](https://github.com/rwtema/extrautilities_old_issues/issues/217) | Cursed earth not spawning mobs  | quarry, mob-spawning |
| [#218](https://github.com/rwtema/extrautilities_old_issues/issues/218) | Shift-Clicking with wrench on Drum crashes game | quarry, fluid-paths |
| [#231](https://github.com/rwtema/extrautilities_old_issues/issues/231) | Cauldron server 1.1199.01.149	1.7.10 crashing with angel ring | quarry |
| [#235](https://github.com/rwtema/extrautilities_old_issues/issues/235) | Crash client sometimes after second login on server | quarry, energy-generators, mob-spawning, entities-and-spikes, filters-and-inventories |
| [#239](https://github.com/rwtema/extrautilities_old_issues/issues/239) | [1.1.0g] Mod sorting problem...again | quarry, energy-generators |
| [#249](https://github.com/rwtema/extrautilities_old_issues/issues/249) | ExU 1.1.0g | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#261](https://github.com/rwtema/extrautilities_old_issues/issues/261) | Crash with mod Carpenter's Blocks | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#276](https://github.com/rwtema/extrautilities_old_issues/issues/276) | Pipe Jacket Crash | quarry |
| [#317](https://github.com/rwtema/extrautilities_old_issues/issues/317) | Crashing when     B:MicroBlocksEnabled=false | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#332](https://github.com/rwtema/extrautilities_old_issues/issues/332) | Server crash with ExtraUtilities | — |
| [#344](https://github.com/rwtema/extrautilities_old_issues/issues/344) | Advanced Filing Cabinet crash | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#353](https://github.com/rwtema/extrautilities_old_issues/issues/353) | Extra Utitlities Causing Crash When Used With Ex Astris | quarry, energy-generators, filters-and-inventories |
| [#386](https://github.com/rwtema/extrautilities_old_issues/issues/386) | crash: probably with some nei plugins | quarry, energy-generators, filters-and-inventories |
| [#409](https://github.com/rwtema/extrautilities_old_issues/issues/409) | Ender transmitter/ reciever not working | quarry, fluid-paths, energy-generators |
| [#435](https://github.com/rwtema/extrautilities_old_issues/issues/435) | Energy pipe don't connect to ThermalExpansion machines | energy-generators |
| [#451](https://github.com/rwtema/extrautilities_old_issues/issues/451) | Transfer pipe crash at the bottom of the world | quarry, transfer-nodes |
| [#454](https://github.com/rwtema/extrautilities_old_issues/issues/454) | Can't craft a Transfer Node (energy) | quarry, transfer-nodes, energy-generators |
| [#470](https://github.com/rwtema/extrautilities_old_issues/issues/470) | Odd traceback suddenly appearing in my logs | quarry, energy-generators |
| [#472](https://github.com/rwtema/extrautilities_old_issues/issues/472) | Sound Muffler causes client crash | — |
| [#489](https://github.com/rwtema/extrautilities_old_issues/issues/489) | Diamond spikes killing specific Infernal Mobs causes crash | entities-and-spikes |
| [#490](https://github.com/rwtema/extrautilities_old_issues/issues/490) | Issue on launch- extra utilities 1.2.1 | quarry |
| [#497](https://github.com/rwtema/extrautilities_old_issues/issues/497) | Crash extra utilities 1.7.10 in my pack | quarry, energy-generators, entities-and-spikes, filters-and-inventories |
| [#499](https://github.com/rwtema/extrautilities_old_issues/issues/499) | crash game 2 sec after lauching | quarry, transfer-nodes, energy-generators, filters-and-inventories |
| [#520](https://github.com/rwtema/extrautilities_old_issues/issues/520) | Crash with ExtraTic 1.0.3 | quarry, energy-generators, filters-and-inventories |
| [#549](https://github.com/rwtema/extrautilities_old_issues/issues/549) | Pipe crash? | quarry, transfer-nodes, energy-generators, mob-spawning, filters-and-inventories |
| [#550](https://github.com/rwtema/extrautilities_old_issues/issues/550) | Crash on startup with EnderIO build 365 | quarry, energy-generators, filters-and-inventories |
| [#555](https://github.com/rwtema/extrautilities_old_issues/issues/555) | QED is making me crash | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#561](https://github.com/rwtema/extrautilities_old_issues/issues/561) | ExtraUtilities - 1.2.4 - Crash on loading | quarry, energy-generators, filters-and-inventories |
| [#571](https://github.com/rwtema/extrautilities_old_issues/issues/571) | Unknown Reason Crash on Startup | quarry, fluid-paths, energy-generators, mob-spawning, filters-and-inventories |
| [#575](https://github.com/rwtema/extrautilities_old_issues/issues/575) | nvm this you can close it found out its fixed in new virssion | quarry, fluid-paths, energy-generators, mob-spawning, entities-and-spikes, filters-and-inventories |
| [#579](https://github.com/rwtema/extrautilities_old_issues/issues/579) | crashing when searching in tablet from projecte  | quarry, energy-generators, mob-spawning, entities-and-spikes, filters-and-inventories |
| [#590](https://github.com/rwtema/extrautilities_old_issues/issues/590) | java.lang.NoSuchMethodError: | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#592](https://github.com/rwtema/extrautilities_old_issues/issues/592) | NPE when run aside Thaumcraft | quarry, fluid-paths, energy-generators, mob-spawning, filters-and-inventories |
| [#593](https://github.com/rwtema/extrautilities_old_issues/issues/593) | Crash with ExU + EnderIO + NEI | — |
| [#595](https://github.com/rwtema/extrautilities_old_issues/issues/595) | cursed earth stops spawing after 4 mobs | quarry, mob-spawning |
| [#599](https://github.com/rwtema/extrautilities_old_issues/issues/599) | ExU Crash Report / Needs help  | quarry, transfer-nodes, energy-generators, mob-spawning, filters-and-inventories |
| [#601](https://github.com/rwtema/extrautilities_old_issues/issues/601) | Duplication bug with nodes when they are moved     | filters-and-inventories |
| [#613](https://github.com/rwtema/extrautilities_old_issues/issues/613) | Client and Server Crash with "Enchant Changer" Mod | quarry, energy-generators, filters-and-inventories |
| [#619](https://github.com/rwtema/extrautilities_old_issues/issues/619) | Watering Can Crash  | quarry, energy-generators, mob-spawning, trading-post, filters-and-inventories |
| [#639](https://github.com/rwtema/extrautilities_old_issues/issues/639) | IncompatibleClassChangeError with CodeChicken microblocks. | quarry |
| [#640](https://github.com/rwtema/extrautilities_old_issues/issues/640) | A problem with Forge Multipart. | quarry, fluid-paths, energy-generators, mob-spawning, filters-and-inventories |
| [#651](https://github.com/rwtema/extrautilities_old_issues/issues/651) | Crashing when using extra utilities 1.2.6 and tinkers construct 1.8.5 | — |
| [#655](https://github.com/rwtema/extrautilities_old_issues/issues/655) | Cursed Earth spawn light | mob-spawning |
| [#663](https://github.com/rwtema/extrautilities_old_issues/issues/663) | Crash client. | quarry, energy-generators, filters-and-inventories |
| [#673](https://github.com/rwtema/extrautilities_old_issues/issues/673) | Crash with Thermal Dynamics Servos on 1.2.8 | quarry, fluid-paths, energy-generators, mob-spawning, filters-and-inventories |
| [#700](https://github.com/rwtema/extrautilities_old_issues/issues/700) | PacketTempChat$1 Error on client login to server. | quarry, fluid-paths, energy-generators, filters-and-inventories |
| [#701](https://github.com/rwtema/extrautilities_old_issues/issues/701) | Weird crash involving fleeceColorTable, which returned no helpful results from a google search. | quarry, energy-generators, filters-and-inventories |
| [#714](https://github.com/rwtema/extrautilities_old_issues/issues/714) | Game crashs when extra utilities mixs with thaumcraft when Gregtech is installed | quarry, energy-generators, filters-and-inventories |
| [#734](https://github.com/rwtema/extrautilities_old_issues/issues/734) | Extra Utilities 1.2.11 crash | quarry |
| [#763](https://github.com/rwtema/extrautilities_old_issues/issues/763) | Crash about Extra Utilities | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#774](https://github.com/rwtema/extrautilities_old_issues/issues/774) | Custom Modpack crashing on startup | quarry, energy-generators, filters-and-inventories |
| [#857](https://github.com/rwtema/extrautilities_old_issues/issues/857) | IllegalStateException | quarry, energy-generators |
| [#916](https://github.com/rwtema/extrautilities_old_issues/issues/916) | Ender Quarry Getting stuck on Graphite ore from High Pressure Tanks | quarry, fluid-paths, energy-generators, filters-and-inventories |
| [#954](https://github.com/rwtema/extrautilities_old_issues/issues/954) | Extra Utilities 1.2.12 + ThaumCraft 4.2.3.5 Game Crash MC 1.7.10 (Crosspost with ThaumCraft) | quarry, fluid-paths, energy-generators, filters-and-inventories |
| [#988](https://github.com/rwtema/extrautilities_old_issues/issues/988) | [1.7.10] Angel Ring is not working | — |
| [#996](https://github.com/rwtema/extrautilities_old_issues/issues/996) | Transfer Node Render Crash | quarry, transfer-nodes |
| [#1456](https://github.com/rwtema/extrautilities_old_issues/issues/1456) | Fluid Void (Delete) Bug [MC 1.7.10] [Forge10.13.4.1614] [ExU 1.2.12] [TiCon 1.8.8] | transfer-nodes, fluid-paths, energy-generators |
| [#1697](https://github.com/rwtema/extrautilities_old_issues/issues/1697) | Minecraft Carpenter's Blocks Mod (1.7.10) Crash | quarry, energy-generators, mob-spawning, filters-and-inventories |

## Итоговая статистика triage

| Classification | Reports |
| already-fixed | 20 |
| current-line-candidate-needs-reproduction | 66 |
| current-line-low-signal | 15 |
| feature-or-design-request | 152 |
| feature-or-design-review | 2 |
| mixed-version-needs-triage | 1 |
| other-minecraft-version | 256 |
| request-reproduction-details | 9 |
| targeted-patch-needs-validation | 14 |
| third-party-integration | 5 |
| unspecified-version-needs-triage | 1314 |
| version-gate | 1 |

Наиболее часто затронутые области по всему архиву:

quarry: 604, energy-generators: 504, filters-and-inventories: 314, mob-spawning: 193, transfer-nodes: 186, fluid-paths: 169, entities-and-spikes: 71, trading-post: 29

## Ограничения проверки

- В окружении нет `java`/`javac`, поэтому Gradle/Minecraft integration test не запускался; выполнены статические проверки исходников и синтетические regression checks.
- Reports, где stack заканчивается в другом моде, не считаются подтверждением дефекта fork без совместного reproduction.
- `unspecified-version-needs-triage` и `current-line-candidate-needs-reproduction` намеренно не скрываются и не исправляются по одному тексту issue.
