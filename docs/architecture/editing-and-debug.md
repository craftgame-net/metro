# Editing and debug log

Editor traps and the debug log rules. Permissions are in `paper/CLAUDE.md`.

## Editor mode

- `EditManager` saves and offers a rebuild but never rebuilds.
- `PointEditor` finds the marker under the crosshair with `PointLookup`. The ray ignores blocks in the way.
  `EditListener` denies the vanilla item use, so a trident crowbar never charges a throw.
- On quit, `EditListener` clears the editor mode, selections, `PointEditor` and `HoverLabel` state and the debug watch.
- The editor refuses a rail anchor (`Platform.RAIL_ROLES`) on a junction's rail block, and a junction on the block of
  a rail anchor. Searches stop at a junction, so such an anchor would never link.
- `HoverLabel` rebuilds only when the block, the data version or the config generation changes.

## Debug log

- `log(level, subject) { text }` runs the lambda only when a viewer wants it. Build the text inside it, never outside.
- Levels (`DebugLevel`): `EVENT` (1) is safe in production (ride start and end, rebuild done, data load). `DECISION`
  (2) says why something happened (route, abort causes, boarding refusals). `DETAIL` (3) is per tick or per block.
- The subject is the UUID of the player a line is about. Null is a global line. Pass the player who started an action.
  A viewer with scope `Own` or `Player(id)` never sees global lines.
- `DebugHub` holds the viewers: the console or one player, each with a level, a `DebugScope` (`All`, `Own`,
  `Player(id)`) and a sink. Nothing is saved.
- A player can watch levels 1 and 2 only and gets at most 5 lines a second (`RateLimiter`), then a `suppressed`
  notice. The console can watch level 3, with no limit and no `Own` scope.
- `ConsoleDebugSink` logs at INFO, because Paper hides the finer levels.
- Log only on the server thread. The hub has no locks, and `SnapshotWriter` runs on its own thread, so log a save
  before the hand-off.

## Protection

- `ProtectionArea` (`:core`) is built from the stored edge points, not from the rails. `ProtectionCache` builds it
  on enable, after `/metro rebuild` and on `/metro reload`, never on an editor save: a full build of a large network
  takes tens of milliseconds on the main thread. Line protection edits prompt for a rebuild like other edits.
- Every rail block protects the columns within `eachSide` on both axes, so turns, route ends and diagonal track need
  no special case. A column takes its height from the nearest rail block (by x + z distance), so slopes stay exact.
- An edge is split into stretches of 16 rail blocks, indexed by chunk. A stretch also looks `eachSide` blocks into
  its neighbours when it picks the nearest rail block, so heights do not jump where stretches meet. `contains` scans
  the blocks of the few stretches whose box holds the point; keep it cheap, because the protection listeners call it for
  every fluid flow and piston move.
- `ProtectionOutline` draws the border of each rail block's square where the next or previous rail block does not
  cover it, and hides a face whose outside block is protected, so overlapping tracks draw one outline.
- An edge takes the settings of a line only when all its station ends are on that line. Junction-only edges and edges
  between two lines take the config. A line `on` wins over `protection.enabled: false`.
- Platform `board` and `land` anchors get a small box of their own (`ProtectionArea.ANCHOR`), since they may lie
  off the route.
- `PlayerProtectionListener` (player changes), `UseProtectionListener` (clicks and steps on blocks),
  `EntityProtectionListener` and `WorldProtectionListener` share `ProtectionGuard`. They run at `HIGH`, so a region
  plugin can deny a change but not allow one. Only `EditManager.isEditing` lets a player through, not a permission.
- The `board` block stays usable: `InteractListener` opens the boarding menu at `NORMAL`, before the use is denied.
- A denied block use also makes the server skip the item. So a click that places something next to the area is not
  denied: `UseProtectionListener` marks the player as sneaking for that tick, and the place events check the target.
- Mob spawns are cancelled at the spawn location, except commands, plugins and mobs that turn into other mobs.
