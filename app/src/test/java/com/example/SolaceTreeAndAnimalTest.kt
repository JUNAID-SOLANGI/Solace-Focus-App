package com.example

import com.example.data.CompanionType
import com.example.data.MoodOption
import com.example.threed.Solace3DParts
import kotlin.math.sqrt
import org.junit.Assert.assertTrue
import org.junit.Test

class SolaceTreeAndAnimalTest {

    @Test
    fun `all 60 apple attachment points sit strictly outside all canopy blobs`() {
        val points = Solace3DParts.CANOPY_ATTACHMENT_POINTS
        assertTrue("Expected 60 attachment points, got ${points.size}", points.size == 60)

        for ((idx, p) in points.withIndex()) {
            val minD = Solace3DParts.minNormalizedCanopyDistance(p.first, p.second, p.third)
            assertTrue("Apple $idx at $p is buried inside canopy (minD=$minD)", minD >= 1.11f)
            assertTrue("Apple $idx at $p is floating too far from canopy (minD=$minD)", minD <= 1.38f)
        }
    }

    @Test
    fun `apple attachment points do not overlap each other`() {
        val points = Solace3DParts.CANOPY_ATTACHMENT_POINTS
        for (i in points.indices) {
            for (j in i + 1 until points.size) {
                val a = points[i]
                val b = points[j]
                val dx = a.first - b.first
                val dy = a.second - b.second
                val dz = a.third - b.third
                val dist = sqrt(dx * dx + dy * dy + dz * dz)
                assertTrue("Apples $i and $j overlap (dist=$dist)", dist >= 0.145f)
            }
        }
    }

    @Test
    fun `tough apple is golden yellow amber and distinct from canopy green and okay orange`() {
        val tough = MoodOption.TOUGH.appleColor
        val okay = MoodOption.OKAY.appleColor
        val good = MoodOption.GOOD.appleColor
        val onFire = MoodOption.ON_FIRE.appleColor

        // Tough should be golden-yellow/amber (high red + high green, low blue, red >= green)
        assertTrue("Tough apple should have high red (${tough.red})", tough.red > 0.85f)
        assertTrue("Tough apple should have golden green (${tough.green})", tough.green in 0.65f..0.85f)
        assertTrue("Tough apple should not look greenish (red >= green)", tough.red >= tough.green)
        assertTrue("Tough apple should have low blue (${tough.blue})", tough.blue < 0.35f)

        // Okay should be distinct orange (high red, lower green than Tough)
        assertTrue("Okay orange should have red > 0.9", okay.red > 0.9f)
        assertTrue("Okay orange should have distinctly lower green than Tough", tough.green - okay.green > 0.12f)

        // Good should be red, On fire should be pink
        assertTrue("Good should be red", good.red > 0.8f && good.green < 0.4f && good.blue < 0.4f)
        assertTrue("On fire should be pink", onFire.red > 0.9f && onFire.blue > 0.55f)
    }

    @Test
    fun `bunny cat and fox companion scale factors are compact and similar`() {
        val bunny = Solace3DParts.companionProportionScale(CompanionType.BUNNY)
        val cat = Solace3DParts.companionProportionScale(CompanionType.CAT)
        val fox = Solace3DParts.companionProportionScale(CompanionType.FOX)

        assertTrue("Bunny ($bunny) should be compact (<= 0.70f)", bunny <= 0.70f)
        assertTrue("Cat ($cat) should be compact (<= 0.70f)", cat <= 0.70f)
        assertTrue("Fox ($fox) should be compact (<= 0.70f)", fox <= 0.70f)
        assertTrue("Bunny ($bunny) should be similar to Cat ($cat) and Fox ($fox)", kotlin.math.abs(bunny - cat) <= 0.08f && kotlin.math.abs(bunny - fox) <= 0.08f)
    }
}
