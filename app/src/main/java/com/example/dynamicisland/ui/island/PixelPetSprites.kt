package com.example.dynamicisland.ui.island

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.domain.model.NotchPetStyle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Multi-color, multi-frame crisp 2D pixel-art sprite engine for the Notch Pet.
 * Every cell is rendered with pixel-snapped drawRect (zero blur, zero mushy circles)
 * with realistic stepped shading, directional flipping, blinking, walk/float cycles,
 * sleeping Zzz, jumping stretch, and music headphones.
 */
object PixelPetSprites {

    // Palette characters mapped to rich, high-contrast colors that pop cleanly on pure #000000 AMOLED.
    private val CatPalette: Map<Char, Color> = mapOf(
        'O' to Color(0xFF4A2E1B), // Warm dark fur outline/stripes
        'D' to Color(0xFF8C5327), // Deep ginger-brown shade
        'M' to Color(0xFFC97A34), // Mid tabby amber fur
        'L' to Color(0xFFEDAA5B), // Warm golden highlight fur
        'C' to Color(0xFFFCE7C8), // Cream muzzle / chest / belly / socks
        'W' to Color(0xFFFFFFFF), // Pure white specular eye highlight / bright fur
        'P' to Color(0xFFF29AB0), // Soft pink inner ears & nose
        'E' to Color(0xFF3FD67A), // Bright emerald cat iris
        'K' to Color(0xFF14181F), // Pupil / deep eye slit
        'H' to Color(0xFF38BDF8), // Music headphones band/cup
        'G' to Color(0xFF93C5FD), // Headphones glow highlight
        'Z' to Color(0xFF94A3B8)  // Sleep Zzz pixel
    )

    private val GhostPalette: Map<Char, Color> = mapOf(
        'O' to Color(0xFF3B5A9A), // Deep spectral outline
        'D' to Color(0xFF638EDB), // Cool ectoplasm shadow
        'M' to Color(0xFFA7D3FF), // Soft ice-blue midtone
        'L' to Color(0xFFDCF0FF), // Pale glowing spirit body
        'W' to Color(0xFFFFFFFF), // Crisp pure-white top sheen
        'K' to Color(0xFF111827), // Deep hollow eye / mouth
        'E' to Color(0xFF38BDF8), // Subtle spectral cyan eye glint
        'P' to Color(0xFFF49AB8), // Soft rosy cheeks
        'S' to Color(0xFF7DD3FC), // Trailing ectoplasm sparkle
        'H' to Color(0xFFA78BFA), // Music headphones
        'G' to Color(0xFFDDD6FE), // Headphones highlight
        'Z' to Color(0xFF93C5FD)  // Sleep Zzz pixel
    )

    private val OrbPalette: Map<Char, Color> = mapOf(
        'O' to Color(0xFF1E3A5F),
        'D' to Color(0xFF2563EB),
        'M' to Color(0xFF38BDF8),
        'L' to Color(0xFFBAE6FD),
        'W' to Color(0xFFFFFFFF)
    )

    private val ShibaPalette: Map<Char, Color> = mapOf(
        'O' to Color(0xFF4A2511), // Deep espresso outline
        'D' to Color(0xFFA85A1F), // Warm cinnamon shade
        'M' to Color(0xFFDF8C33), // Golden Shiba coat
        'L' to Color(0xFFF6BE6A), // Sunlit fur highlight
        'C' to Color(0xFFFFF1D6), // Cream cheeks/chest/belly/tail tip
        'W' to Color(0xFFFFFFFF), // Specular eye highlight
        'K' to Color(0xFF15171C), // Nose & pupil
        'R' to Color(0xFFEF4444), // Red collar
        'Y' to Color(0xFFFACC15), // Gold bell tag
        'Z' to Color(0xFF93C5FD)
    )

    private val PenguinPalette: Map<Char, Color> = mapOf(
        'O' to Color(0xFF0F172A), // Deep navy-black outline
        'D' to Color(0xFF1E293B), // Slate back shadow
        'M' to Color(0xFF334155), // Tuxedo wing midtone
        'L' to Color(0xFF64748B), // Wing sheen highlight
        'C' to Color(0xFFE2E8F0), // Soft belly edge
        'W' to Color(0xFFFFFFFF), // Crisp white chest
        'B' to Color(0xFFF59E0B), // Golden beak/feet
        'A' to Color(0xFFEA580C), // Warm beak shade
        'K' to Color(0xFF020617), // Pupil
        'P' to Color(0xFFFB7185), // Rosy cheek blush
        'Z' to Color(0xFF93C5FD)
    )

