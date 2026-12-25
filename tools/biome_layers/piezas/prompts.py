# Prompts de Scenario de las piezas de los biomas (modelo gpt-image-2-5, calidad high, fondo transparent,
# referencia: biome_grassland.png): un bloque común (estilo, luz y cámara) y uno por pieza.
STYLE=("Game asset for a 2D side-view pet game. Match exactly the ART STYLE of the reference image (painted, semi-realistic storybook landscape, "
"visible soft brush strokes, crisp readable shapes, natural saturated greens). The reference only sets style, palette, light and scale: do not copy its composition. "
"LIGHT, always the same: clear midday sun from high above and slightly from the right, soft contrast, neutral white daylight, no colour tint, no haze. "
"CAMERA, always the same: eye level, straight-on side view, the ground is seen almost edge-on. "
"No characters, no animals, no buildings, no text, no frame, no border. ")
# Lo que se añade a todo lo que va suelto encima de otra capa.
PIECE=("The image is a piece that will be composited over other backgrounds: fully TRANSPARENT background, clean alpha edges, nothing behind the subject, "
"no sky, no scenery, no ground plane, no cast shadow, no glow or halo. ")
P={
'terreno':STYLE+PIECE+("SUBJECT: ONE universal ground strip that must fit a green meadow, an alpine mountain and a marsh alike. It spans the full width of the canvas, edge to edge, and fills only the bottom 36% of the canvas; "
"the upper 64% is completely empty and transparent. Its top edge is perfectly HORIZONTAL and level from left to right (no slope, no hills), finished with very short grass blades. "
"The surface is flat, even, short-cropped neutral grass, slightly olive mid-green, with subtle patches of bare earth and a few tiny pebbles, evenly distributed. Fine texture near the top edge, slightly larger toward the bottom. "
"Keep it NEUTRAL and quiet: no flowers, no tall plants, no bushes, no big rocks, no path, no water, no dark corners, no vignette, no focal point."),
'pinar':STYLE+PIECE+("SUBJECT: an asset sheet with 5 SEPARATE Scots pines (Pinus sylvestris) of a Spanish pine wood, in one row, all standing on the same invisible horizontal baseline near the bottom of the canvas, with clear empty space between them (they must NOT touch or overlap). "
"Orange-brown bare trunks in the upper part, irregular flat-topped blue-green crowns; natural, not a christmas tree. From left to right: very tall, medium, tall and slender, small young pine, very tall with a wide crown. "
"The trunk of each tree is complete to its base, which ends in a small tuft of short grass."),
'atlantico':STYLE+PIECE+("SUBJECT: an asset sheet with 5 SEPARATE broadleaf trees of the Atlantic forest of northern Spain, in one row, all standing on the same invisible horizontal baseline near the bottom of the canvas, with clear empty space between them (they must NOT touch or overlap). "
"From left to right: a big old pedunculate oak with a wide crown, a slender silver birch, a tall European beech with smooth grey trunk, a small hazel shrub-tree, a medium chestnut. Fresh summer green, slightly different greens per species, some moss on the trunks. "
"The trunk of each tree is complete to its base, which ends in a small tuft of short grass."),
'estanque':STYLE+PIECE+("SUBJECT: ONE small natural spring pond, seen from the side almost edge-on, for small birds to bathe in. A wide, very flattened horizontal ellipse, about 5 times wider than tall, centred, taking 85% of the canvas width. "
"Clear shallow turquoise-grey water, calm, with soft light ripples and neutral pale reflections (no reflected trees or mountains), a visible pebbly shallow bottom near the edge. A low, thin, irregular rim of small rounded grey stones and short grass; the FRONT rim is very low so that a bird standing in the water is visible. "
"At the back left, a tiny natural trickle of water comes out between three mossy stones. The outer edge fades into short grass blades with irregular outline, no soil disc, no thick base, not a cut-out block. No reeds, no lily pads, no flowers."),
'gramineas':STYLE+PIECE+("SUBJECT: an asset sheet with 6 SEPARATE tufts of common forage GRASSES (cocksfoot, perennial ryegrass and wild oat), in one row, all growing from the same invisible horizontal baseline, with clear empty space between them (they must NOT touch or overlap). "
"Mid-green leaves with a few straw-coloured seed heads. Different widths and heights: tall narrow, low wide, medium, tall wide, small, medium wide. Each tuft grows directly from its base, with no soil, no stones."),
'trebol':STYLE+PIECE+("SUBJECT: an asset sheet with 6 SEPARATE low clumps of common forage LEGUMES (red clover, white clover and purple-flowering alfalfa), in one row, all growing from the same invisible horizontal baseline, with clear empty space between them (they must NOT touch or overlap). "
"Dense fresh green three-part leaves with a few small pink, white and violet flower heads. Different widths and heights: low wide, medium, small, tall alfalfa, low, medium wide. Each clump grows directly from its base, with no soil, no stones."),
}


