# EventHelper 1.13.8 integration

Extra Utilities 1.2.12 is built against the Minecraft 1.7.10 EventHelper release
`1.7.10-1.13.8` from `Max-Haswell/EventHelper` (upstream commit
`c27623a2eacfa769ea19cd5d767b76a327a0a480`). The checked-in source archive is
`lib/EventHelper-v1.13.8-sources.jar`; the compile jar is named
`lib/EventHelper-v1.13.8-dev.jar` and is not bundled into either Extra Utilities
artifact.

## API compatibility check

The Extra Utilities integration uses the following 1.13.8 APIs:

| Extra Utilities use | EventHelper 1.13.8 API | Result |
| --- | --- | --- |
| config loading | `FastUtils.getConfig(String)` | preserved (deprecated compatibility wrapper) |
| fake profile | `FastUtils.getFake(World, GameProfile)` | preserved |
| block protection | `EventUtils.cantBreak(EntityPlayer, int, int, int)` | preserved; explicit-world overload was added |
| entity protection | `EventUtils.cantDamage(Entity, Entity)` | preserved; damage-aware overload was added |
| private-region check | `EventUtils.isInPrivate(World, int, int, int)` | preserved |
| machine ownership | `FakePlayerContainerTileEntity(GameProfile, TileEntity)` | preserved |
| machine checks and NBT | `FakePlayerContainer.cantBreak`, `setProfile`, `readFromNBT`, `writeToNBT` | preserved |

The server bridge calls those APIs directly, so the server variant is compile-checked
against the 1.13.8 dev jar. Common classes do not contain EventHelper references.
The client bridge is a no-op protection implementation and does not load EventHelper.

## GTNH dependency set

The 1.7.10 compile/runtime inputs are taken from the latest GTNewHorizons releases
used by this branch:

| Dependency | Version | Compile artifact |
| --- | --- | --- |
| EventHelper | 1.13.8 | `EventHelper-v1.13.8-dev.jar` |
| CodeChicken Core | 1.5.2 | `CodeChickenCore-1.5.2-dev.jar` |
| NotEnoughItems | 2.9.32-GTNH | `NotEnoughItems-2.9.32-GTNH-dev.jar` |
| ForgeMultipart | 2.0.1 | `ForgeMultipart-2.0.1-dev.jar` |

The GTNH dependency workflow verifies each release SHA-256 value before
replacing the local assets.

## Artifact contract

`-PxuVariant=client` produces a client jar with no EventHelper dependency in
`@Mod` metadata and no `com/gamerforea/eventhelper` class references.
`-PxuVariant=server` produces a server jar with
`required-after:EventHelper@[1.13.8,)` in both the `@Mod` annotation and
`mcmod.info`. The server jar expects EventHelper 1.13.8 to be installed as a
separate server mod.

Use `scripts/build-release.sh` to build and verify both variants, or
`scripts/publish-release.sh` to build them and publish one GitHub release with
both artifacts.