    private val FoxPalette: Map<Char, Color> = mapOf(
        'O' to Color(0xFF3B1A12), // Dark outline
        'D' to Color(0xFF9A2F15), // Deep russet shadow
        'M' to Color(0xFFE05219), // Vibrant fox orange
        'L' to Color(0xFFFF8838), // Warm highlight fur
        'C' to Color(0xFFFFF3E0), // Cream tail tip/belly/cheeks
        'K' to Color(0xFF1C1917), // Dark ear tips/paws/nose
        'W' to Color(0xFFFFFFFF), // Eye glint
        'E' to Color(0xFFFBBF24), // Amber eye iris
        'Z' to Color(0xFF93C5FD)
    )

    private val BunnyPalette: Map<Char, Color> = mapOf(
        'O' to Color(0xFF52526B), // Soft lavender-gray outline
        'D' to Color(0xFFC7CADC), // Cool fur shadow
        'M' to Color(0xFFE9EAF4), // Soft cream-white coat
        'L' to Color(0xFFF7F7FC), // Bright top fur
        'W' to Color(0xFFFFFFFF), // Fluffy tail & glint
        'P' to Color(0xFFF5A3C0), // Pink inner ears & nose
        'K' to Color(0xFF1E1B2E), // Round dark eye
        'Z' to Color(0xFFC4B5FD)
    )

    private val AstroPalette: Map<Char, Color> = mapOf(
        'O' to Color(0xFF334155), // Suit seam outline
        'D' to Color(0xFF94A3B8), // Suit shadow & pack
        'M' to Color(0xFFCBD5E1), // Mid armor gray
        'L' to Color(0xFFF1F5F9), // White EVA suit
        'W' to Color(0xFFFFFFFF), // Helmet specular
        'V' to Color(0xFF06B6D4), // Cyan visor base
        'G' to Color(0xFF67E8F9), // Visor shine
        'R' to Color(0xFFF43F5E), // Mission stripe
        'F' to Color(0xFFFBBF24), // Thruster flame core
        'E' to Color(0xFFF97316), // Thruster flame tip
        'Z' to Color(0xFF7DD3FC)
    )

    private val DinoPalette: Map<Char, Color> = mapOf(
        'O' to Color(0xFF0B3D24), // Deep forest outline
        'D' to Color(0xFF15803D), // Scale shadow
        'M' to Color(0xFF22C55E), // Bright emerald body
        'L' to Color(0xFF86EFAC), // Soft lime highlight
        'S' to Color(0xFF4ADE80), // Dorsal ridge spikes
        'C' to Color(0xFFFEF08A), // Warm yellow belly
        'K' to Color(0xFF111827), // Eye pupil
        'W' to Color(0xFFFFFFFF), // Eye glint & tooth
        'P' to Color(0xFFFB7185), // Cute cheek dot
        'Z' to Color(0xFF86EFAC)
    )

    // -------------------------------------------------------------------------
    // Realistic 16x13 2D Pixel Tabby Cat (facing RIGHT by default)
    // -------------------------------------------------------------------------
    private val CatWalkFrame0 = arrayOf(
        ".......O..O.....",
        "......OPOOPL....",
        ".....OLLLLLLO...",
        ".....OLOLOLOO...",
        "O....OLEKELEKO..",
        ".O...OLCCPWCCO..",
        "..O..OMCCCCMDO..",
        "..OOOMLMMMMMDO..",
        "...OMLLMMMMMDO..",
        "...ODLMMLLCCDO..",
        "...O.OM.O.CMO...",
        "...O..O...O.O...",
        "...C..C...C.C..."
    )

    private val CatWalkFrame1 = arrayOf(
        ".......O..O.....",
        "......OPOOPL....",
        ".....OLLLLLLO...",
        ".....OLOLOLOO...",
        ".O...OLEKELEKO..",
        "..O..OLCCPWCCO..",
        "..OO.OMCCCCMDO..",
        "...OOMLMMMMMDO..",
        "...OMLLMMMMMDO..",
        "...ODLMMLLCCDO..",
        "....OM.O.CM.O...",
        "....O..O.O..O...",
        "....C..C.C..C..."
    )

    private val CatWalkFrame2 = arrayOf(
        ".......O..O.....",
        "......OPOOPL....",
        ".....OLLLLLLO...",
        ".....OLOLOLOO...",
        "..O..OLEKELEKO..",
        "..O..OLCCPWCCO..",
        "..O..OMCCCCMDO..",
        "..OOOMLMMMMMDO..",
        "...OMLLMMMMMDO..",
        "...ODLMMLLCCDO..",
        "...OM.O...O.CO..",
        "..O...O...O..O..",
        "..C...C...C..C.."
    )

