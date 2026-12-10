package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.data.CompanionType
import com.example.data.DecorItem
import kotlin.math.PI
import kotlin.math.sin

private val PetOutline = Color(0xFFD9CDB5)
private val PetEyeDark = Color(0xFF3D3A2C)
private val PetPink = Color(0xFFFFB6C8)
private val PetBlush = Color(0xFFFFC1D0)
private val PetNosePink = Color(0xFFFF8FA8)
private val CatOrange = Color(0xFFF4B26A)
private val CatTailOrange = Color(0xFFE8964A)
private val CatCream = Color(0xFFFFF3DF)
private val CatStripe = Color(0xFFD9822B)
private val FoxOrange = Color(0xFFF07A2C)
private val FoxFoot = Color(0xFF6B3A1E)
private val FoxDark = Color(0xFF3D2A1E)

fun DrawScope.drawCompanionIn100x100(
    type: CompanionType,
    isSleeping: Boolean,
    isCheering: Boolean,
    blinkScaleY: Float,
    breathScaleY: Float,
    tailAngle: Float,
    cheerOffsetY: Float,
    zzProgress: Float,
) {
    translate(top = cheerOffsetY) {
        when (type) {
            CompanionType.BUNNY -> drawBunny(isSleeping, isCheering, blinkScaleY, breathScaleY, tailAngle)
            CompanionType.CAT -> drawCat(isSleeping, isCheering, blinkScaleY, breathScaleY, tailAngle)
            CompanionType.FOX -> drawFox(isSleeping, isCheering, blinkScaleY, breathScaleY, tailAngle)
        }
        if (isSleeping) {
            drawSleepingZzz(zzProgress)
        }
    }
}

private fun DrawScope.drawSleepingZzz(progress: Float) {
    val zAlpha = ((1f - progress) * 1.4f).coerceIn(0f, 1f)
    val driftX = progress * 10f
    val driftY = -progress * 18f
    val color = Color(0xFF6A7FBF).copy(alpha = zAlpha)
    val stroke = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val zPath = Path().apply {
        moveTo(69f + driftX, 28f + driftY)
        lineTo(76f + driftX, 28f + driftY)
        lineTo(69f + driftX, 36f + driftY)
        lineTo(76f + driftX, 36f + driftY)
    }
    drawPath(zPath, color = color, style = stroke)
    val zSmall = Path().apply {
        moveTo(78f + driftX * 0.7f, 18f + driftY * 0.8f)
        lineTo(83f + driftX * 0.7f, 18f + driftY * 0.8f)
        lineTo(78f + driftX * 0.7f, 24f + driftY * 0.8f)
        lineTo(83f + driftX * 0.7f, 24f + driftY * 0.8f)
    }
    drawPath(zSmall, color = color.copy(alpha = zAlpha * 0.85f), style = stroke)
}

private fun DrawScope.drawPetEyes(
    leftX: Float,
    rightX: Float,
    eyeY: Float,
    isSleeping: Boolean,
    isCheering: Boolean,
    blinkScaleY: Float,
    eyeColor: Color,
) {
    if (isSleeping) {
        val stroke = Stroke(width = 2f, cap = StrokeCap.Round)
        val p = Path().apply {
            moveTo(leftX - 3f, eyeY)
            quadraticTo(leftX, eyeY + 3.2f, leftX + 3f, eyeY)
            moveTo(rightX - 3f, eyeY)
            quadraticTo(rightX, eyeY + 3.2f, rightX + 3f, eyeY)
        }
        drawPath(p, color = eyeColor, style = stroke)
    } else if (isCheering) {
        val stroke = Stroke(width = 2.2f, cap = StrokeCap.Round)
        val p = Path().apply {
            moveTo(leftX - 3.2f, eyeY + 1f)
            quadraticTo(leftX, eyeY - 4.2f, leftX + 3.2f, eyeY + 1f)
            moveTo(rightX - 3.2f, eyeY + 1f)
            quadraticTo(rightX, eyeY - 4.2f, rightX + 3.2f, eyeY + 1f)
        }
        drawPath(p, color = eyeColor, style = stroke)
    } else {
        scale(scaleX = 1f, scaleY = blinkScaleY, pivot = Offset(50f, eyeY)) {
            drawCircle(eyeColor, radius = 2.8f, center = Offset(leftX, eyeY))
            drawCircle(eyeColor, radius = 2.8f, center = Offset(rightX, eyeY))
            drawCircle(Color.White, radius = 1f, center = Offset(leftX - 1f, eyeY - 1f))
            drawCircle(Color.White, radius = 1f, center = Offset(rightX - 1f, eyeY - 1f))
        }
    }
}

