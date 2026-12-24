# API for other plugins

Metro gives other plugins read access to its lines, stations and tracks. It cannot change them.

## Set up

Metro is not in a public Maven repository. Use one of these:

- Composite build: add `includeBuild("../metro")` to `settings.gradle.kts` and depend on `net.craftgame:api`.
- Local Maven: run `./gradlew :api:publishToMavenLocal` in Metro and depend on `net.craftgame:metro-api:<version>`.

Declare the dependency as `compileOnly`. The Metro jar already holds the API classes, so do not bundle them.
Add `depend: [Metro]` to your `plugin.yml`. If your plugin can also run without Metro, use `softdepend` instead, and touch
classes of the API only after `server.pluginManager.isPluginEnabled("Metro")` returned true.

## Read the network

```kotlin
val api = server.servicesManager.load(MetroApi::class.java) ?: return
val network = api.network
```

| Type | What it holds |
| --- | --- |
| `MetroNetwork` | Lines, stations and tracks, each by id. |
| `MetroLine` | Name, icon, color and the ids of its stations. |
| `MetroStation` | Name, icon, world, line, terminal flag and platforms. |
| `MetroPlatform` | Name, icon and anchors. |
| `MetroTrack` | A one-way piece of rail: its two nodes and the points of its path. |
| `MetroNode` | The end of a track: a platform anchor or a junction. |

- You may use `MetroApi` on any thread, and what it returns never changes. An edit shows from the next tick on.
- Names are as the owner typed them. They may hold formatting codes: `&c` and `&#RRGGBB`.
- An empty network does not always mean that there is no metro. It is also empty when `data.yml` could not be read since
  the server started. Do not delete your own data because of it.
- Stations of a world that was loaded after Metro are missing until `/metro reload`.
- Do not keep a network after a change event. Read the new one from the event.
- World names are Bukkit world names. Coordinates are in blocks.

## Follow changes

`MetroNetworkChangeEvent` is called after an edit, `/metro rebuild` or `/metro reload` changed something the API shows.
It holds the new network. Metro does not call it on start, so read the network once in `onEnable`.

```kotlin
@EventHandler
fun onChange(event: MetroNetworkChangeEvent) = draw(event.network)
```

Tracks change only on a rebuild, a reload or when a line, station, platform or junction is deleted. If a builder moves an
anchor, the tracks keep the old path until the next rebuild.

If `data.yml` cannot be read, the API keeps the last network that could.

## Draw lines on a map

A track has no line of its own: several lines may use a junction. To find the track of a line, follow the tracks from
each of its stations to the next station of the same line.

- `stationIds` is the order in menus. It may differ from the order along the track, so do not connect stations with
  straight lines.
- Two nodes are connected when their ids are equal.
- A platform may lack the track between `begin` and `outbound` or between `inbound` and `eject`. Rides bridge that gap
  with a straight line.
- A line often has two parallel tracks, one per direction.
- A new station has no tracks before the first rebuild, and a line may have no color.

[metro-dynmap](https://github.com/craftgame-net/metro-dynmap) is a complete example.