    private val CatBlinkOverlay = arrayOf(
        ".......O..O.....",
        "......OPOOPL....",
        ".....OLLLLLLO...",
        ".....OLOLOLOO...",
        ".O...OODLLDDO...",
        "..O..OLCCPWCCO..",
        "..OO.OMCCCCMDO..",
        "...OOMLMMMMMDO..",
        "...OMLLMMMMMDO..",
        "...ODLMMLLCCDO..",
        "...OM.O...O.CO..",
        "...O..O...O..O..",
        "...C..C...C..C.."
    )

    private val CatSleepFrame0 = arrayOf(
        ".............Z..",
        "............Z...",
        "................",
        "................",
        ".....O..O..Z....",
        "....OPOOPL......",
        "...OLLLLLLOO....",
        "..OOMLMMMMMOO...",
        "..ODLLODLLODMO..",
        "..OMMLCCPWCCMO..",
        "..OMMMLLMMCCMO..",
        "...ODDMDDDDMO...",
        "....OOOOOOOO...."
    )

    private val CatSleepFrame1 = arrayOf(
        "................",
        "..............Z.",
        ".............Z..",
        "................",
        ".....O..O.......",
        "....OPOOPL..Z...",
        "...OLLLLLLOO....",
        "..OOMLMMMMMOO...",
        "..ODLLODLLODMO..",
        "..OMMLCCPWCCMO..",
        "..OMMMLLMMCCMO..",
        "...ODDMDDDDMO...",
        "....OOOOOOOO...."
    )

    private val CatJumpFrame = arrayOf(
        ".......O..O.....",
        "......OPOOPL....",
        ".....OLLLLLLO...",
        "O....OLOLOLOO...",
        ".O...OLEKELEKO..",
        ".O...OLCCPWCCO..",
        "..OOOMLMMMMMDO..",
        "...OMLLMMMMMDO..",
        "..O.ODLMMLLCCO..",
        "..C..O...O...C..",
        "................",
        "................",
        "................"
    )

    // -------------------------------------------------------------------------
    // Realistic 14x13 2D Pixel Ghost (shaded ectoplasm volume + trailing wisps)
    // -------------------------------------------------------------------------
    private val GhostFloatFrame0 = arrayOf(
        ".....OOOOO......",
        "...OOWWWLLOO....",
        "..OWWWWLLLMOO...",
        "..OWWWLLLLMDO...",
        ".OWWLLKELOKEO...",
        ".OWWLLKELLKEO...",
        ".OWWLPPLLLPPDO..",
        ".OMMLLLMKMMMDDO.",
        ".OMMLLLLMMMMDDO.",
        ".OMMMLLLLMMMDO..",
        "..ODDM.DMM.DDO..",
        "S..OO...OO..O...",
        "..S............."
    )

    private val GhostFloatFrame1 = arrayOf(
        ".....OOOOO......",
        "...OOWWWLLOO....",
        "..OWWWWLLLMOO...",
        "..OWWWLLLLMDO...",
        ".OWWLLKELOKEO...",
        ".OWWLLKELLKEO...",
        ".OWWLPPLLLPPDO..",
        ".OMMLLLLMMMDDO..",
        ".OMMLLLLMMMMDO..",
        ".OMMMLLLLMMMDO..",
        "..ODDM.ODDM.DO..",
        "...OO...OO...O..",
        ".S.............."
    )

    private val GhostFloatFrame2 = arrayOf(
        ".....OOOOO......",
        "...OOWWWLLOO....",
        "..OWWWWLLLMOO...",
        "..OWWWLLLLMDO...",
        ".OWWLLKELOKEO...",
        ".OWWLLKELLKEO...",
        ".OWWLPPLLLPPDO..",
        ".OMMLLLMKMMMDDO.",
        ".OMMLLLLMMMMDDO.",
        ".ODMMMLLLMMMDO..",
        ".O.DDM.DMM.DO...",
        "....OO..OO..OO..",
        "..S..S.........."
    )

    private val GhostBlinkFrame = arrayOf(
        ".....OOOOO......",
        "...OOWWWLLOO....",
        "..OWWWWLLLMOO...",
        "..OWWWLLLLMDO...",
        ".OWWLLDDLLDDDO..",
        ".OWWLLLLLLLLDO..",
        ".OWWLPPLLLPPDO..",
        ".OMMLLLLMMMDDO..",
        ".OMMLLLLMMMMDO..",
        ".OMMMLLLLMMMDO..",
        "..ODDM.ODDM.DO..",
        "...OO...OO...O..",
        "................"
    )

