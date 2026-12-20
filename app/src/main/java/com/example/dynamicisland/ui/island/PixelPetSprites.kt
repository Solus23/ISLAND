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

    fun gridWidth(petStyle: NotchPetStyle): Int = when (petStyle) {
        NotchPetStyle.CYBER_CAT -> 16
        NotchPetStyle.GHOST -> 16
        NotchPetStyle.ORB -> 10
        NotchPetStyle.NONE -> 0
    }

    fun gridHeight(petStyle: NotchPetStyle): Int = when (petStyle) {
        NotchPetStyle.CYBER_CAT -> 13
        NotchPetStyle.GHOST -> 13
        NotchPetStyle.ORB -> 9
        NotchPetStyle.NONE -> 0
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

        if (wearingHeadphones && !isSleeping && petStyle != NotchPetStyle.ORB) {
            val bandColor = (if (petStyle == NotchPetStyle.CYBER_CAT) Color(0xFF38BDF8) else Color(0xFFA78BFA)).copy(alpha = alpha)
            val cupHighlight = Color.White.copy(alpha = 0.85f * alpha)
            val headCols = if (petStyle == NotchPetStyle.CYBER_CAT) 5..11 else 4..10
            val headRow = if (petStyle == NotchPetStyle.CYBER_CAT) 1 else 0
            // Crisp over-the-head band
            for (c in headCols) {
                val mappedC = if (facingRight) c else (cols - 1 - c)
                drawRect(
                    color = bandColor,
                    topLeft = Offset(originX + mappedC * snappedStep, originY + headRow * snappedStep),
                    size = cellSize
                )
            }
            // Left & right earcups
            val earRow = if (petStyle == NotchPetStyle.CYBER_CAT) 4 else 4
            val leftEarCol = if (petStyle == NotchPetStyle.CYBER_CAT) 4 else 0
            val rightEarCol = if (petStyle == NotchPetStyle.CYBER_CAT) 12 else 11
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
                        isSleeping = petStyle != NotchPetStyle.ORB && ((tick / 12) % 2 == 1),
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
                NotchPetStyle.NONE -> ""
            },
            color = Color(0xFF9CA3AF),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