# Fondos: el de la pradera se hizo con la pradera antigua de referencia; los demás, con el de la pradera nueva.
BG=("Wide landscape BACKGROUND layer for a biome of the game. The reference image is the background of ANOTHER biome of the same set: keep exactly its painting style, light, framing, low skyline height, level ground line and calm open composition, but paint a DIFFERENT landscape. "
"Transparent sky: everything above the skyline is fully transparent (no clouds, no sky colour, no haze above the skyline). The skyline stays between 32% and 48% of the canvas height from the top. All features are DISTANT; no large trees or objects in the foreground or midground. "
"From 62% of the canvas height down to the bottom edge there is only plain, perfectly level, open short GREEN grass across the full width, with no slope and no objects: another layer will cover it. Everything reaches both side edges. ")
B={
'atlantico':"LANDSCAPE: Atlantic forest of northern Spain. Overlapping rounded hills completely covered by dense deciduous forest (oak, beech, chestnut) in deep fresh greens, soft mist lying in the valleys between them, and, closer, a continuous distant forest edge across the full width whose base meets the grass at 60%.",
'mediterraneo':"LANDSCAPE: closed Mediterranean forest of Spain. Dry hills covered by dense dark olive-green holm oaks, cork oaks and umbrella pines, patches of ochre earth and pale limestone outcrops, and, closer, a low distant band of rockrose and rosemary scrub with tiny white flowers whose base meets the grass at 60%. Warm, dry palette.",
'dehesa':"LANDSCAPE: Spanish dehesa. Very gentle wide GOLDEN dry pasture dotted with many small, well separated, round-crowned holm oaks getting smaller toward the horizon, a low blue mountain range far away, one thin dry-stone wall. The golden pasture turns gradually into short green grass at about 60%.",
'estepa':"LANDSCAPE: Spanish cereal steppe. A totally FLAT immense plain with NO TREES at all: bands of ripe golden wheat, pale stubble and ochre fallow land up to a very low straight horizon, and only two or three distant flat-topped bare clay hills. The golden cereal turns gradually into short green grass at about 60%. The skyline is at about 42% of the height.",
'ribera':"LANDSCAPE: Spanish riverside. A wide calm river crosses the whole width horizontally at about 52% to 58% of the height, reflecting the sky; on its far bank, a continuous gallery of tall slender poplars, willows and ash trees, soft green hills behind them; the near bank is a thin line of reeds meeting the grass at 60%.",
'costa':"LANDSCAPE: northern Spanish coast. Open blue-turquoise SEA up to a straight horizon at about 40% of the height, a curved pale sandy cove and green-topped rocky cliffs on the RIGHT third, two small sea stacks, thin white surf. The grass begins at about 60% behind a thin line of dune grass.",
'urbano':"LANDSCAPE: a city park in a Spanish town. Beyond the park lawn, a distant row of clipped hedges, small round park trees and two old street lamps, and behind them the low skyline of the town: warm facades, terracotta tile roofs, a church bell tower with a stork nest and a few modest modern apartment blocks. The lawn begins at about 60%. No people, no cars, no signs.",
'humedal':"LANDSCAPE: large marshland, like Donana. A completely flat marsh of golden-green reeds and sedges with winding shallow silver-blue channels and lagoons up to a low straight horizon at about 42%, a thin distant line of low trees; closer, clumps of reeds and bulrushes whose base meets the grass at 60%. No slope anywhere.",
}
# El riachuelo, con el estanque de referencia.
STREAM=STYLE.replace('Match exactly the ART STYLE of the reference image','Match exactly the ART STYLE, water colour, stones and grass rim of the pond in the reference image')+PIECE+(
"SUBJECT: ONE small natural brook, seen almost edge-on (strongly flattened by perspective), making a single wide U-shaped meander open to the RIGHT. The brook ENTERS through the right edge of the canvas in the upper part of the subject (farther away, narrower), flows left, turns around in a wide smooth bend near the left side, "
"and comes back to LEAVE through the same right edge in the lower part (nearer, wider). At both ends the water touches the right edge of the canvas and is cut straight by it. Between the two arms there is an EMPTY transparent gap. "
"The whole subject is about 2000 px wide and 620 px tall, vertically centred, and touches only the right edge. Clear shallow turquoise-grey water with soft ripples flowing along the course, visible pebbles, a low thin irregular rim of small rounded grey stones and short grass; the front rims are very low so that a bird standing in the water is visible. "
"No soil block, no thick base, no waterfall, no reeds, no bridge, no flowers.")