    private val GhostSleepFrame0 = arrayOf(
        ".............Z..",
        ".....OOOOO..Z...",
        "...OOWWWLLOO....",
        "..OWWWWLLLMOO...",
        "..OWWWLLLLMDO...",
        ".OWWLLDDLLDDDO..",
        ".OWWLLLLLLLLDO..",
        ".OWWLPPLLLPPDO..",
        ".OMMLLLLMMMDDO..",
        ".OMMLLLLMMMMDO..",
        "..ODDM.ODDM.DO..",
        "...OO...OO...O..",
        "................"
    )

    private val GhostSleepFrame1 = arrayOf(
        "..............Z.",
        ".....OOOOO...Z..",
        "...OOWWWLLOO....",
        "..OWWWWLLLMOO...",
        "..OWWWLLLLMDO...",
        ".OWWLLDDLLDDDO..",
        ".OWWLLLLLLLLDO..",
        ".OWWLPPLLLPPDO..",
        ".OMMLLLLMMMDDO..",
        ".OMMLLLLMMMMDO..",
        "..ODDM.DMM.DDO..",
        "...OO...OO..O...",
        "................"
    )

    private val OrbFrame0 = arrayOf(
        "...OOOO...",
        ".OODDDDOO.",
        ".ODMMLLDO.",
        "ODMLLWWLDO",
        "ODMLWWMMDO",
        "ODMMMMMDDO",
        ".ODDDDMDO.",
        "..OODDOO..",
        "....OO...."
    )

    private val OrbFrame1 = arrayOf(
        "...OOOO...",
        ".OODDDDOO.",
        ".ODMMLLDO.",
        "ODMLWWLLDO",
        "ODMLWMMMDO",
        "ODMMMMMDDO",
        ".ODDDDMDO.",
        "..OODDOO..",
        "....OO...."
    )

    // -------------------------------------------------------------------------
    // 16x13 2D Pixel Shiba Inu Pup (curly tail, cream cheeks, red collar + bell)
    // -------------------------------------------------------------------------
    private val ShibaWalk0 = arrayOf(
        ".......OO..OO...",
        "......OLMOOLMO..",
        ".OO..OLLLLLLLO..",
        "OCCO.OLCKCLCKO..",
        ".OMOOLCCCCKWCCO.",
        "..OOOMCCCCCCCDO.",
        "...OMLLMRYMMDO..",
        "...OMLLMMMMMDO..",
        "...ODLMLLCCCDO..",
        "...ODDMCCCMMDO..",
        "...O.OM.O.CMO...",
        "...O..O...O.O...",
        "...C..C...C.C..."
    )

    private val ShibaWalk1 = arrayOf(
        ".......OO..OO...",
        "......OLMOOLMO..",
        "..OO.OLLLLLLLO..",
        ".OCCOOLCKCLCKO..",
        "..OMOOLCCCCKWCCO",
        "...OOMCCCCCCCDO.",
        "...OMLLMRYMMDO..",
        "...OMLLMMMMMDO..",
        "...ODLMLLCCCDO..",
        "...ODDMCCCMMDO..",
        "....OM.O.CM.O...",
        "....O..O.O..O...",
        "....C..C.C..C..."
    )

    private val ShibaSleep = arrayOf(
        ".............Z..",
        "............Z...",
        "................",
        ".......OO..OO...",
        "......OLMOOLMO..",
        "....OOLLLLLLLO..",
        "..OCCOLLDDLLDDO.",
        "..OMMMLCCCKWCCO.",
        "..OMMLLMRYMMMDO.",
        "...ODLMLLCCCDO..",
        "...ODDDMMDDDMO..",
        "....OOOOOOOOO...",
        "................"
    )

    // -------------------------------------------------------------------------
    // 16x13 2D Pixel Tuxedo Penguin (waddling orange feet, rosy cheeks)
    // -------------------------------------------------------------------------
    private val PenguinWalk0 = arrayOf(
        "......OOOOO.....",
        "....OOMMMMDOO...",
        "...OMMDDDDMMMO..",
        "...OMDMWWMWDMO..",
        "...OMDKWKWKDMO..",
        "...OMDPWWWBABOO.",
        "...OMMWWWWWWMO..",
        "..ODMMWWWWWWMO..",
        "..ODMCWWWWWCDO..",
        "...OMMCCCCCMDO..",
        "....OODMMMDOO...",
        "....OBBO.OBBO...",
        "....OOOO.OOOO..."
    )

