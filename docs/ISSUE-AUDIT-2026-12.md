# Архивный аудит `rwtema/extrautilities_old_issues`

Дата локального аудита: **2026-12-17**. Текущая ветка: `arena/37828ce3-extra-utilities-2`; поддерживаемая линия fork: Minecraft 1.7.10 / Extra Utilities 1.2.x.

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
| current-1.7.10-line | 235 |
| mixed-version-evidence | 110 |
| other-minecraft-version | 637 |
| unspecified-version | 873 |

## Сопоставление с текущим кодом

### Точечные патчи, ожидающие compile/runtime validation

| Issue | Вывод | Код |
| [#405](https://github.com/rwtema/extrautilities_old_issues/issues/405) | The archived NPE reaches TileEntityTradingPost.getTradePacket; the 1.2.12 overlay still dereferences a null merchant recipe list. | `src/main/java/com/rwtema/extrautils/tileentity/TileEntityTradingPost.java` |
| [#456](https://github.com/rwtema/extrautilities_old_issues/issues/456) | The archived stack is BlockBreakingRegistry.blackList; the overlay dereferences entries.get(block) without a missing-entry guard. | `src/main/java/com/rwtema/extrautils/tileentity/enderquarry/BlockBreakingRegistry.java` |
| [#494](https://github.com/rwtema/extrautilities_old_issues/issues/494) | The archived quarry NPE reaches ItemStack.getMaxStackSize through XUHelper.invInsert; the targeted patch rejects malformed/null/empty drops before that helper call, but still needs runtime confirmation. | `src/main/java/com/rwtema/extrautils/tileentity/enderquarry/TileEntityEnderQuarry.java` |

Эти три reports имеют прямое соответствие между стеком и текущим кодовым путём. Патчи являются targeted source changes, но остаются неподтверждёнными до compile/runtime validation:

- **#405**: null `MerchantRecipeList` у совместимого merchant больше не разрывает соединение; invalid entries пропускаются, а индекс packet entries остаётся плотным.
- **#456**: отсутствующая запись в `BlockBreakingRegistry.entries` теперь означает обычный block, а не `NullPointerException` при тике Ender Quarry.
- **#494**: quarry удаляет malformed/null/empty drops до вызова `XUHelper.invInsert`, где старый stack доходил до `ItemStack.getMaxStackSize` и падал.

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

### Отделены как сторонняя интеграция

| Issue | Почему не принимается как ExU-only fix |
| [#452](https://github.com/rwtema/extrautilities_old_issues/issues/452) | The stack terminates in Witchery's TileEntityCauldron.fill; it needs a Witchery-compatible integration reproduction, not an ExU-only change. |
| [#1822](https://github.com/rwtema/extrautilities_old_issues/issues/1822) | The NPE originates in ChromatiCraft ProgressionManager while its tiered block is harvested by the quarry fake player. |

### Остаточные current-line candidates

После исключения targeted patches, уже покрытых и сторонних reports осталось **139** current-line candidates с высокосигнальными словами/стеками. Они не превращены автоматически в code changes: для каждого нужен runtime reproduction или полный stack trace.

| Issue | Title | Areas |
| [#160](https://github.com/rwtema/extrautilities_old_issues/issues/160) | 1.7.10-10.13.0.1177 crashes when using any item or opening the gui of any block from extra utilities | — |
| [#161](https://github.com/rwtema/extrautilities_old_issues/issues/161) | Dedicated server crash on launch | energy-generators |
| [#166](https://github.com/rwtema/extrautilities_old_issues/issues/166) | Crash: placing a barrel on bc golden fluid pipe | fluid-paths |
| [#167](https://github.com/rwtema/extrautilities_old_issues/issues/167) | Cursed Earth Crashes World | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#173](https://github.com/rwtema/extrautilities_old_issues/issues/173) | drum and transfer nodes | transfer-nodes, fluid-paths |
| [#175](https://github.com/rwtema/extrautilities_old_issues/issues/175) | 1.7.10 - 1.1.0d crash on server. java.lang.NoClassDefFoundError: net/minecraft/client/multiplayer/WorldClient | quarry |
| [#180](https://github.com/rwtema/extrautilities_old_issues/issues/180) | Bug. Missing method | transfer-nodes, fluid-paths |
| [#187](https://github.com/rwtema/extrautilities_old_issues/issues/187) | Server Crashing on v1.1.0e | — |
| [#199](https://github.com/rwtema/extrautilities_old_issues/issues/199) | Crafting recipys disapearing | quarry, fluid-paths, entities-and-spikes |
| [#206](https://github.com/rwtema/extrautilities_old_issues/issues/206) | Infinite Liquid using drums and fluid transposer | fluid-paths |
| [#217](https://github.com/rwtema/extrautilities_old_issues/issues/217) | Cursed earth not spawning mobs  | quarry, mob-spawning |
| [#218](https://github.com/rwtema/extrautilities_old_issues/issues/218) | Shift-Clicking with wrench on Drum crashes game | quarry, fluid-paths |
| [#231](https://github.com/rwtema/extrautilities_old_issues/issues/231) | Cauldron server 1.1199.01.149	1.7.10 crashing with angel ring | quarry |
| [#235](https://github.com/rwtema/extrautilities_old_issues/issues/235) | Crash client sometimes after second login on server | quarry, energy-generators, mob-spawning, entities-and-spikes, filters-and-inventories |
| [#247](https://github.com/rwtema/extrautilities_old_issues/issues/247) | [CRASH] java.lang.NullPointerException at extrautils.tileentity.transfernodes.TileEntityTransferNode.updateRedstone(TileEntityTransferNode.java:122) | quarry, transfer-nodes, fluid-paths, energy-generators, mob-spawning, entities-and-spikes, filters-and-inventories |
| [#249](https://github.com/rwtema/extrautilities_old_issues/issues/249) | ExU 1.1.0g | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#252](https://github.com/rwtema/extrautilities_old_issues/issues/252) | ender transmitter/receiver problems | transfer-nodes |
| [#276](https://github.com/rwtema/extrautilities_old_issues/issues/276) | Pipe Jacket Crash | quarry |
| [#279](https://github.com/rwtema/extrautilities_old_issues/issues/279) | [1.7.10 1.1.0i] Deep Dark + Night Vision = No Vision | quarry, energy-generators, filters-and-inventories |
| [#283](https://github.com/rwtema/extrautilities_old_issues/issues/283) | NPE Crash when disabling Decorative_#Enabled | — |
| [#322](https://github.com/rwtema/extrautilities_old_issues/issues/322) | Enderthermic Pump is pumping fluids other than lava | fluid-paths |
| [#323](https://github.com/rwtema/extrautilities_old_issues/issues/323) | When breaking ANY 'seared bricks(Tinker)' microblocks/fences from extra util | mob-spawning |
| [#332](https://github.com/rwtema/extrautilities_old_issues/issues/332) | Server crash with ExtraUtilities | — |
| [#335](https://github.com/rwtema/extrautilities_old_issues/issues/335) | Crash: Watering Can | — |
| [#341](https://github.com/rwtema/extrautilities_old_issues/issues/341) | 1.7.10 extrautilities-1.1.0k transfer node (liquid) does not work | transfer-nodes, fluid-paths |
| [#345](https://github.com/rwtema/extrautilities_old_issues/issues/345) | Extra Utilities causing crash | — |
| [#361](https://github.com/rwtema/extrautilities_old_issues/issues/361) | Problematic amounts of silverfish from Ender Quarry in Extreme Hills biome | quarry, energy-generators, mob-spawning |
| [#376](https://github.com/rwtema/extrautilities_old_issues/issues/376) | Crashes, everywhere (Solved) | quarry, energy-generators |
| [#406](https://github.com/rwtema/extrautilities_old_issues/issues/406) | java.lang.StackOverflowError error with 1.2.0 | energy-generators |
| [#409](https://github.com/rwtema/extrautilities_old_issues/issues/409) | Ender transmitter/ reciever not working | quarry, fluid-paths, energy-generators |
| [#411](https://github.com/rwtema/extrautilities_old_issues/issues/411) | Drum doesn't update completely when putting liquids in and taking it back out | quarry, fluid-paths |
| [#415](https://github.com/rwtema/extrautilities_old_issues/issues/415) | Magnum Torch not preventing Slime spawns | energy-generators, mob-spawning |
| [#416](https://github.com/rwtema/extrautilities_old_issues/issues/416) | [SLOVED]Crash: When hover my mouse over the generator storage capacity or liquid capacity | fluid-paths, energy-generators |
| [#423](https://github.com/rwtema/extrautilities_old_issues/issues/423) | loss of energy when breaking 8x and 64x generators | energy-generators |
| [#427](https://github.com/rwtema/extrautilities_old_issues/issues/427) | Crash with EXTRA UTILITIES [1.2.0][1.7.10][FORGE][1.7.10-Forge10.13.2.1240] | — |
| [#435](https://github.com/rwtema/extrautilities_old_issues/issues/435) | Energy pipe don't connect to ThermalExpansion machines | energy-generators |
| [#442](https://github.com/rwtema/extrautilities_old_issues/issues/442) | Various Crashes. | — |
| [#450](https://github.com/rwtema/extrautilities_old_issues/issues/450) | Crash when using Ender IO conduits with Extra Utilities Generators | energy-generators |
| [#451](https://github.com/rwtema/extrautilities_old_issues/issues/451) | Transfer pipe crash at the bottom of the world | quarry, transfer-nodes |
| [#454](https://github.com/rwtema/extrautilities_old_issues/issues/454) | Can't craft a Transfer Node (energy) | quarry, transfer-nodes, energy-generators |
| [#465](https://github.com/rwtema/extrautilities_old_issues/issues/465) | Transfer Node Energy and Hyper Energy both broken in 1.2.1 | transfer-nodes, energy-generators |
| [#468](https://github.com/rwtema/extrautilities_old_issues/issues/468) | Item Transfer Nodes extract one stack of items from Thermal Expansion Caches and stop | transfer-nodes, filters-and-inventories |
| [#470](https://github.com/rwtema/extrautilities_old_issues/issues/470) | Odd traceback suddenly appearing in my logs | quarry, energy-generators |
| [#472](https://github.com/rwtema/extrautilities_old_issues/issues/472) | Sound Muffler causes client crash | — |
| [#476](https://github.com/rwtema/extrautilities_old_issues/issues/476) | Transfer node cobble gen slow | transfer-nodes, energy-generators |
| [#489](https://github.com/rwtema/extrautilities_old_issues/issues/489) | Diamond spikes killing specific Infernal Mobs causes crash | entities-and-spikes |
| [#490](https://github.com/rwtema/extrautilities_old_issues/issues/490) | Issue on launch- extra utilities 1.2.1 | quarry |
| [#492](https://github.com/rwtema/extrautilities_old_issues/issues/492) | extra utilities energy generators crash when start generating power can any 1 help? | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#493](https://github.com/rwtema/extrautilities_old_issues/issues/493) | XU EnderQuarry to TE Tesseract to MFR item router results in millions of duplicated ores | quarry |
| [#497](https://github.com/rwtema/extrautilities_old_issues/issues/497) | Crash extra utilities 1.7.10 in my pack | quarry, energy-generators, entities-and-spikes, filters-and-inventories |
| [#499](https://github.com/rwtema/extrautilities_old_issues/issues/499) | crash game 2 sec after lauching | quarry, transfer-nodes, energy-generators, filters-and-inventories |
| [#507](https://github.com/rwtema/extrautilities_old_issues/issues/507) | extrautils failure | — |
| [#511](https://github.com/rwtema/extrautilities_old_issues/issues/511) | Ender Quarry | quarry |
| [#514](https://github.com/rwtema/extrautilities_old_issues/issues/514) | TF Crecent Hammer not cycling Transfer Pipe mode | transfer-nodes |
| [#530](https://github.com/rwtema/extrautilities_old_issues/issues/530) | Transfer node (liquids) stops working after 32 blocks or so. | transfer-nodes, fluid-paths |
| [#531](https://github.com/rwtema/extrautilities_old_issues/issues/531) | Crash on 1.7.10 , transfernodes get called by something else? | transfer-nodes |
| [#532](https://github.com/rwtema/extrautilities_old_issues/issues/532) | Survivalist generator crashing the game in 1.1.0k | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#533](https://github.com/rwtema/extrautilities_old_issues/issues/533) | world crash after update extrautilities to 1.2.2 | — |
| [#534](https://github.com/rwtema/extrautilities_old_issues/issues/534) | Ender quarry with worldhole+pump stops running | quarry, fluid-paths, energy-generators |
| [#543](https://github.com/rwtema/extrautilities_old_issues/issues/543) | when searching "drum" in NEI there is lag that I hadn't seen before (1.2.2) | fluid-paths, entities-and-spikes |
| [#546](https://github.com/rwtema/extrautilities_old_issues/issues/546) | Angel wing not able to make me fly | — |
| [#548](https://github.com/rwtema/extrautilities_old_issues/issues/548) | "Silent entity track error" with Ender-Thermic-Pump and dry lavalake | quarry, fluid-paths, energy-generators |
| [#549](https://github.com/rwtema/extrautilities_old_issues/issues/549) | Pipe crash? | quarry, transfer-nodes, energy-generators, mob-spawning, filters-and-inventories |
| [#550](https://github.com/rwtema/extrautilities_old_issues/issues/550) | Crash on startup with EnderIO build 365 | quarry, energy-generators, filters-and-inventories |
| [#555](https://github.com/rwtema/extrautilities_old_issues/issues/555) | QED is making me crash | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#556](https://github.com/rwtema/extrautilities_old_issues/issues/556) | Missing Textures, NO optifine | quarry |
| [#559](https://github.com/rwtema/extrautilities_old_issues/issues/559) | [Bug]? Endless Ender Quarry | quarry |
| [#560](https://github.com/rwtema/extrautilities_old_issues/issues/560) | [1.7.10] [10.13.2.1352] NoClassDefFound: FMLRenderAccessLibrary with Creative Tab opening | — |
| [#565](https://github.com/rwtema/extrautilities_old_issues/issues/565) | [Bug] [World Corrupting] [High-Priority]-Spikes are really broken in 1.2.4 | mob-spawning, entities-and-spikes |
| [#566](https://github.com/rwtema/extrautilities_old_issues/issues/566) | Cursed Earth spawning undying mobs | energy-generators, mob-spawning |
| [#573](https://github.com/rwtema/extrautilities_old_issues/issues/573) | Ender Quarry gets "stuck" sometimes; continuing to consume power but making no progress | quarry |
| [#590](https://github.com/rwtema/extrautilities_old_issues/issues/590) | java.lang.NoSuchMethodError: | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#593](https://github.com/rwtema/extrautilities_old_issues/issues/593) | Crash with ExU + EnderIO + NEI | — |
| [#595](https://github.com/rwtema/extrautilities_old_issues/issues/595) | cursed earth stops spawing after 4 mobs | quarry, mob-spawning |
| [#613](https://github.com/rwtema/extrautilities_old_issues/issues/613) | Client and Server Crash with "Enchant Changer" Mod | quarry, energy-generators, filters-and-inventories |
| [#619](https://github.com/rwtema/extrautilities_old_issues/issues/619) | Watering Can Crash  | quarry, energy-generators, mob-spawning, trading-post, filters-and-inventories |
| [#620](https://github.com/rwtema/extrautilities_old_issues/issues/620) | Microblock crash | energy-generators |
| [#623](https://github.com/rwtema/extrautilities_old_issues/issues/623) | Golden Bag can be shift-clicked in to itself | entities-and-spikes |
| [#628](https://github.com/rwtema/extrautilities_old_issues/issues/628) | client crash with codechicken.microblock | — |
| [#632](https://github.com/rwtema/extrautilities_old_issues/issues/632) | Builders wand causing lag and huge spikes in memory usage | entities-and-spikes |
| [#639](https://github.com/rwtema/extrautilities_old_issues/issues/639) | IncompatibleClassChangeError with CodeChicken microblocks. | quarry |
| [#642](https://github.com/rwtema/extrautilities_old_issues/issues/642) | extrautilities-1.2.6 crash bedrockium tinker | — |
| [#647](https://github.com/rwtema/extrautilities_old_issues/issues/647) | Crash on server startup | — |
| [#651](https://github.com/rwtema/extrautilities_old_issues/issues/651) | Crashing when using extra utilities 1.2.6 and tinkers construct 1.8.5 | — |
| [#652](https://github.com/rwtema/extrautilities_old_issues/issues/652) | Golden bag DC's player on death and inventory does not drop | quarry, energy-generators, entities-and-spikes, filters-and-inventories |
| [#655](https://github.com/rwtema/extrautilities_old_issues/issues/655) | Cursed Earth spawn light | mob-spawning |
| [#656](https://github.com/rwtema/extrautilities_old_issues/issues/656) | Edged Stone Bricks - Render crash | quarry, filters-and-inventories |
| [#662](https://github.com/rwtema/extrautilities_old_issues/issues/662) | 1.2.6 Item Transfer Node Eating Items When used with Compacting Drawers From Storage Drawers | transfer-nodes, filters-and-inventories |
| [#663](https://github.com/rwtema/extrautilities_old_issues/issues/663) | Crash client. | quarry, energy-generators, filters-and-inventories |
| [#682](https://github.com/rwtema/extrautilities_old_issues/issues/682) | 1.2.8 conflict involving three mods: ExtraTiC,extrautilities,gregtech | energy-generators |
| [#683](https://github.com/rwtema/extrautilities_old_issues/issues/683) | Error in console extrautilities 1.2.11 | quarry, energy-generators |
| [#687](https://github.com/rwtema/extrautilities_old_issues/issues/687) | Hammering Sound when open Nei using with Gregtech  | quarry |
| [#692](https://github.com/rwtema/extrautilities_old_issues/issues/692) | 1.2.7 and 8, anvil sounds random. | energy-generators |
| [#694](https://github.com/rwtema/extrautilities_old_issues/issues/694) | Newest version crashes when used with Tinkers' Construct | — |
| [#696](https://github.com/rwtema/extrautilities_old_issues/issues/696) | Cursed Earth burns in darkness with a lightsource. | quarry, mob-spawning |
| [#697](https://github.com/rwtema/extrautilities_old_issues/issues/697) | Ender Quarry/Transfer node particles fatal error | quarry, transfer-nodes |
| [#701](https://github.com/rwtema/extrautilities_old_issues/issues/701) | Weird crash involving fleeceColorTable, which returned no helpful results from a google search. | quarry, energy-generators, filters-and-inventories |
| [#703](https://github.com/rwtema/extrautilities_old_issues/issues/703) | Drum duplication bug w/ Railcrafts Tank | fluid-paths |
| [#705](https://github.com/rwtema/extrautilities_old_issues/issues/705) | Item Transfer Node EMC Value | transfer-nodes |
| [#710](https://github.com/rwtema/extrautilities_old_issues/issues/710) | crash with EU Version 1.2.10 | energy-generators |
| [#712](https://github.com/rwtema/extrautilities_old_issues/issues/712) | java.lang.NoSuchFieldError: fleeceColorTable | quarry, energy-generators, filters-and-inventories |
| [#714](https://github.com/rwtema/extrautilities_old_issues/issues/714) | Game crashs when extra utilities mixs with thaumcraft when Gregtech is installed | quarry, energy-generators, filters-and-inventories |
| [#716](https://github.com/rwtema/extrautilities_old_issues/issues/716) | getRenderType() serverside | — |
| [#734](https://github.com/rwtema/extrautilities_old_issues/issues/734) | Extra Utilities 1.2.11 crash | quarry |
| [#741](https://github.com/rwtema/extrautilities_old_issues/issues/741) | Crash(IndexOutOfBounds) when joining server | — |
| [#743](https://github.com/rwtema/extrautilities_old_issues/issues/743) | Server Crash in 1.7.10 with ExtraUtilities 1.2.11 and TwilightForest 2.3.7 | quarry, energy-generators |
| [#755](https://github.com/rwtema/extrautilities_old_issues/issues/755) | client crash - Unexpected error  | mob-spawning |
| [#766](https://github.com/rwtema/extrautilities_old_issues/issues/766) | A wither breaking a drum dupes it | fluid-paths |
| [#769](https://github.com/rwtema/extrautilities_old_issues/issues/769) | Crash Using EnderQuarry | quarry, energy-generators |
| [#773](https://github.com/rwtema/extrautilities_old_issues/issues/773) | Some potions not converted into water bottles after potion generator. | energy-generators |
| [#789](https://github.com/rwtema/extrautilities_old_issues/issues/789) | Crash with AcademyCraft on Server | — |
| [#796](https://github.com/rwtema/extrautilities_old_issues/issues/796) | Server Crash on startup: Trashcan conflict with pneumaticraft? | energy-generators |
| [#802](https://github.com/rwtema/extrautilities_old_issues/issues/802) | Bugs Report | quarry |
| [#835](https://github.com/rwtema/extrautilities_old_issues/issues/835) | When i use the Extra Utilities generator my game crashes  | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#840](https://github.com/rwtema/extrautilities_old_issues/issues/840) | Ender quarry (no Upgrade) (SSP) 1.7.10 | quarry, energy-generators |
| [#854](https://github.com/rwtema/extrautilities_old_issues/issues/854) | [1.7.10]CRash when World Interaction Upgrade gets pulled by Thermal Dynamics Servo | — |
| [#857](https://github.com/rwtema/extrautilities_old_issues/issues/857) | IllegalStateException | quarry, energy-generators |
| [#872](https://github.com/rwtema/extrautilities_old_issues/issues/872) | Items missing in NEI, crafting errors, java.lang.ArrayIndexOutOfBoundsException: -1 | quarry, transfer-nodes, filters-and-inventories |
| [#893](https://github.com/rwtema/extrautilities_old_issues/issues/893) | [1.7.10] Crash on world load, metal press/ExU transfer node interaction (crossposted from IE github) | transfer-nodes |
| [#916](https://github.com/rwtema/extrautilities_old_issues/issues/916) | Ender Quarry Getting stuck on Graphite ore from High Pressure Tanks | quarry, fluid-paths, energy-generators, filters-and-inventories |
| [#926](https://github.com/rwtema/extrautilities_old_issues/issues/926) | [1.7.10] Ticking world crash with MCA | — |
| [#933](https://github.com/rwtema/extrautilities_old_issues/issues/933) | 1.7.10 / extrautilities-1.2.12 | filters-and-inventories |
| [#950](https://github.com/rwtema/extrautilities_old_issues/issues/950) | Help | — |
| [#961](https://github.com/rwtema/extrautilities_old_issues/issues/961) | Unstable ingots won't craft. | quarry, energy-generators |
| [#988](https://github.com/rwtema/extrautilities_old_issues/issues/988) | [1.7.10] Angel Ring is not working | — |
| [#996](https://github.com/rwtema/extrautilities_old_issues/issues/996) | Transfer Node Render Crash | quarry, transfer-nodes |
| [#1088](https://github.com/rwtema/extrautilities_old_issues/issues/1088) | Crash report.   | energy-generators |
| [#1098](https://github.com/rwtema/extrautilities_old_issues/issues/1098) | [1.7.10]Angel ring bug | filters-and-inventories |
| [#1100](https://github.com/rwtema/extrautilities_old_issues/issues/1100) | Filter pipe to trash can does not always trash matched items | quarry, transfer-nodes, filters-and-inventories |
| [#1118](https://github.com/rwtema/extrautilities_old_issues/issues/1118) | 1.7.10 Watering Can + Computercraft Turtle = lagfest | — |
| [#1318](https://github.com/rwtema/extrautilities_old_issues/issues/1318) | Item Transfer Node not collecting items? | transfer-nodes |
| [#1407](https://github.com/rwtema/extrautilities_old_issues/issues/1407) | Mechaical User | quarry, mob-spawning |
| [#1456](https://github.com/rwtema/extrautilities_old_issues/issues/1456) | Fluid Void (Delete) Bug [MC 1.7.10] [Forge10.13.4.1614] [ExU 1.2.12] [TiCon 1.8.8] | transfer-nodes, fluid-paths, energy-generators |
| [#1459](https://github.com/rwtema/extrautilities_old_issues/issues/1459) | [1.7.10] ExtraUtilities crashes when used with ExtraPlanets | — |
| [#1557](https://github.com/rwtema/extrautilities_old_issues/issues/1557) | [1.7.10]  Rendering Item Crash | mob-spawning, filters-and-inventories |
| [#1571](https://github.com/rwtema/extrautilities_old_issues/issues/1571) | [1.7.10] Can't fly with angel ring after relogging | — |
| [#1697](https://github.com/rwtema/extrautilities_old_issues/issues/1697) | Minecraft Carpenter's Blocks Mod (1.7.10) Crash | quarry, energy-generators, mob-spawning, filters-and-inventories |
| [#1752](https://github.com/rwtema/extrautilities_old_issues/issues/1752) | [1.2.12 - 1.7.10 FTB Infinity Evolved Skyblock]Extra Utilities Transfer Node (Item) /w Filter (Ex Nihilo Powders) + Storage Drawers | quarry, transfer-nodes, filters-and-inventories |
| [#1800](https://github.com/rwtema/extrautilities_old_issues/issues/1800) | Golden bag of holding + Item Filter Dupe | entities-and-spikes, filters-and-inventories |

## Итоговая статистика triage

| Classification | Reports |
| already-fixed | 10 |
| current-line-candidate-needs-reproduction | 139 |
| current-line-low-signal | 80 |
| feature-or-design-request | 139 |
| mixed-version-needs-triage | 104 |
| other-minecraft-version | 638 |
| targeted-patch-needs-validation | 3 |
| third-party-integration | 2 |
| unspecified-version-needs-triage | 740 |

Наиболее часто затронутые области по всему архиву:

quarry: 604, energy-generators: 504, filters-and-inventories: 314, mob-spawning: 193, transfer-nodes: 186, fluid-paths: 169, entities-and-spikes: 71, trading-post: 29

## Ограничения проверки

- В окружении нет `java`/`javac`, поэтому Gradle/Minecraft integration test не запускался; выполнены статические проверки исходников и синтетические regression checks.
- Reports, где stack заканчивается в другом моде, не считаются подтверждением дефекта fork без совместного reproduction.
- `unspecified-version-needs-triage` и `current-line-candidate-needs-reproduction` намеренно не скрываются и не исправляются по одному тексту issue.
