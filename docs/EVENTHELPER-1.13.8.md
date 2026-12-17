# EventHelper 1.13.8 compatibility baseline

Extra Utilities 1.2.13 keeps EventHelper 1.13.8 as its server compatibility
floor. The checked-in `lib/EventHelper-v1.13.8-*` files document the original
Minecraft 1.7.10 integration baseline; release builds do not remain pinned to
those files. `scripts/update-dependencies.py` checks the latest EventHelper
release and the latest GTNH releases before every release build, then refreshes
the temporary build workspace after verifying the published asset digests.

EventHelper releases currently publish dev and runtime JARs but not a source
JAR. When needed, the updater creates the matching source archive from the
release tag so the API compatibility check always follows the dependency used
by that build. The compile JAR is never bundled into either Extra Utilities
artifact.

## API compatibility check

The Extra Utilities integration uses the following 1.13.8-compatible APIs:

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
against the current dev jar after the updater has refreshed it. Common classes do not
contain EventHelper references.
The client bridge is a no-op protection implementation and does not load EventHelper.

## GTNH dependency set

The checked-in 1.7.10 compile/runtime inputs are the baseline below. A release
build obtains the latest matching assets from GitHub Releases and verifies each
published SHA-256 before using it:

| Dependency | Version | Compile artifact |
| --- | --- | --- |
| EventHelper | 1.13.8 | `EventHelper-v1.13.8-dev.jar` |
| CodeChicken Core | 1.5.2 | `CodeChickenCore-1.5.2-dev.jar` |
| NotEnoughItems | 2.9.32-GTNH | `NotEnoughItems-2.9.32-GTNH-dev.jar` |
| ForgeMultipart | 2.0.1 | `ForgeMultipart-2.0.1-dev.jar` |

`scripts/update-dependencies.py` performs the release-time verification and
removes obsolete dependency JARs. CodeChickenLib is intentionally not part of
the dependency set.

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