    private val PenguinWalk1 = arrayOf(
        "......OOOOO.....",
        "....OOMMMMDOO...",
        "...OMMDDDDMMMO..",
        "...OMDMWWMWDMO..",
        "...OMDKWKWKDMO..",
        "...OMDPWWWBABOO.",
        "..ODMMWWWWWWMO..",
        "...OMMWWWWWWMO..",
        "...OMMWWWWWCDO..",
        "...OMMCCCCCMDO..",
        "....OODMMMDOO...",
        "...OBBO..OBBO...",
        "...OOOO..OOOO..."
    )

    private val PenguinSleep = arrayOf(
        ".............Z..",
        "......OOOOO.Z...",
        "....OOMMMMDOO...",
        "...OMMDDDDMMMO..",
        "...OMDDDDDDDMO..",
        "...OMDPWWWBABOO.",
        "...OMMWWWWWWMO..",
        "...OMMWWWWWWMO..",
        "...ODMCWWWWCDO..",
        "...OMMCCCCCMDO..",
        "....OODMMMDOO...",
        "....OBBO.OBBO...",
        "....OOOO.OOOO..."
    )

    // -------------------------------------------------------------------------
    // 16x13 2D Pixel Red Fox (bushy cream-tipped tail, dark ear tips & paws)
    // -------------------------------------------------------------------------
    private val FoxWalk0 = arrayOf(
        ".......OK..KO...",
        "......OMLOOMLO..",
        "OO...OLLLLLLLO..",
        "CCOO.OLEKELEKO..",
        "CCMMOOMCCCCWKOO.",
        ".OMMMOMLMMMCCDO.",
        "..OOMMLMMMMMDO..",
        "...OMLLMMMMMDO..",
        "...ODLMLLCCCDO..",
        "...ODDM..MM.DO..",
        "...O.OM..O..MO..",
        "...K..K..K..K...",
        "...O..O..O..O..."
    )

    private val FoxWalk1 = arrayOf(
        ".......OK..KO...",
        "......OMLOOMLO..",
        ".OO..OLLLLLLLO..",
        "CCOO.OLEKELEKO..",
        ".CMMOOMCCCCWKOO.",
        "..OMMOMLMMMCCDO.",
        "...OMMLMMMMMDO..",
        "...OMLLMMMMMDO..",
        "...ODLMLLCCCDO..",
        "....ODM..MM.DO..",
        "....OM.O.O.MO...",
        "....K..K.K..K...",
        "....O..O.O..O..."
    )

    private val FoxSleep = arrayOf(
        ".............Z..",
        "............Z...",
        ".......OK..KO...",
        "......OMLOOMLO..",
        "....OOLLLLLLLO..",
        "..CCMMOMDMMMDDO.",
        "..CCMMMLCCCWKOO.",
        "..OMMMLMMMMMDO..",
        "...ODLMLLCCCDO..",
        "...ODDDMMDDDMO..",
        "....OOOOOOOOO...",
        "................",
        "................"
    )

    // -------------------------------------------------------------------------
    // 16x13 2D Pixel Hop Bunny (tall pink ears, fluffy cotton tail, bouncy hop)
    // -------------------------------------------------------------------------
    private val BunnyWalk0 = arrayOf(
        "......OO..OO....",
        "......OPO.OPO...",
        "......OPLOOPO...",
        "......OMMLLMO...",
        ".....OLLLLLLMO..",
        ".....OLLKWKLMO..",
        "..WW.OMLPPPLMO..",
        ".WWWOOMLLLLMMO..",
        ".OWWOOMLLMMMDO..",
        "..OO.ODMMLMMDO..",
        ".....O.OM.O.MO..",
        ".....O..O...O...",
        ".....O..O...O..."
    )

    private val BunnyWalk1 = arrayOf(
        ".....OO..OO.....",
        ".....OPO.OPO....",
        ".....OPLOOPO....",
        "......OMMLLMO...",
        ".....OLLLLLLMO..",
        ".....OLLKWKLMO..",
        ".WW..OMLPPPLMO..",
        ".WWWOOMLLLLMMO..",
        "..WWOOMLLMMMDO..",
        "....O.DMMLMMDO..",
        "...O...O..O..O..",
        "................",
        "................"
    )

    private val BunnySleep = arrayOf(
        ".............Z..",
        "............Z...",
        ".....OOO.OOO....",
        "....OPPLOPPLO...",
        "....OMMLLLLMO...",
        "..WWOOLDDLLDMO..",
        ".WWWOMLPPPLMMO..",
        "..OOOMLLLLMMDO..",
        "...ODMMLLMMMDO..",
        "....OOOOOOOOO...",
        "................",
        "................",
        "................"
    )