P["riachuelo"] = STREAM
P["cielo"] = """Game asset for a 2D side-view pet game: a SKY-ONLY background layer, fully opaque, shared by every biome (meadow, mountain, marsh, coast, town). Match exactly the painted, semi-realistic storybook style of the clouds in the reference image, but fix the reference's defects: no wedge, no V shape, no vertical beam, no hard horizontal band. SUBJECT: a perfectly SMOOTH, continuous vertical gradient of clear midday blue, deeper at the top and gradually paler toward the horizon at 50% of the canvas height; below 50% it stays an even very pale blue with nothing in it. In the upper 45%, eight to ten soft white cumulus clouds of different sizes with gentle light-grey undersides, scattered irregularly with generous blue gaps between them, some small and wispy, none cut by the left or right edges, none dominant or centred. Even brightness from left to right. Clear midday sun from high above and slightly from the right (sun not visible). Neutral, calm, no sunset colour, no rain clouds, no birds, no land, no text, no border."""
BACKGROUNDS = {**{'pradera':STYLE+("Wide landscape BACKGROUND layer for a green meadow biome, with NO TREES in the foreground or midground. Transparent sky: everything above the skyline is fully transparent (no clouds, no sky colour). "
"The composition is all distant: soft low rolling green hills with hedgerows and patchwork pastures, a hazy blue-green low mountain range on the horizon, a hint of a small lake far away. The skyline stays LOW, between 40% and 50% of the canvas height from the top. "
"From 60% of the canvas height down to the bottom edge there is only plain, level, open short green meadow across the full width, no slope, no objects, no flowers in the foreground: another layer will cover it. "
"Leave the scene open and uncluttered so that trees, a pond and plants can be placed on top later.")}, **{k: STYLE + BG + v for k, v in B.items()}}
# En el urbano se quita del bloque común la prohibición de edificios.
BACKGROUNDS["urbano"] = BACKGROUNDS["urbano"].replace("no animals, no buildings, no text", "no animals, no text")

# Ancho y alto pedidos.
SIZE = {k: (2048, 1328) for k in ("terreno", "pinar", "atlantico", "cielo", *BACKGROUNDS)}
SIZE.update({k: (2048, 1024) for k in ("estanque", "riachuelo", "gramineas", "trebol")})