private fun DrawScope.drawBunny(
    isSleeping: Boolean,
    isCheering: Boolean,
    blinkScaleY: Float,
    breathScaleY: Float,
    tailAngle: Float,
) {
    val outline = Stroke(width = 1.4f)
    rotate(tailAngle, pivot = Offset(70f, 86f)) {
        drawCircle(Color.White, radius = 7f, center = Offset(76f, 82f))
        drawCircle(PetOutline, radius = 7f, center = Offset(76f, 82f), style = outline)
    }
    scale(scaleX = 1f, scaleY = breathScaleY, pivot = Offset(50f, 94f)) {
        drawOval(Color.White, topLeft = Offset(27f, 55f), size = Size(46f, 38f))
        drawOval(PetOutline, topLeft = Offset(27f, 55f), size = Size(46f, 38f), style = outline)
        drawOval(Color.White, topLeft = Offset(25f, 86f), size = Size(18f, 10f))
        drawOval(PetOutline, topLeft = Offset(25f, 86f), size = Size(18f, 10f), style = outline)
        drawOval(Color.White, topLeft = Offset(57f, 86f), size = Size(18f, 10f))
        drawOval(PetOutline, topLeft = Offset(57f, 86f), size = Size(18f, 10f), style = outline)
    }
    // Ears
    rotate(-10f, pivot = Offset(39f, 24f)) {
        drawOval(Color.White, topLeft = Offset(32f, 5f), size = Size(14f, 38f))
        drawOval(PetOutline, topLeft = Offset(32f, 5f), size = Size(14f, 38f), style = outline)
        drawOval(PetPink, topLeft = Offset(35.6f, 13f), size = Size(6.8f, 26f))
    }
    rotate(10f, pivot = Offset(61f, 24f)) {
        drawOval(Color.White, topLeft = Offset(54f, 5f), size = Size(14f, 38f))
        drawOval(PetOutline, topLeft = Offset(54f, 5f), size = Size(14f, 38f), style = outline)
        drawOval(PetPink, topLeft = Offset(57.6f, 13f), size = Size(6.8f, 26f))
    }
    // Head
    drawCircle(Color.White, radius = 19f, center = Offset(50f, 52f))
    drawCircle(PetOutline, radius = 19f, center = Offset(50f, 52f), style = outline)
    drawOval(PetBlush, topLeft = Offset(32.8f, 56.2f), size = Size(8.4f, 5.6f))
    drawOval(PetBlush, topLeft = Offset(58.8f, 56.2f), size = Size(8.4f, 5.6f))
    drawPetEyes(43f, 57f, 52f, isSleeping, isCheering, blinkScaleY, PetEyeDark)

    val nose = Path().apply {
        moveTo(47.5f, 57f)
        lineTo(52.5f, 57f)
        lineTo(50f, 60f)
        close()
    }
    drawPath(nose, PetNosePink)
    val mouth = Path().apply {
        moveTo(50f, 60f)
        quadraticTo(47f, 63f, 44.5f, 61f)
        moveTo(50f, 60f)
        quadraticTo(53f, 63f, 55.5f, 61f)
    }
    drawPath(mouth, Color(0xFF8A5A5A), style = Stroke(width = 1.3f, cap = StrokeCap.Round))
}