    // -------------------------------------------------------------------------
    // 16x13 2D Pixel Astronaut (reflective cyan visor + flickering jetpack)
    // -------------------------------------------------------------------------
    private val AstroWalk0 = arrayOf(
        ".....OOOOOO.....",
        "...OOWWLLLLMOO..",
        "...OWWLVVVGGOO..",
        "...OLLVVVVGGOO..",
        "..OOMLMRMMRMDO..",
        ".ODDOLLLLLLLMDO.",
        ".ODDOLMLMMLMDO..",
        ".ODDOLMLMMLMDO..",
        ".FE..OOMMMMMO...",
        "..F..O.OL.LO.O..",
        ".....O.OD.DO.O..",
        ".....O..O.O..O..",
        ".....O..O.O..O.."
    )

    private val AstroWalk1 = arrayOf(
        ".....OOOOOO.....",
        "...OOWWLLLLMOO..",
        "...OWWLVVVGGOO..",
        "...OLLVVVVGGOO..",
        "..OOMLMRMMRMDO..",
        ".ODDOLLLLLLLMDO.",
        ".ODDOLMLMMLMDO..",
        ".ODDOLMLMMLMDO..",
        ".EF..OOMMMMMO...",
        ".E...O..OL.LO...",
        ".....O..OD.DO...",
        "......O.O.O.O...",
        "......O.O.O.O..."
    )

    // -------------------------------------------------------------------------
    // 16x13 2D Pixel Mini Dino (emerald T-Rex, glowing dorsal spikes, yellow belly)
    // -------------------------------------------------------------------------
    private val DinoWalk0 = arrayOf(
        ".......OOOOOO...",
        "......OSSSSMMO..",
        ".....OSLLLLMMO..",
        ".....OMLMKWLMO..",
        ".....OMLMMMMWO..",
        ".....OMMMMMDOO..",
        "O...OSLMMMCCDO..",
        "OO.OSSMMMMCCDO..",
        ".OOMLMMMMMCCDO..",
        "..OODMMMMMMCDO..",
        "...O.OM.O.CMO...",
        "...O..O...O.O...",
        "...O..O...O.O..."
    )

    private val DinoWalk1 = arrayOf(
        ".......OOOOOO...",
        "......OSSSSMMO..",
        ".....OSLLLLMMO..",
        ".....OMLMKWLMO..",
        ".....OMLMMMMWO..",
        ".....OMMMMMDOO..",
        ".O..OSLMMMCCDO..",
        ".OOOSSMMMMCCDO..",
        "..OMLMMMMMCCDO..",
        "..OODMMMMMMCDO..",
        "....OM.O.CM.O...",
        "....O..O.O..O...",
        "....O..O.O..O..."
    )

    private val DinoSleep = arrayOf(
        ".............Z..",
        "............Z...",
        ".......OOOOOO...",
        "......OSSSSMMO..",
        ".....OSLLLLMMO..",
        ".....OMLDDDDMO..",
        "....OSLMMMCCDO..",
        "..OOSSMMMMCCDO..",
        "..OMLMMMMMCCDO..",
        "..OODMMCMMMCDO..",
        "...OOOOOOOOOO...",
        "................",
        "................"
    )

    fun gridWidth(petStyle: NotchPetStyle): Int = when (petStyle) {
        NotchPetStyle.ORB -> 10
        NotchPetStyle.NONE -> 0
        else -> 16
    }

    fun gridHeight(petStyle: NotchPetStyle): Int = when (petStyle) {
        NotchPetStyle.ORB -> 9
        NotchPetStyle.NONE -> 0
        else -> 13
    }

