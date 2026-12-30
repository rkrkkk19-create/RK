package com.example.game.gl

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Procedural high-detail 3D mesh builders for tractor bodywork, lugged agricultural tyres,
 * Punjabi umbrella canopy, curved ploughs, rotating blades, neem trees, and displacement terrain.
 */
object MeshBuilder {

    fun createUnitBox(): Mesh {
        val v = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f,  0.5f,  0f,  0f,  1f, 0f, 1f,
             0.5f, -0.5f,  0.5f,  0f,  0f,  1f, 1f, 1f,
             0.5f,  0.5f,  0.5f,  0f,  0f,  1f, 1f, 0f,
            -0.5f,  0.5f,  0.5f,  0f,  0f,  1f, 0f, 0f,
            // Back (-Z)
             0.5f, -0.5f, -0.5f,  0f,  0f, -1f, 0f, 1f,
            -0.5f, -0.5f, -0.5f,  0f,  0f, -1f, 1f, 1f,
            -0.5f,  0.5f, -0.5f,  0f,  0f, -1f, 1f, 0f,
             0.5f,  0.5f, -0.5f,  0f,  0f, -1f, 0f, 0f,
            // Right (+X)
             0.5f, -0.5f,  0.5f,  1f,  0f,  0f, 0f, 1f,
             0.5f, -0.5f, -0.5f,  1f,  0f,  0f, 1f, 1f,
             0.5f,  0.5f, -0.5f,  1f,  0f,  0f, 1f, 0f,
             0.5f,  0.5f,  0.5f,  1f,  0f,  0f, 0f, 0f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -1f,  0f,  0f, 0f, 1f,
            -0.5f, -0.5f,  0.5f, -1f,  0f,  0f, 1f, 1f,
            -0.5f,  0.5f,  0.5f, -1f,  0f,  0f, 1f, 0f,
            -0.5f,  0.5f, -0.5f, -1f,  0f,  0f, 0f, 0f,
            // Top (+Y)
            -0.5f,  0.5f,  0.5f,  0f,  1f,  0f, 0f, 1f,
             0.5f,  0.5f,  0.5f,  0f,  1f,  0f, 1f, 1f,
             0.5f,  0.5f, -0.5f,  0f,  1f,  0f, 1f, 0f,
            -0.5f,  0.5f, -0.5f,  0f,  1f,  0f, 0f, 0f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f,  0f, -1f,  0f, 0f, 1f,
             0.5f, -0.5f, -0.5f,  0f, -1f,  0f, 1f, 1f,
             0.5f, -0.5f,  0.5f,  0f, -1f,  0f, 1f, 0f,
            -0.5f, -0.5f,  0.5f,  0f, -1f,  0f, 0f, 0f,
        )
        val idx = IntArray(36)
        for (f in 0 until 6) {
            val b = f * 4
            val o = f * 6
            idx[o] = b; idx[o + 1] = b + 1; idx[o + 2] = b + 2
            idx[o + 3] = b; idx[o + 4] = b + 2; idx[o + 5] = b + 3
        }
        return Mesh(v, idx)
    }

    /** Cylinder centered at origin, axis along Y, height = 1, radius = 0.5 */
    fun createCylinder(segments: Int = 24, topScale: Float = 1f): Mesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Int>()
        val rBot = 0.5f
        val rTop = 0.5f * topScale

        // Side wall
        for (i in 0..segments) {
            val t = i.toFloat() / segments
            val a = t * (2.0 * PI).toFloat()
            val c = cos(a)
            val s = sin(a)
            verts.addAll(listOf(c * rBot, -0.5f, s * rBot, c, 0f, s, t, 1f))
            verts.addAll(listOf(c * rTop,  0.5f, s * rTop, c, 0f, s, t, 0f))
        }
        for (i in 0 until segments) {
            val b = i * 2
            idx.addAll(listOf(b, b + 2, b + 1, b + 1, b + 2, b + 3))
        }
        // Top cap
        val topCenter = verts.size / 8
        verts.addAll(listOf(0f, 0.5f, 0f, 0f, 1f, 0f, 0.5f, 0.5f))
        for (i in 0..segments) {
            val a = (i.toFloat() / segments) * (2.0 * PI).toFloat()
            val c = cos(a)
            val s = sin(a)
            verts.addAll(listOf(c * rTop, 0.5f, s * rTop, 0f, 1f, 0f, c * 0.5f + 0.5f, s * 0.5f + 0.5f))
        }
        for (i in 0 until segments) {
            idx.addAll(listOf(topCenter, topCenter + 1 + i + 1, topCenter + 1 + i))
        }
        // Bottom cap
        val botCenter = verts.size / 8
        verts.addAll(listOf(0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f))
        for (i in 0..segments) {
            val a = (i.toFloat() / segments) * (2.0 * PI).toFloat()
            val c = cos(a)
            val s = sin(a)
            verts.addAll(listOf(c * rBot, -0.5f, s * rBot, 0f, -1f, 0f, c * 0.5f + 0.5f, s * 0.5f + 0.5f))
        }
        for (i in 0 until segments) {
            idx.addAll(listOf(botCenter, botCenter + 1 + i, botCenter + 1 + i + 1))
        }
        return Mesh(verts.toFloatArray(), idx.toIntArray())
    }

    /** Sphere centered at origin with radius = 1 (used for sky dome, foliage crowns, lamps) */
    fun createSphere(rings: Int = 18, sectors: Int = 28): Mesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Int>()
        for (r in 0..rings) {
            val v = r.toFloat() / rings
            val phi = v * PI.toFloat()
            val y = cos(phi)
            val sinPhi = sin(phi)
            for (s in 0..sectors) {
                val u = s.toFloat() / sectors
                val theta = u * (2.0 * PI).toFloat()
                val x = sinPhi * cos(theta)
                val z = sinPhi * sin(theta)
                verts.addAll(listOf(x, y, z, x, y, z, u, v))
            }
        }
        val row = sectors + 1
        for (r in 0 until rings) {
            for (s in 0 until sectors) {
                val a = r * row + s
                val b = a + row
                idx.addAll(listOf(a, a + 1, b, b, a + 1, b + 1))
            }
        }
        return Mesh(verts.toFloatArray(), idx.toIntArray())
    }

    /** Torus around the Y axis (used for steering wheel rim, LED speaker rings, tyre sidewalls) */
    fun createTorus(majorRadius: Float, minorRadius: Float, majorSegs: Int = 28, minorSegs: Int = 12): Mesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Int>()
        for (i in 0..majorSegs) {
            val u = i.toFloat() / majorSegs
            val theta = u * (2.0 * PI).toFloat()
            val ct = cos(theta)
            val st = sin(theta)
            for (j in 0..minorSegs) {
                val v = j.toFloat() / minorSegs
                val phi = v * (2.0 * PI).toFloat()
                val cp = cos(phi)
                val sp = sin(phi)
                val r = majorRadius + minorRadius * cp
                val x = r * ct
                val y = minorRadius * sp
                val z = r * st
                val nx = cp * ct
                val ny = sp
                val nz = cp * st
                verts.addAll(listOf(x, y, z, nx, ny, nz, u, v))
            }
        }
        val row = minorSegs + 1
        for (i in 0 until majorSegs) {
            for (j in 0 until minorSegs) {
                val a = i * row + j
                val b = a + row
                idx.addAll(listOf(a, b, a + 1, a + 1, b, b + 1))
            }
        }
        return Mesh(verts.toFloatArray(), idx.toIntArray())
    }

    /**
     * Sculpted scalloped Punjabi umbrella canopy (`Chhatri`) dome.
     * Flared traditional octagonal/circular dome with gentle scalloped rim overhang.
     */
    fun createPunjabiCanopy(radius: Float = 1.18f, height: Float = 0.42f, sectors: Int = 32, rings: Int = 10): Mesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Int>()
        for (r in 0..rings) {
            val v = r.toFloat() / rings
            val rad = radius * v
            for (s in 0..sectors) {
                val u = s.toFloat() / sectors
                val theta = u * (2.0 * PI).toFloat()
                val scallop = if (r >= rings - 1) -0.055f * kotlin.math.abs(sin(theta * 8f)) else 0f
                val domeY = height * (1f - v * v * 0.86f) - (if (v > 0.82f) (v - 0.82f) * 0.9f else 0f) + scallop
                val x = rad * cos(theta)
                val z = rad * sin(theta)
                val nx = cos(theta) * v * 0.65f
                val ny = 0.85f
                val nz = sin(theta) * v * 0.65f
                val len = sqrt(nx * nx + ny * ny + nz * nz)
                verts.addAll(listOf(x, domeY, z, nx / len, ny / len, nz / len, u, v))
            }
        }
        val row = sectors + 1
        // Outer top surface
        for (r in 0 until rings) {
            for (s in 0 until sectors) {
                val a = r * row + s
                val b = a + row
                idx.addAll(listOf(a, b, a + 1, a + 1, b, b + 1))
            }
        }
        // Inner underside so it looks solid from the cabin camera!
        val offset = verts.size / 8
        for (r in 0..rings) {
            val v = r.toFloat() / rings
            val rad = radius * v
            for (s in 0..sectors) {
                val u = s.toFloat() / sectors
                val theta = u * (2.0 * PI).toFloat()
                val scallop = if (r >= rings - 1) -0.055f * kotlin.math.abs(sin(theta * 8f)) else 0f
                val domeY = height * (1f - v * v * 0.86f) - (if (v > 0.82f) (v - 0.82f) * 0.9f else 0f) + scallop - 0.015f
                verts.addAll(listOf(rad * cos(theta), domeY, rad * sin(theta), 0f, -1f, 0f, u, v))
            }
        }
        for (r in 0 until rings) {
            for (s in 0 until sectors) {
                val a = offset + r * row + s
                val b = a + row
                idx.addAll(listOf(a, a + 1, b, a + 1, b + 1, b))
            }
        }
        return Mesh(verts.toFloatArray(), idx.toIntArray())
    }

    /**
     * Builds a realistic agricultural tractor tyre with sculpted 3D V-chevron lugs!
     * Axis lies along X so wheels roll cleanly around local X.
     */
    fun createLuggedTyre(outerRadius: Float, innerRadius: Float, width: Float, lugPairs: Int = 14): Mesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Int>()
        val segs = lugPairs * 2

        fun addBoxTransformed(
            cx: Float, cy: Float, cz: Float,
            sx: Float, sy: Float, sz: Float,
            rotX: Float, yawZ: Float,
        ) {
            val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
            val localCorners = arrayOf(
                floatArrayOf(-hx, -hy,  hz), floatArrayOf( hx, -hy,  hz), floatArrayOf( hx,  hy,  hz), floatArrayOf(-hx,  hy,  hz),
                floatArrayOf( hx, -hy, -hz), floatArrayOf(-hx, -hy, -hz), floatArrayOf(-hx,  hy, -hz), floatArrayOf( hx,  hy, -hz),
                floatArrayOf( hx, -hy,  hz), floatArrayOf( hx, -hy, -hz), floatArrayOf( hx,  hy, -hz), floatArrayOf( hx,  hy,  hz),
                floatArrayOf(-hx, -hy, -hz), floatArrayOf(-hx, -hy,  hz), floatArrayOf(-hx,  hy,  hz), floatArrayOf(-hx,  hy, -hz),
                floatArrayOf(-hx,  hy,  hz), floatArrayOf( hx,  hy,  hz), floatArrayOf( hx,  hy, -hz), floatArrayOf(-hx,  hy, -hz),
                floatArrayOf(-hx, -hy, -hz), floatArrayOf( hx, -hy, -hz), floatArrayOf( hx, -hy,  hz), floatArrayOf(-hx, -hy,  hz),
            )
            val localNorms = arrayOf(
                floatArrayOf(0f, 0f, 1f), floatArrayOf(0f, 0f, -1f),
                floatArrayOf(1f, 0f, 0f), floatArrayOf(-1f, 0f, 0f),
                floatArrayOf(0f, 1f, 0f), floatArrayOf(0f, -1f, 0f),
            )
            val ca = cos(rotX); val sa = sin(rotX)
            val cyz = cos(yawZ); val syz = sin(yawZ)
            val base = verts.size / 8
            for (f in 0 until 6) {
                val n0 = localNorms[f]
                // Rotate normal by yawZ (around Y locally before placing radially) then rotX
                val nx1 = n0[0] * cyz + n0[2] * syz
                val ny1 = n0[1]
                val nz1 = -n0[0] * syz + n0[2] * cyz
                val ny2 = ny1 * ca - nz1 * sa
                val nz2 = ny1 * sa + nz1 * ca
                for (c in 0 until 4) {
                    val p = localCorners[f * 4 + c]
                    val px1 = p[0] * cyz + p[2] * syz
                    val py1 = p[1] + outerRadius
                    val pz1 = -p[0] * syz + p[2] * cyz
                    val py2 = py1 * ca - pz1 * sa
                    val pz2 = py1 * sa + pz1 * ca
                    verts.addAll(listOf(px1 + cx, py2 + cy, pz2 + cz, nx1, ny2, nz2, 0.5f, 0.5f))
                }
                val b = base + f * 4
                idx.addAll(listOf(b, b + 1, b + 2, b, b + 2, b + 3))
            }
        }

        // Tyre carcass (outer ring + side walls + inner bead)
        val halfW = width * 0.5f
        val profile = listOf(
            floatArrayOf(-halfW * 0.85f, innerRadius, -0.7f, 0.7f),
            floatArrayOf(-halfW * 1.02f, (innerRadius + outerRadius) * 0.52f, -1.0f, 0.1f),
            floatArrayOf(-halfW * 0.92f, outerRadius * 0.96f, -0.45f, 0.9f),
            floatArrayOf(-halfW * 0.55f, outerRadius, 0f, 1f),
            floatArrayOf( halfW * 0.55f, outerRadius, 0f, 1f),
            floatArrayOf( halfW * 0.92f, outerRadius * 0.96f, 0.45f, 0.9f),
            floatArrayOf( halfW * 1.02f, (innerRadius + outerRadius) * 0.52f, 1.0f, 0.1f),
            floatArrayOf( halfW * 0.85f, innerRadius, 0.7f, 0.7f),
        )
        val pCount = profile.size
        for (i in 0..segs) {
            val theta = (i.toFloat() / segs) * (2.0 * PI).toFloat()
            val c = cos(theta)
            val s = sin(theta)
            for (p in profile) {
                val x = p[0]
                val r = p[1]
                val nx = p[2]
                val nr = p[3]
                val nl = sqrt(nx * nx + nr * nr)
                verts.addAll(listOf(x, r * c, r * s, nx / nl, (nr * c) / nl, (nr * s) / nl, i.toFloat() / segs, 0.5f))
            }
        }
        for (i in 0 until segs) {
            for (j in 0 until pCount - 1) {
                val a = i * pCount + j
                val b = a + pCount
                idx.addAll(listOf(a, a + 1, b, b, a + 1, b + 1))
            }
        }

        // Raised 3D V-chevron agricultural lugs around circumference
        val lugHeight = outerRadius * 0.088f
        val lugLen = width * 0.48f
        val lugThick = (2.0 * PI * outerRadius / lugPairs).toFloat() * 0.28f
        for (k in 0 until lugPairs) {
            val a = (k.toFloat() / lugPairs) * (2.0 * PI).toFloat()
            val aOffset = ((k + 0.45f) / lugPairs) * (2.0 * PI).toFloat()
            // Left chevron lug
            addBoxTransformed(-width * 0.22f, 0f, 0f, lugLen, lugHeight, lugThick, a, 0.48f)
            // Right staggered chevron lug
            addBoxTransformed(width * 0.22f, 0f, 0f, lugLen, lugHeight, lugThick, aOffset, -0.48f)
        }

        return Mesh(verts.toFloatArray(), idx.toIntArray())
    }

    /**
     * Sloped aerodynamic New Holland tractor bonnet mesh (+Z is forward).
     */
    fun createSlopedHood(): Mesh {
        // Tapered rounded-top hood along Z from z=-0.95 (dash) to z=+0.95 (nose)
        val zSteps = listOf(-0.95f, -0.4f, 0.25f, 0.78f, 0.95f)
        val widths = listOf(0.46f, 0.44f, 0.41f, 0.37f, 0.33f)
        val topYs = listOf(0.56f, 0.54f, 0.49f, 0.43f, 0.35f)
        val botYs = listOf(0.0f, 0.0f, 0.0f, 0.02f, 0.06f)

        val ring = 9
        val verts = ArrayList<Float>()
        val idx = ArrayList<Int>()
        for (zi in zSteps.indices) {
            val z = zSteps[zi]
            val w = widths[zi]
            val tY = topYs[zi]
            val bY = botYs[zi]
            val midY = (tY + bY) * 0.5f
            for (r in 0..ring) {
                val u = r.toFloat() / ring
                val px: Float
                val py: Float
                val nx: Float
                val ny: Float
                when {
                    u <= 0.2f -> {
                        val f = u / 0.2f
                        px = -w; py = bY + f * (tY - 0.14f - bY); nx = -1f; ny = 0.08f
                    }
                    u <= 0.8f -> {
                        val f = (u - 0.2f) / 0.6f
                        val ang = (1f - f) * PI.toFloat()
                        px = cos(ang) * w
                        py = (tY - 0.14f) + sin(ang) * 0.16f
                        nx = cos(ang) * 0.72f
                        ny = sin(ang) * 0.95f + 0.12f
                    }
                    else -> {
                        val f = (u - 0.8f) / 0.2f
                        px = w; py = (tY - 0.14f) - f * (tY - 0.14f - bY); nx = 1f; ny = 0.08f
                    }
                }
                val nl = sqrt(nx * nx + ny * ny)
                verts.addAll(listOf(px, py, z, nx / nl, ny / nl, 0.06f * (zi / 4f), u, zi.toFloat() / (zSteps.size - 1)))
            }
            if (midY > 100f) break // unreachable keep
        }
        val row = ring + 1
        for (zi in 0 until zSteps.size - 1) {
            for (r in 0 until ring) {
                val a = zi * row + r
                val b = a + row
                idx.addAll(listOf(a, b, a + 1, a + 1, b, b + 1))
            }
        }
        // Front cap (nose)
        val frontCenter = verts.size / 8
        verts.addAll(listOf(0f, 0.22f, 0.96f, 0f, 0f, 1f, 0.5f, 0.5f))
        val lastRowStart = (zSteps.size - 1) * row
        for (r in 0 until ring) {
            idx.addAll(listOf(frontCenter, lastRowStart + r + 1, lastRowStart + r))
        }
        // Back cap (firewall)
        val backCenter = verts.size / 8
        verts.addAll(listOf(0f, 0.28f, -0.95f, 0f, 0f, -1f, 0.5f, 0.5f))
        for (r in 0 until ring) {
            idx.addAll(listOf(backCenter, r, r + 1))
        }
        return Mesh(verts.toFloatArray(), idx.toIntArray())
    }

    /** Curved rear mudguard / fender over the large New Holland rear tyres */
    fun createFenderArc(radius: Float = 0.94f, width: Float = 0.42f, startDeg: Float = 20f, endDeg: Float = 152f, segs: Int = 18): Mesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Int>()
        val hw = width * 0.5f
        val thickness = 0.032f
        for (i in 0..segs) {
            val f = i.toFloat() / segs
            val a = Math.toRadians((startDeg + f * (endDeg - startDeg)).toDouble()).toFloat()
            val ny = sin(a)
            val nz = cos(a)
            // Outer top
            verts.addAll(listOf(-hw, ny * radius, nz * radius, 0f, ny, nz, 0f, f))
            verts.addAll(listOf( hw, ny * radius, nz * radius, 0f, ny, nz, 1f, f))
            // Inner bottom
            val ir = radius - thickness
            verts.addAll(listOf(-hw, ny * ir, nz * ir, 0f, -ny, -nz, 0f, f))
            verts.addAll(listOf( hw, ny * ir, nz * ir, 0f, -ny, -nz, 1f, f))
        }
        for (i in 0 until segs) {
            val b = i * 4
            val n = b + 4
            // Top
            idx.addAll(listOf(b, n, b + 1, b + 1, n, n + 1))
            // Bottom
            idx.addAll(listOf(b + 2, b + 3, n + 2, b + 3, n + 3, n + 2))
            // Outer skirts
            idx.addAll(listOf(b, b + 2, n, n, b + 2, n + 2))
            idx.addAll(listOf(b + 1, n + 1, b + 3, b + 3, n + 1, n + 3))
        }
        return Mesh(verts.toFloatArray(), idx.toIntArray())
    }

    /** High-density flat grid displaced dynamically inside the terrain vertex shader */
    fun createTerrainGrid(worldSize: Float, segments: Int): Mesh {
        val verts = FloatArray((segments + 1) * (segments + 1) * 8)
        val idx = IntArray(segments * segments * 6)
        var vPtr = 0
        val half = worldSize * 0.5f
        for (z in 0..segments) {
            val vz = z.toFloat() / segments
            val pz = -half + vz * worldSize
            for (x in 0..segments) {
                val vx = x.toFloat() / segments
                val px = -half + vx * worldSize
                verts[vPtr++] = px
                verts[vPtr++] = 0f
                verts[vPtr++] = pz
                verts[vPtr++] = 0f
                verts[vPtr++] = 1f
                verts[vPtr++] = 0f
                verts[vPtr++] = vx
                verts[vPtr++] = vz
            }
        }
        var iPtr = 0
        val row = segments + 1
        for (z in 0 until segments) {
            for (x in 0 until segments) {
                val a = z * row + x
                val b = a + row
                idx[iPtr++] = a; idx[iPtr++] = b; idx[iPtr++] = a + 1
                idx[iPtr++] = a + 1; idx[iPtr++] = b; idx[iPtr++] = b + 1
            }
        }
        return Mesh(verts, idx)
    }
}