private fun DrawScope.drawCat(
    isSleeping: Boolean,
    isCheering: Boolean,
    blinkScaleY: Float,
    breathScaleY: Float,
    tailAngle: Float,
) {
    val outline = Stroke(width = 1.4f)
    rotate(tailAngle, pivot = Offset(70f, 86f)) {
        val tail = Path().apply {
            moveTo(70f, 86f)
            quadraticTo(94f, 86f, 88f, 62f)
            quadraticTo(86f, 56f, 80f, 60f)
        }
        drawPath(tail, CatTailOrange, style = Stroke(width = 9f, cap = StrokeCap.Round))
    }
    scale(scaleX = 1f, scaleY = breathScaleY, pivot = Offset(50f, 94f)) {
        drawOval(CatOrange, topLeft = Offset(28f, 56f), size = Size(44f, 38f))
        drawOval(PetOutline, topLeft = Offset(28f, 56f), size = Size(44f, 38f), style = outline)
        drawOval(CatCream, topLeft = Offset(40f, 68f), size = Size(20f, 24f))
        drawOval(CatOrange, topLeft = Offset(27f, 86.5f), size = Size(16f, 9f))
        drawOval(PetOutline, topLeft = Offset(27f, 86.5f), size = Size(16f, 9f), style = outline)
        drawOval(CatOrange, topLeft = Offset(57f, 86.5f), size = Size(16f, 9f))
        drawOval(PetOutline, topLeft = Offset(57f, 86.5f), size = Size(16f, 9f), style = outline)
    }
    // Ears
    val leftEar = Path().apply { moveTo(32f, 42f); lineTo(32f, 18f); lineTo(48f, 31f); close() }
    val rightEar = Path().apply { moveTo(68f, 42f); lineTo(68f, 18f); lineTo(52f, 31f); close() }
    val leftInner = Path().apply { moveTo(36f, 36f); lineTo(36f, 25f); lineTo(43f, 31f); close() }
    val rightInner = Path().apply { moveTo(64f, 36f); lineTo(64f, 25f); lineTo(57f, 31f); close() }
    drawPath(leftEar, CatOrange); drawPath(leftEar, PetOutline, style = outline)
    drawPath(rightEar, CatOrange); drawPath(rightEar, PetOutline, style = outline)
    drawPath(leftInner, PetPink); drawPath(rightInner, PetPink)

    // Head
    drawCircle(CatOrange, radius = 20f, center = Offset(50f, 50f))
    drawCircle(PetOutline, radius = 20f, center = Offset(50f, 50f), style = outline)
    drawLine(CatStripe, Offset(50f, 31f), Offset(50f, 37f), strokeWidth = 2f, cap = StrokeCap.Round)
    drawLine(CatStripe, Offset(43f, 32f), Offset(44f, 38f), strokeWidth = 2f, cap = StrokeCap.Round)
    drawLine(CatStripe, Offset(57f, 32f), Offset(56f, 38f), strokeWidth = 2f, cap = StrokeCap.Round)
    drawOval(CatCream, topLeft = Offset(41f, 51f), size = Size(18f, 12f))

    drawPetEyes(42f, 58f, 49f, isSleeping, isCheering, blinkScaleY, PetEyeDark)

    val nose = Path().apply { moveTo(47.5f, 54.5f); lineTo(52.5f, 54.5f); lineTo(50f, 57f); close() }
    drawPath(nose, PetNosePink)
    val mouth = Path().apply {
        moveTo(50f, 57f); quadraticTo(47f, 60f, 44f, 58f)
        moveTo(50f, 57f); quadraticTo(53f, 60f, 56f, 58f)
    }
    drawPath(mouth, Color(0xFF8A5A3A), style = Stroke(width = 1.3f, cap = StrokeCap.Round))
    val whiskerColor = Color(0xFFB88A5A)
    drawLine(whiskerColor, Offset(28f, 54f), Offset(38f, 56f), strokeWidth = 1.1f, cap = StrokeCap.Round)
    drawLine(whiskerColor, Offset(28f, 60f), Offset(38f, 58f), strokeWidth = 1.1f, cap = StrokeCap.Round)
    drawLine(whiskerColor, Offset(72f, 54f), Offset(62f, 56f), strokeWidth = 1.1f, cap = StrokeCap.Round)
    drawLine(whiskerColor, Offset(72f, 60f), Offset(62f, 58f), strokeWidth = 1.1f, cap = StrokeCap.Round)
}