    /**
     * Draws the chosen 2D pixel pet sprite crisp and pixel-snapped on any Compose [DrawScope].
     *
     * @param topLeftPx top-left coordinate of the sprite grid in pixels.
     * @param pixelSizePx size of a single pixel cell in pixels.
     * @param frameIndex monotonic animation tick (used for walk cycle, bob, blink, Zzz).
     * @param facingRight flips sprite horizontally when walking/gliding left.
     * @param alpha overall opacity multiplier (0..1).
     */
    fun DrawScope.drawPetSprite(
        petStyle: NotchPetStyle,
        topLeftPx: Offset,
        pixelSizePx: Float,
        frameIndex: Int,
        facingRight: Boolean,
        isSleeping: Boolean,
        isJumping: Boolean,
        wearingHeadphones: Boolean,
        accentColor: Color,
        alpha: Float = 1f
    ) {
        if (petStyle == NotchPetStyle.NONE || alpha <= 0.01f || pixelSizePx <= 0.2f) return

        val (rows, palette) = when (petStyle) {
            NotchPetStyle.CYBER_CAT -> {
                val frame = when {
                    isSleeping -> if ((frameIndex / 3) % 2 == 0) CatSleepFrame0 else CatSleepFrame1
                    isJumping -> CatJumpFrame
                    (frameIndex % 17) == 0 -> CatBlinkOverlay
                    else -> when (frameIndex % 3) {
                        0 -> CatWalkFrame0
                        1 -> CatWalkFrame1
                        else -> CatWalkFrame2
                    }
                }
                frame to CatPalette
            }
            NotchPetStyle.GHOST -> {
                val frame = when {
                    isSleeping -> if ((frameIndex / 3) % 2 == 0) GhostSleepFrame0 else GhostSleepFrame1
                    (frameIndex % 19) == 0 -> GhostBlinkFrame
                    else -> when (frameIndex % 3) {
                        0 -> GhostFloatFrame0
                        1 -> GhostFloatFrame1
                        else -> GhostFloatFrame2
                    }
                }
                frame to GhostPalette
            }
            NotchPetStyle.ORB -> {
                val frame = if (frameIndex % 2 == 0) OrbFrame0 else OrbFrame1
                frame to OrbPalette
            }
            NotchPetStyle.SHIBA -> {
                val frame = if (isSleeping) ShibaSleep else if (frameIndex % 2 == 0) ShibaWalk0 else ShibaWalk1
                frame to ShibaPalette
            }
            NotchPetStyle.PENGUIN -> {
                val frame = if (isSleeping) PenguinSleep else if (frameIndex % 2 == 0) PenguinWalk0 else PenguinWalk1
                frame to PenguinPalette
            }
            NotchPetStyle.FOX -> {
                val frame = if (isSleeping) FoxSleep else if (frameIndex % 2 == 0) FoxWalk0 else FoxWalk1
                frame to FoxPalette
            }
            NotchPetStyle.BUNNY -> {
                val frame = if (isSleeping) BunnySleep else if (frameIndex % 2 == 0) BunnyWalk0 else BunnyWalk1
                frame to BunnyPalette
            }
            NotchPetStyle.ASTRONAUT -> {
                val frame = if (frameIndex % 2 == 0) AstroWalk0 else AstroWalk1
                frame to AstroPalette
            }
            NotchPetStyle.DINOSAUR -> {
                val frame = if (isSleeping) DinoSleep else if (frameIndex % 2 == 0) DinoWalk0 else DinoWalk1
                frame to DinoPalette
            }
            NotchPetStyle.NONE -> return
        }

        val cols = rows.firstOrNull()?.length ?: return
        val snappedStep = pixelSizePx.coerceAtLeast(1f)
        val originX = topLeftPx.x.roundToInt().toFloat()
        val originY = topLeftPx.y.roundToInt().toFloat()
        // Slight overlap (0.35px) prevents hairline gaps between adjacent pixel rects on fractional densities.
        val cellSize = Size(snappedStep + 0.35f, snappedStep + 0.35f)

        for (r in rows.indices) {
            val rowStr = rows[r]
            val py = originY + r * snappedStep
            for (c in 0 until rowStr.length) {
                val ch = rowStr[c]
                if (ch == '.') continue
                val rawColor = palette[ch] ?: continue
                val drawColor = if (petStyle == NotchPetStyle.ORB && ch == 'M') {
                    accentColor.copy(alpha = alpha)
                } else {
                    rawColor.copy(alpha = rawColor.alpha * alpha)
                }
                val drawCol = if (facingRight) c else (cols - 1 - c)
                val px = originX + drawCol * snappedStep
                drawRect(
                    color = drawColor,
                    topLeft = Offset(px, py),
                    size = cellSize
                )
            }
        }

        if (wearingHeadphones && !isSleeping && petStyle != NotchPetStyle.ORB && petStyle != NotchPetStyle.ASTRONAUT) {
            val bandColor = when (petStyle) {
                NotchPetStyle.CYBER_CAT, NotchPetStyle.SHIBA -> Color(0xFF38BDF8)
                NotchPetStyle.GHOST -> Color(0xFFA78BFA)
                NotchPetStyle.BUNNY -> Color(0xFFF472B6)
                NotchPetStyle.DINOSAUR -> Color(0xFFFACC15)
                else -> Color(0xFF38BDF8)
            }.copy(alpha = alpha)
            val cupHighlight = Color.White.copy(alpha = 0.85f * alpha)
            val headCols = 5..11
            val headRow = if (petStyle == NotchPetStyle.GHOST || petStyle == NotchPetStyle.PENGUIN) 0 else 1
            for (c in headCols) {
                val mappedC = if (facingRight) c else (cols - 1 - c)
                drawRect(
                    color = bandColor,
                    topLeft = Offset(originX + mappedC * snappedStep, originY + headRow * snappedStep),
                    size = cellSize
                )
            }
            val earRow = 4
            val leftEarCol = if (petStyle == NotchPetStyle.GHOST) 0 else 4
            val rightEarCol = if (petStyle == NotchPetStyle.GHOST) 11 else 12
            listOf(leftEarCol, rightEarCol).forEach { ec ->
                val mappedC = if (facingRight) ec else (cols - 1 - ec)
                drawRect(
                    color = bandColor,
                    topLeft = Offset(originX + mappedC * snappedStep, originY + earRow * snappedStep),
                    size = Size(snappedStep + 0.35f, snappedStep * 2f + 0.35f)
                )
                drawRect(
                    color = cupHighlight,
                    topLeft = Offset(originX + mappedC * snappedStep, originY + earRow * snappedStep),
                    size = Size((snappedStep * 0.65f).coerceAtLeast(1f), (snappedStep * 0.65f).coerceAtLeast(1f))
                )
            }
        }
    }
}

