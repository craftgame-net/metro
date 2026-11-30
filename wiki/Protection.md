# Protection

Metro protects the blocks around the rails: the track, the tunnel and the space the cart rides through. To change or
use blocks there, you have to be in editor mode (`/metro editor`, needs `metro.build`). This applies to admins and
players in creative mode too. When Metro stops someone, they usually see "This is the metro. Only builders in editor
mode can change it" above the hotbar.

## The protected area

Around every rail block of a route, Metro protects:

| Direction | Blocks | Default |
| --- | --- | --- |
| Sideways from the rail | `each-side` | 5 |
| Under the rail block (floor and foundation) | `below` | 2 |
| Over the rail block (where the cart rides) | `above` | 6 |

The rail block itself is always protected. The area follows slopes and turns, and reaches `each-side` blocks past the
end of a route. Where the areas of two tracks overlap, they join into one.

Each platform's `board` button or plate and `land` spot are protected too, even away from the track. Metro protects
one block around each, one block below and two above.

For example, a tunnel is 15 blocks wide with its walls and has two tracks 4 blocks apart. It has a floor and a
foundation under the rails and a ceiling 6 blocks above them. `each-side: 5`, `below: 2` and `above: 6` cover all of
it.

### After you change something

The area follows the routes of the last `/metro rebuild`, not the rails as they are now.

- New or moved track, anchors, or line settings: run `/metro rebuild`. Until then new track is not protected.
- `protection` values in `config.yml`: run `/metro reload`. A rebuild alone does not read `config.yml` again.

## Settings

`config.yml` sets the area for all lines (see `protection` in [[Installation]]). A line can have its own settings:

| Command | What it does |
| --- | --- |
| `/metro line protection <line> on` | Protect this line, even when `protection.enabled` is `false`. |
| `/metro line protection <line> off` | Do not protect this line, for example a line on the surface. |
| `/metro line protection <line> auto` | Follow `protection.enabled` again. |
| `/metro line protection <line> each-side <blocks\|auto>` | Set the width on each side, 1 to 16. |
| `/metro line protection <line> below <blocks\|auto>` | Set the depth under the rail, 1 to 16. |
| `/metro line protection <line> above <blocks\|auto>` | Set the height over the rail, 2 to 16. |

For a size, `auto` means the value in `config.yml`. The **Protection** button in the line settings menu shows the
current values and puts the command in chat.

A line's settings cover its stations and the track between them, also the track from its stations to a junction. Track
between two lines, or between two junctions, always follows `config.yml`, even when a line next to it is `off`.

## See the area

In editor mode, pink particles near you show the edges of the area. Where two areas join, only the outer edge shows.
You can change the colour and distance with `preview.protection-color` and `preview.radius`. `preview.enabled: false`
hides the particles (see [[Installation]]).

## What players cannot do

Without editor mode, players cannot do this in the area:

- break or place blocks, pour or fill buckets, light fires or edit signs;
- use tools or bone meal on blocks;
- place minecarts, boats, armor stands, end crystals, paintings or item frames;
- use levers, buttons, doors, trapdoors, gates, signs, chests, crafting tables and other blocks you can click;
- set off pressure plates, tripwires or target blocks, or trample farmland.

They also cannot place a chest that would join a chest in the area.

The `board` button or plate of a platform still opens the boarding menu.

Players can still build outside the area, also by clicking a block inside it. If that block is one you can use, such as
a door or a chest, they have to sneak.

The world cannot damage the area either, for example with explosions, fire or water. Some of these rules also apply in
editor mode: sand you place in the area does not fall.

## What protection does not stop

- Redstone from outside still opens doors and lights lamps in the area. Keep wires and levers that must not do this
  away from the edge.
- Item frames, armor stands and other entities already in the area can still be broken or changed.
- Mobs can walk in from outside. `/summon` and other plugins can still spawn mobs in the area.
- Players can still walk through the tunnel.

Doors that players need, such as a platform exit, do not work for them inside the area. Set `each-side` so the area
ends before the door, or open the door with redstone from outside.