private fun DrawScope.drawFox(
    isSleeping: Boolean,
    isCheering: Boolean,
    blinkScaleY: Float,
    breathScaleY: Float,
    tailAngle: Float,
) {
    val outline = Stroke(width = 1.4f)
    rotate(tailAngle, pivot = Offset(72f, 86f)) {
        rotate(35f, pivot = Offset(80f, 76f)) {
            drawOval(FoxOrange, topLeft = Offset(71.5f, 58f), size = Size(17f, 36f))
            drawOval(PetOutline, topLeft = Offset(71.5f, 58f), size = Size(17f, 36f), style = outline)
        }
        rotate(35f, pivot = Offset(88f, 62f)) {
            drawOval(Color.White, topLeft = Offset(83f, 55.5f), size = Size(10f, 13f))
        }
    }
    scale(scaleX = 1f, scaleY = breathScaleY, pivot = Offset(50f, 94f)) {
        drawOval(FoxOrange, topLeft = Offset(29f, 56f), size = Size(42f, 38f))
        drawOval(PetOutline, topLeft = Offset(29f, 56f), size = Size(42f, 38f), style = outline)
        drawOval(Color.White, topLeft = Offset(39f, 67f), size = Size(22f, 26f))
        drawOval(FoxFoot, topLeft = Offset(29.5f, 86.5f), size = Size(15f, 9f))
        drawOval(PetOutline, topLeft = Offset(29.5f, 86.5f), size = Size(15f, 9f), style = outline)
        drawOval(FoxFoot, topLeft = Offset(55.5f, 86.5f), size = Size(15f, 9f))
        drawOval(PetOutline, topLeft = Offset(55.5f, 86.5f), size = Size(15f, 9f), style = outline)
    }
    val lEar = Path().apply { moveTo(30f, 44f); lineTo(27f, 18f); lineTo(46f, 33f); close() }
    val rEar = Path().apply { moveTo(70f, 44f); lineTo(73f, 18f); lineTo(54f, 33f); close() }
    val lIn = Path().apply { moveTo(31f, 37f); lineTo(29.5f, 25f); lineTo(40f, 33f); close() }
    val rIn = Path().apply { moveTo(69f, 37f); lineTo(70.5f, 25f); lineTo(60f, 33f); close() }
    drawPath(lEar, FoxOrange); drawPath(lEar, PetOutline, style = outline)
    drawPath(rEar, FoxOrange); drawPath(rEar, PetOutline, style = outline)
    drawPath(lIn, FoxDark); drawPath(rIn, FoxDark)

    val head = Path().apply {
        moveTo(50f, 69f)
        lineTo(26f, 51f)
        quadraticTo(29f, 31f, 50f, 32f)
        quadraticTo(71f, 31f, 74f, 51f)
        close()
    }
    val cheeks = Path().apply {
        moveTo(50f, 69f)
        lineTo(29f, 53f)
        quadraticTo(40f, 58f, 50f, 55f)
        quadraticTo(60f, 58f, 71f, 53f)
        close()
    }
    drawPath(head, FoxOrange); drawPath(head, PetOutline, style = outline)
    drawPath(cheeks, Color.White)

    drawPetEyes(41f, 59f, 48f, isSleeping, isCheering, blinkScaleY, FoxDark)

    drawCircle(FoxDark, radius = 3f, center = Offset(50f, 61f))
    val mouth = Path().apply {
        moveTo(50f, 64f); quadraticTo(47f, 67f, 44f, 65f)
        moveTo(50f, 64f); quadraticTo(53f, 67f, 56f, 65f)
    }
    drawPath(mouth, FoxDark, style = Stroke(width = 1.3f, cap = StrokeCap.Round))
}