/**
 * Zoomed-in crisp 2D pixel-art preview strip displayed inside Appearance Settings
 * showing the live animated walk/float cycle and music headphones state.
 */
@Composable
fun PixelPetShowcasePreview(
    petStyle: NotchPetStyle,
    accentColor: Color,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    if (petStyle == NotchPetStyle.NONE) return
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(reducedMotion, petStyle) {
        if (reducedMotion) return@LaunchedEffect
        while (true) {
            delay(200L)
            tick = (tick + 1) % 10_000
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF000000))
            .border(1.dp, Color(0xFF232734), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("pixel_pet_preview"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Canvas(modifier = Modifier.size(width = 48.dp, height = 39.dp)) {
                val gW = PixelPetSprites.gridWidth(petStyle)
                val gH = PixelPetSprites.gridHeight(petStyle)
                val step = minOf(size.width / gW, size.height / gH)
                val ox = (size.width - gW * step) / 2f
                val oy = (size.height - gH * step) / 2f
                with(PixelPetSprites) {
                    drawPetSprite(
                        petStyle = petStyle,
                        topLeftPx = Offset(ox, oy),
                        pixelSizePx = step,
                        frameIndex = if (reducedMotion) 0 else tick,
                        facingRight = true,
                        isSleeping = false,
                        isJumping = false,
                        wearingHeadphones = false,
                        accentColor = accentColor,
                        alpha = 1f
                    )
                }
            }
            Box(
                modifier = Modifier
                    .height(24.dp)
                    .background(Color(0xFF1F2430))
                    .size(width = 1.dp, height = 24.dp)
            )
            Canvas(modifier = Modifier.size(width = 48.dp, height = 39.dp)) {
                val gW = PixelPetSprites.gridWidth(petStyle)
                val gH = PixelPetSprites.gridHeight(petStyle)
                val step = minOf(size.width / gW, size.height / gH)
                val ox = (size.width - gW * step) / 2f
                val oy = (size.height - gH * step) / 2f
                with(PixelPetSprites) {
                    drawPetSprite(
                        petStyle = petStyle,
                        topLeftPx = Offset(ox, oy),
                        pixelSizePx = step,
                        frameIndex = if (reducedMotion) 0 else tick + 1,
                        facingRight = false,
                        isSleeping = petStyle != NotchPetStyle.ORB && petStyle != NotchPetStyle.ASTRONAUT && ((tick / 12) % 2 == 1),
                        isJumping = false,
                        wearingHeadphones = true,
                        accentColor = accentColor,
                        alpha = 1f
                    )
                }
            }
        }
        Text(
            text = when (petStyle) {
                NotchPetStyle.CYBER_CAT -> "Tabby 2D • Blink & Tail"
                NotchPetStyle.GHOST -> "Spirit 2D • Float & Wisp"
                NotchPetStyle.ORB -> "Orb 2D • Shaded Pulse"
                NotchPetStyle.SHIBA -> "Shiba 2D • Collar & Wag"
                NotchPetStyle.PENGUIN -> "Penguin 2D • Tuxedo Waddle"
                NotchPetStyle.FOX -> "Fox 2D • Bushy Trot"
                NotchPetStyle.BUNNY -> "Bunny 2D • Bouncy Hop"
                NotchPetStyle.ASTRONAUT -> "Astro 2D • Low-G Walk"
                NotchPetStyle.DINOSAUR -> "Dino 2D • Stomp & Ridge"
                NotchPetStyle.NONE -> ""
            },
            color = Color(0xFF9CA3AF),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
