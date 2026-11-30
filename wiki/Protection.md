# Protection

Metro protects the blocks around the rails: the track, the tunnel walls, the
floor and the space the cart rides through. Only a player in editor mode
(`/metro editor`, needs `metro.build`) can change or use these blocks. Everyone else,
admins too, sees "This is the metro. Only builders in editor mode can change
it" above the hotbar, and the edge of the protected area nearby lights up for a
moment.

You need no other plugin for this. A region plugin such as WorldGuard can
still block changes inside the area. It cannot allow them, unless it is a
plugin that overrides other plugins' decisions.

## What is protected
Each rail gets a box that follows it along the route:

- `each-side` blocks to the left and to the right of the rail;
- `below` blocks under the rail block: the floor and the foundation;
- `above` blocks over the rail block;
- the rail block itself, always.

A tunnel with two tracks, one for each direction, gets two boxes. Where they
overlap, they count as one area.

Each platform's `board` button or plate and its `land` spot are protected
too, even away from the track: one block around them, one block below and
two blocks above. So the button, the block it is fixed to, and the floor and
head room where riders arrive stay as they are.

Example: a tunnel is 15 blocks wide and holds two tracks 4 blocks apart. It
has a floor and a foundation under the rails and 6 blocks of space above them.
Use `each-side: 5`, `below: 2`, `above: 6`. Each box then reaches the outer
wall on its side, and the two boxes meet in the middle.

On a slope the box goes up and down with the rail. Every rail block protects
`each-side` blocks around it in all four directions, so turns and diagonal
track are covered without gaps, and the area goes on for `each-side` blocks
past the last rail of a route.

The area covers the routes of the last `/metro rebuild`, not the rails as
they are now. After you lay or move track, run `/metro rebuild`. Until then
the new track is not protected. Changes to the protection settings also wait
for `/metro rebuild` (or `/metro reload`).

## What cannot change protected blocks
- players who are not in editor mode: breaking, placing, buckets, lighting
  fire, editing signs, tilling with a hoe, and placing minecarts, boats,
  armor stands or end crystals;
- explosions (they still break the blocks around the area);
- fire spreading or burning;
- mobs such as endermen, snow golems and withers, and falling blocks;
- trees and plants that grow into the area, also with bone meal, sugar cane,
  cactus, melons and pumpkins;
- ice melting, Frost Walker ice, and leaves decaying;
- a button, torch or rail dropping because the block it rests on is gone;
- fluids, pistons, dispensers and hoppers outside the area. Inside the area
  they work as usual, but a dispenser there cannot drop fluids, fire or TNT.

## What players cannot use
Players who are not in editor mode cannot use blocks in the area: levers,
buttons, doors, trapdoors, gates, signs, chests, dispensers and the like.
Pressure plates, tripwires and farmland do not react to them either. The one
exception is a platform's `board` button or plate, which opens the boarding
menu as usual.

Keep this in mind for doors and gates that players need, for example the
exit of a platform: if they stand in the area, set `each-side` so the area
ends before them.

## Mobs and entities
Mobs do not spawn in the area, whether in the dark, from spawners, from eggs
or by breeding. Commands such as `/summon` and other plugins can still spawn
them. Mobs can still walk in from outside.

Item frames, armor stands and other entities already in the area are not
protected. They do not stop a Metro cart, which passes through them. Players
can still walk through the tunnel.

## Settings per line
`config.yml` sets the area for every line (see `protection` in
[[Installation]]). A line can override these values:

| Command | What it does |
| --- | --- |
| `/metro line protection <line> on` | Protect this line, even when `protection.enabled` is `false`. |
| `/metro line protection <line> off` | Do not protect this line, for example a line on the surface. |
| `/metro line protection <line> auto` | Follow `protection.enabled` again. |
| `/metro line protection <line> each-side <blocks\|auto>` | Set the width on each side of the rail. |
| `/metro line protection <line> below <blocks\|auto>` | Set the depth under the rail. |
| `/metro line protection <line> above <blocks\|auto>` | Set the height over the rail. |

Sizes are 1 to 16 blocks for `each-side` and `below`, and 2 to 16 for `above`.
`auto` goes back to the value in `config.yml`.
Changes apply after the next `/metro rebuild`. The **Protection** button in the line
settings menu shows the current values and puts the command in chat.

Track between two stations of the same line uses that line's settings. So
does track from one of its stations to a junction. Track between stations of
two different lines, and track between two junctions, uses `config.yml`.

## See the area
In editor mode the edge of the protected area is drawn with pink particles
near you (`preview.protection-color` and `preview.radius` in [[Installation]]).
Four lines run along the long edges of the area. Where two tracks lie side
by side, only the outer edge is drawn.