fun DrawScope.drawDecorAtOrigin(
    item: DecorItem,
    swayAngle: Float,
    spinDegrees: Float,
    floatOffsetY: Float,
    petalProgress: Float,
) {
    when (item) {
        DecorItem.LANTERN -> {
            drawRect(Color(0xFF9A9584), topLeft = Offset(-5f, -8f), size = Size(10f, 8f))
            drawRect(Color(0xFFA8A392), topLeft = Offset(-2.5f, -24f), size = Size(5f, 17f))
            drawRoundRect(Color(0xFFB9B4A1), topLeft = Offset(-9f, -37f), size = Size(18f, 14f), cornerRadius = CornerRadius(2f))
            drawRoundRect(Color(0xFFFFD45E), topLeft = Offset(-5f, -34f), size = Size(10f, 8f), cornerRadius = CornerRadius(1.5f))
            val roof = Path().apply { moveTo(-12f, -37f); lineTo(0f, -47f); lineTo(12f, -37f); close() }
            drawPath(roof, Color(0xFF7B7766))
        }

        DecorItem.BENCH -> {
            drawRoundRect(Color(0xFFB9803F), topLeft = Offset(-20f, -26f), size = Size(40f, 5f), cornerRadius = CornerRadius(2f))
            drawRoundRect(Color(0xFFD19A52), topLeft = Offset(-20f, -15f), size = Size(40f, 6f), cornerRadius = CornerRadius(2f))
            drawRect(Color(0xFF8A5A33), topLeft = Offset(-17f, -9f), size = Size(4f, 10f))
            drawRect(Color(0xFF8A5A33), topLeft = Offset(13f, -9f), size = Size(4f, 10f))
            drawRect(Color(0xFF8A5A33), topLeft = Offset(-17f, -24f), size = Size(4f, 10f))
            drawRect(Color(0xFF8A5A33), topLeft = Offset(13f, -24f), size = Size(4f, 10f))
        }

        DecorItem.SUNFLOWERS -> {
            listOf(
                Triple(-14f, -30f, 10f),
                Triple(2f, -40f, 12f),
                Triple(17f, -26f, 9f),
            ).forEachIndexed { idx, (x, topY, r) ->
                val a = swayAngle * if (idx % 2 == 0) 0.9f else -0.8f
                rotate(a, pivot = Offset(x, 0f)) {
                    drawLine(Color(0xFF3D8247), Offset(x, 0f), Offset(x, topY), strokeWidth = 3f)
                    drawCircle(Color(0xFFFFD23F), radius = r, center = Offset(x, topY - 4f))
                    drawCircle(Color(0xFF7A4A21), radius = r * 0.5f, center = Offset(x, topY - 4f))
                }
            }
        }

        DecorItem.BLOSSOM -> {
            drawRoundRect(Color(0xFF8A5A33), topLeft = Offset(-3.5f, -30f), size = Size(7f, 30f), cornerRadius = CornerRadius(3f))
            drawCircle(Color(0xFFFFB7D1), radius = 22f, center = Offset(0f, -44f))
            drawCircle(Color(0xFFFFC9DC), radius = 14f, center = Offset(-15f, -34f))
            drawCircle(Color(0xFFFF9EC2), radius = 14f, center = Offset(15f, -34f))
            drawCircle(Color(0xFFFFD9E6).copy(alpha = 0.8f), radius = 9f, center = Offset(-6f, -52f))
            listOf(-10f to 0f, 8f to 0.38f, 0f to 0.72f).forEach { (px, phase) ->
                val p = (petalProgress + phase) % 1f
                val alpha = sin(p * PI).toFloat().coerceIn(0f, 1f) * 0.9f
                drawCircle(
                    color = Color(0xFFFFC9DC).copy(alpha = alpha),
                    radius = 2.2f,
                    center = Offset(px + p * 14f, -30f + p * 34f),
                )
            }
        }

        DecorItem.WINDMILL -> {
            val tower = Path().apply { moveTo(-10f, 0f); lineTo(-6f, -38f); lineTo(6f, -38f); lineTo(10f, 0f); close() }
            val roof = Path().apply { moveTo(-8f, -38f); lineTo(0f, -49f); lineTo(8f, -38f); close() }
            drawPath(tower, Color(0xFFF4E7C8))
            drawPath(roof, Color(0xFFD9805A))
            drawRoundRect(Color(0xFF8A5A33), topLeft = Offset(-3f, -12f), size = Size(6f, 12f), cornerRadius = CornerRadius(2f))
            translate(left = 0f, top = -40f) {
                rotate(spinDegrees, pivot = Offset.Zero) {
                    drawRect(Color(0xFFB9853A), topLeft = Offset(-1.5f, -24f), size = Size(3f, 48f))
                    drawRect(Color(0xFFB9853A), topLeft = Offset(-24f, -1.5f), size = Size(48f, 3f))
                    val sail = Color(0xFFFFF4D6).copy(alpha = 0.92f)
                    drawRect(sail, topLeft = Offset(-1f, -24f), size = Size(9f, 10f))
                    drawRect(sail, topLeft = Offset(-8f, 14f), size = Size(9f, 10f))
                    drawRect(sail, topLeft = Offset(14f, -1f), size = Size(10f, 9f))
                    drawRect(sail, topLeft = Offset(-24f, -8f), size = Size(10f, 9f))
                }
            }
        }

        DecorItem.BALLOON -> {
            translate(top = floatOffsetY) {
                drawCircle(Color(0xFFFF8A6B), radius = 18f, center = Offset(0f, -34f))
                val stripe = Path().apply {
                    moveTo(-6f, -50f)
                    quadraticTo(-12f, -34f, -4f, -17f)
                    lineTo(4f, -17f)
                    quadraticTo(12f, -34f, 6f, -50f)
                    close()
                }
                drawPath(stripe, Color(0xFFFFD45E))
                drawLine(Color(0xFF8A5A33), Offset(-9f, -20f), Offset(-5f, -5f), strokeWidth = 1.3f)
                drawLine(Color(0xFF8A5A33), Offset(9f, -20f), Offset(5f, -5f), strokeWidth = 1.3f)
                drawRoundRect(Color(0xFFB9803F), topLeft = Offset(-6f, -5f), size = Size(12f, 8f), cornerRadius = CornerRadius(2f))
            }
        }
    }
}

@Composable
fun CompanionPreviewCanvas(
    companion: CompanionType,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "petPreview")
    val breath by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "breath",
    )
    val tail by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "tail",
    )
    val blinkClock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "blink",
    )
    val blinkY = if (blinkClock > 0.94f) 0.15f else 1f

    Canvas(modifier = modifier) {
        drawCircle(
            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                listOf(Color(0xFFFFFFFF).copy(alpha = 0.7f), Color(0xFFD9F0FA).copy(alpha = 0.25f))
            ),
            radius = size.minDimension * 0.48f,
        )
        drawOval(
            color = Color(0xFF4FA35A).copy(alpha = 0.20f),
            topLeft = Offset(size.width * 0.20f, size.height * 0.84f),
            size = Size(size.width * 0.60f, size.height * 0.12f),
        )
        val s = minOf(size.width, size.height) / 100f
        scale(s, s, pivot = Offset.Zero) {
            drawCompanionIn100x100(
                type = companion,
                isSleeping = false,
                isCheering = false,
                blinkScaleY = blinkY,
                breathScaleY = breath,
                tailAngle = tail,
                cheerOffsetY = 0f,
                zzProgress = 0f,
            )
        }
    }
}

@Composable
fun DecorPreviewCanvas(
    decor: DecorItem,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "decorPreview")
    val sway by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "sway",
    )
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing)),
        label = "spin",
    )
    val floatY by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse),
        label = "floatY",
    )
    val petal by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing)),
        label = "petal",
    )

    Canvas(modifier = modifier) {
        drawCircle(
            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                listOf(Color(0xFFFFFFFF).copy(alpha = 0.7f), Color(0xFFD9F0FA).copy(alpha = 0.25f))
            ),
            radius = size.minDimension * 0.48f,
        )
        drawOval(
            color = Color(0xFF4FA35A).copy(alpha = 0.20f),
            topLeft = Offset(size.width * 0.22f, size.height * 0.80f),
            size = Size(size.width * 0.56f, size.height * 0.11f),
        )
        val sx = size.width / 68f
        val sy = size.height / 72f
        val s = minOf(sx, sy)
        translate(left = size.width / 2f, top = size.height * 0.84f) {
            scale(s, s, pivot = Offset.Zero) {
                drawDecorAtOrigin(
                    item = decor,
                    swayAngle = sway,
                    spinDegrees = spin,
                    floatOffsetY = floatY,
                    petalProgress = petal,
                )
            }
        }
    }
}
