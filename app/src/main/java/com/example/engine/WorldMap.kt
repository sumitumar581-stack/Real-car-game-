package com.example.engine

import kotlin.math.abs

enum class BuildingKind {
    SKYSCRAPER,
    RESIDENTIAL,
    BAZAAR_STALL,
    VILLAGE_HUT,
    MALL,
    RAILWAY_STATION,
    AIRPORT_TERMINAL,
    HOSPITAL,
    POLICE_STATION,
    GARAGE_BAY,
    PETROL_CANOPY,
    TUNNEL_PORTAL,
    MOUNTAIN_ROCK,
    TRAIN_CARRIAGE,
    PARKED_AIRCRAFT,
}

enum class LandmarkKind {
    SKYSCRAPER_DISTRICT,
    BAZAAR,
    RESIDENTIAL,
    HIGHWAY,
    VILLAGE,
    RAILWAY,
    AIRPORT,
    MALL,
    PETROL_PUMP,
    GARAGE,
    MOUNTAIN_GHAT,
    BRIDGE_TUNNEL,
    POLICE,
    HOSPITAL,
}

data class Landmark(
    val id: String,
    val name: String,
    val subtitle: String,
    val x: Float,
    val y: Float,
    val kind: LandmarkKind,
    val radius: Float = 260f,
    val spawnAngle: Float = 0f,
    val isInteractive: Boolean = false,
)

data class WorldBuilding(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val height: Float,      // 3D extrusion height
    val colorHex: Long,
    val roofHex: Long,
    val accentHex: Long,
    val kind: BuildingKind,
    val label: String = "",
    val collidable: Boolean = true,
)

data class WorldTree(
    val x: Float,
    val y: Float,
    val radius: Float,
    val colorHex: Long,
)

data class WorldZone(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val colorHex: Long,
    val label: String = "",
)

data class RoadLine(
    val pos: Float,          // Y for horizontal, X for vertical
    val horizontal: Boolean,
    val halfWidth: Float,
    val start: Float,
    val end: Float,
    val lanes: Int = 2,
    val isHighway: Boolean = false,
    val isBridge: Boolean = false,
    val isTunnel: Boolean = false,
    val isMountain: Boolean = false,
)

data class TrafficIntersection(
    val x: Float,
    val y: Float,
    val cycleOffset: Float,
)

object WorldMap {
    const val WORLD_SIZE = 4000f
    const val BLOCK_GRID = 600f

    // Major horizontal & vertical road coordinates spanning the 4000x4000 Indian City
    val roadLines: List<RoadLine> = listOf(
        // NH-48 Expressway (Wide 6-lane highway at y=800)
        RoadLine(pos = 800f, horizontal = true, halfWidth = 88f, start = 120f, end = 3880f, lanes = 4, isHighway = true),
        // Skyline Ave (y=1400) — includes Harbor Bridge on the west
        RoadLine(pos = 1400f, horizontal = true, halfWidth = 62f, start = 150f, end = 3850f, lanes = 2, isBridge = true),
        // Central Bazaar Blvd (y=2000) — includes Tunnel under central hill near x=200..700
        RoadLine(pos = 2000f, horizontal = true, halfWidth = 62f, start = 150f, end = 3850f, lanes = 2, isTunnel = true),
        // Railway & Village Road (y=2600)
        RoadLine(pos = 2600f, horizontal = true, halfWidth = 58f, start = 150f, end = 3850f, lanes = 2),
        // Sahyadri Mountain Ghat Road (y=3200)
        RoadLine(pos = 3200f, horizontal = true, halfWidth = 54f, start = 250f, end = 3750f, lanes = 2, isMountain = true),

        // Vertical avenues
        RoadLine(pos = 800f, horizontal = false, halfWidth = 58f, start = 250f, end = 3700f, lanes = 2),
        RoadLine(pos = 1400f, horizontal = false, halfWidth = 64f, start = 250f, end = 3700f, lanes = 2),
        RoadLine(pos = 2000f, horizontal = false, halfWidth = 68f, start = 250f, end = 3700f, lanes = 2),
        RoadLine(pos = 2600f, horizontal = false, halfWidth = 62f, start = 250f, end = 3700f, lanes = 2),
        RoadLine(pos = 3200f, horizontal = false, halfWidth = 60f, start = 250f, end = 3700f, lanes = 2),
    )

    val roadXs = listOf(800f, 1400f, 2000f, 2600f, 3200f)
    val roadYs = listOf(800f, 1400f, 2000f, 2600f, 3200f)

    // Intersections with working traffic signals
    val intersections: List<TrafficIntersection> = buildList {
        var idx = 0
        for (rx in roadXs) {
            for (ry in roadYs) {
                add(TrafficIntersection(rx, ry, (idx * 2.3f) % 14f))
                idx++
            }
        }
    }

    // 14 Iconic Named Districts & Interactive Locations
    val landmarks: List<Landmark> = listOf(
        Landmark("marine_skyline", "Marine Skyline", "Modern Glass Skyscrapers", 1400f, 1400f, LandmarkKind.SKYSCRAPER_DISTRICT, 280f, 0f),
        Landmark("bazaar_chowk", "Bazaar Chowk", "Vibrant Indian Street Market", 2000f, 2000f, LandmarkKind.BAZAAR, 260f, 0f),
        Landmark("indiranagar", "Indiranagar Enclave", "Residential Apartments & Parks", 1400f, 2600f, LandmarkKind.RESIDENTIAL, 260f, 0f),
        Landmark("nh48_expressway", "NH-48 Expressway", "6-Lane High-Speed Highway", 2000f, 800f, LandmarkKind.HIGHWAY, 320f, 0f),
        Landmark("deccan_village", "Deccan Village", "Rural Homes & Banyan Groves", 3200f, 2600f, LandmarkKind.VILLAGE, 280f, 3.14f),
        Landmark("central_railway", "Central Railway Jn.", "Multi-Platform Station & Yard", 2600f, 2600f, LandmarkKind.RAILWAY, 260f, -1.57f),
        Landmark("airport_terminal", "Chhatrapati Airport", "Lit Runway & Terminal", 3200f, 800f, LandmarkKind.AIRPORT, 320f, 3.14f),
        Landmark("galleria_mall", "Grand Galleria Mall", "Shopping Hub & VIP Parking", 2600f, 1400f, LandmarkKind.MALL, 260f, 0f),
        Landmark("petrol_central", "Bharat Petrol Central", "Drive in to Refuel & Service", 2165f, 1855f, LandmarkKind.PETROL_PUMP, 92f, 0f, isInteractive = true),
        Landmark("petrol_highway", "Expressway Fuel Stop", "NH-48 Pit Stop & Refuel", 1680f, 655f, LandmarkKind.PETROL_PUMP, 92f, 0f, isInteractive = true),
        Landmark("petrol_ghat", "Ghat Valley Fuel Bay", "Mountain Fuel Station", 1680f, 3075f, LandmarkKind.PETROL_PUMP, 92f, 0f, isInteractive = true),
        Landmark("apex_garage", "Apex Motors Garage", "Customize, Upgrade & Repair", 1810f, 1825f, LandmarkKind.GARAGE, 100f, 0f, isInteractive = true),
        Landmark("sahyadri_ghat", "Sahyadri Ghat", "Scenic Mountain Switchback", 2000f, 3200f, LandmarkKind.MOUNTAIN_GHAT, 320f, 0f),
        Landmark("harbor_bridge", "Sea-Link Bridge & Tunnel", "Bay Crossing & Lit Tunnel", 800f, 1400f, LandmarkKind.BRIDGE_TUNNEL, 280f, 0f),
        Landmark("police_hq", "Metro Police Station", "Patrol Command & Cruisers", 800f, 2000f, LandmarkKind.POLICE, 240f, 0f),
        Landmark("city_hospital", "City General Hospital", "Emergency Bay & Helipad", 1400f, 2000f, LandmarkKind.HOSPITAL, 240f, 0f),
    )

    // Biome background zones (water bay, lush mountain forest, airport tarmac, village farmland, parks)
    val zones: List<WorldZone> = listOf(
        // Arabian bay under Harbor Bridge
        WorldZone(0f, 0f, 700f, 1650f, 0xFF0E344F, "ARABIAN BAY"),
        // Airport Runway Zone (Northeast)
        WorldZone(2820f, 200f, 1060f, 440f, 0xFF282D35, "RUNWAY 09 / 27"),
        // Sahyadri Mountain Forest (South belt)
        WorldZone(0f, 3360f, 4000f, 640f, 0xFF1A3A28, "SAHYADRI HILLS"),
        // Deccan Farmland & Village (Southeast)
        WorldZone(2820f, 2240f, 1180f, 1040f, 0xFF2A4224, "DECCAN VILLAGE"),
        // Residential Park
        WorldZone(950f, 2140f, 340f, 340f, 0xFF1F472B, "PARK"),
        // Galleria Mall Parking Lot
        WorldZone(2700f, 1340f, 240f, 220f, 0xFF313946, "VIP PARKING"),
        // Harbor Tunnel Dark Deck overlay
        WorldZone(320f, 1938f, 380f, 124f, 0xFF141820, "TUNNEL"),
    )

    val buildings: List<WorldBuilding> = buildList {
        // === Marine Skyline Skyscrapers (around x=1000..1850, y=950..1300 & y=1500..1850) ===
        val towerColors = listOf(0xFF1E3A5F, 0xFF263B59, 0xFF1C2D45, 0xFF2D4363, 0xFF1A283A)
        val roofColors = listOf(0xFF0F1D30, 0xFF1B2E45, 0xFF122030)
        val accentColors = listOf(0xFF00D4FF, 0xFFFF8A00, 0xFF4CC9F0, 0xFFFFC107)

        val towerSpecs = listOf(
            Triple(1020f, 1060f, 130f to 110f), Triple(1200f, 1040f, 115f to 140f),
            Triple(1560f, 1030f, 140f to 120f), Triple(1750f, 1060f, 120f to 115f),
            Triple(1010f, 1590f, 125f to 115f), Triple(1200f, 1610f, 110f to 135f),
            Triple(1580f, 1600f, 125f to 120f), Triple(1030f, 1220f, 105f to 95f),
            Triple(1600f, 1220f, 125f to 95f), Triple(1780f, 1230f, 100f to 90f),
            Triple(2150f, 1060f, 125f to 110f), Triple(2330f, 1040f, 135f to 125f),
        )
        towerSpecs.forEachIndexed { i, (x, y, size) ->
            add(
                WorldBuilding(
                    x = x, y = y, w = size.first, h = size.second,
                    height = 85f + (i % 4) * 26f,
                    colorHex = towerColors[i % towerColors.size],
                    roofHex = roofColors[i % roofColors.size],
                    accentHex = accentColors[i % accentColors.size],
                    kind = BuildingKind.SKYSCRAPER,
                ),
            )
        }

        // === Apex Motors Interactive Garage Bay ===
        add(
            WorldBuilding(
                x = 1810f, y = 1750f, w = 130f, h = 80f, height = 34f,
                colorHex = 0xFF1F2735, roofHex = 0xFF121822, accentHex = 0xFFFF8A00,
                kind = BuildingKind.GARAGE_BAY, label = "APEX GARAGE", collidable = true,
            ),
        )

        // === 3 Interactive Petrol Pumps (Canopies are non-collidable drive-through bays) ===
        listOf(
            2165f to 1845f,
            1680f to 645f,
            1680f to 3065f,
        ).forEach { (px, py) ->
            add(
                WorldBuilding(
                    x = px, y = py, w = 110f, h = 58f, height = 24f,
                    colorHex = 0xFF0E4B8A, roofHex = 0xFF093666, accentHex = 0xFFFFC107,
                    kind = BuildingKind.PETROL_CANOPY, label = "FUEL", collidable = false,
                ),
            )
        }

        // === Bazaar Chowk Colorful Market Stalls ===
        val stallColors = listOf(0xFFC2410C, 0xFF047857, 0xFFB45309, 0xFF9D174D, 0xFF1D4ED8, 0xFFA16207)
        val stallPositions = listOf(
            2140f to 2170f, 2260f to 2170f, 2380f to 2170f,
            1740f to 2170f, 1620f to 2170f, 1540f to 2170f,
            2140f to 2320f, 2280f to 2320f, 1740f to 2320f,
            1610f to 2320f, 2380f to 2320f, 2140f to 1660f,
            2280f to 1660f, 2400f to 1660f,
        )
        stallPositions.forEachIndexed { i, (sx, sy) ->
            add(
                WorldBuilding(
                    x = sx, y = sy, w = 78f, h = 60f, height = 26f + (i % 2) * 14f,
                    colorHex = stallColors[i % stallColors.size],
                    roofHex = 0xFF3E2723,
                    accentHex = 0xFFFFD166,
                    kind = BuildingKind.BAZAAR_STALL,
                ),
            )
        }

        // === Grand Galleria Shopping Mall ===
        add(
            WorldBuilding(
                x = 2780f, y = 1140f, w = 260f, h = 150f, height = 56f,
                colorHex = 0xFF283747, roofHex = 0xFF1B2631, accentHex = 0xFF00E676,
                kind = BuildingKind.MALL, label = "GALLERIA MALL",
            ),
        )

        // === Chhatrapati Airport Terminal & Parked Jet ===
        add(
            WorldBuilding(
                x = 3280f, y = 620f, w = 310f, h = 110f, height = 42f,
                colorHex = 0xFF334155, roofHex = 0xFF1E293B, accentHex = 0xFF38BDF8,
                kind = BuildingKind.AIRPORT_TERMINAL, label = "AIRPORT",
            ),
        )
        add(
            WorldBuilding(
                x = 3240f, y = 390f, w = 135f, h = 38f, height = 16f,
                colorHex = 0xFFE2E8F0, roofHex = 0xFFF8FAFC, accentHex = 0xFFFF8A00,
                kind = BuildingKind.PARKED_AIRCRAFT, collidable = false,
            ),
        )

        // === Central Railway Station & Parked Train ===
        add(
            WorldBuilding(
                x = 2790f, y = 2400f, w = 240f, h = 95f, height = 38f,
                colorHex = 0xFF7C2D12, roofHex = 0xFF431407, accentHex = 0xFFFBBF24,
                kind = BuildingKind.RAILWAY_STATION, label = "RAILWAY JN.",
            ),
        )
        for (c in 0 until 3) {
            add(
                WorldBuilding(
                    x = 2720f + c * 92f, y = 2290f, w = 82f, h = 28f, height = 16f,
                    colorHex = 0xFF1E40AF, roofHex = 0xFF94A3B8, accentHex = 0xFFFACC15,
                    kind = BuildingKind.TRAIN_CARRIAGE,
                ),
            )
        }

        // === City General Hospital ===
        add(
            WorldBuilding(
                x = 1180f, y = 1790f, w = 175f, h = 115f, height = 52f,
                colorHex = 0xFFDDE4EC, roofHex = 0xFFBCC8D6, accentHex = 0xFFFF3B30,
                kind = BuildingKind.HOSPITAL, label = "HOSPITAL +",
            ),
        )

        // === Metro Police Station ===
        add(
            WorldBuilding(
                x = 995f, y = 1790f, w = 140f, h = 95f, height = 36f,
                colorHex = 0xFF1E3A8A, roofHex = 0xFF0F2357, accentHex = 0xFF38BDF8,
                kind = BuildingKind.POLICE_STATION, label = "POLICE HQ",
            ),
        )

        // === Indiranagar Residential Apartments ===
        val resPositions = listOf(
            1060f to 2780f, 1220f to 2790f, 1580f to 2790f, 1740f to 2780f,
            1060f to 2950f, 1230f to 2950f, 1590f to 2950f, 1760f to 2950f,
            2180f to 2780f, 2350f to 2790f, 2190f to 2950f, 2370f to 2950f,
        )
        val resPalette = listOf(0xFFE7D3B7, 0xFFD6B99B, 0xFFB7C9C0, 0xFFDEC3C3, 0xFFC5CFD9)
        resPositions.forEachIndexed { i, (rx, ry) ->
            add(
                WorldBuilding(
                    x = rx, y = ry, w = 115f, h = 88f, height = 38f + (i % 3) * 14f,
                    colorHex = resPalette[i % resPalette.size],
                    roofHex = 0xFF475569, accentHex = 0xFFFF9F1C,
                    kind = BuildingKind.RESIDENTIAL,
                ),
            )
        }

        // === Deccan Village Terracotta Huts ===
        val hutPositions = listOf(
            3020f to 2790f, 3160f to 2830f, 3360f to 2780f, 3520f to 2820f,
            3440f to 2950f, 3590f to 2980f, 3380f to 2380f, 3540f to 2400f,
        )
        hutPositions.forEachIndexed { i, (hx, hy) ->
            add(
                WorldBuilding(
                    x = hx, y = hy, w = 68f, h = 58f, height = 18f + (i % 2) * 6f,
                    colorHex = 0xFFD99B66, roofHex = 0xFF9A3412, accentHex = 0xFFFDE68A,
                    kind = BuildingKind.VILLAGE_HUT,
                ),
            )
        }

        // === Sahyadri Mountain Rocks & Peaks ===
        for (rx in 260..3740 step 290) {
            add(
                WorldBuilding(
                    x = rx.toFloat(), y = 3480f + ((rx * 17) % 160),
                    w = 135f + ((rx * 7) % 65), h = 110f + ((rx * 11) % 50),
                    height = 70f + ((rx * 3) % 55),
                    colorHex = 0xFF3E4A3D, roofHex = 0xFF2B3A2C, accentHex = 0xFF52796F,
                    kind = BuildingKind.MOUNTAIN_ROCK,
                ),
            )
        }

        // === Harbor Tunnel Portals ===
        add(
            WorldBuilding(
                x = 500f, y = 1922f, w = 340f, h = 24f, height = 38f,
                colorHex = 0xFF475569, roofHex = 0xFF334155, accentHex = 0xFFFFC107,
                kind = BuildingKind.TUNNEL_PORTAL, collidable = false,
            ),
        )
        add(
            WorldBuilding(
                x = 500f, y = 2078f, w = 340f, h = 24f, height = 38f,
                colorHex = 0xFF475569, roofHex = 0xFF334155, accentHex = 0xFFFFC107,
                kind = BuildingKind.TUNNEL_PORTAL, collidable = false,
            ),
        )
    }

    val trees: List<WorldTree> = buildList {
        // Boulevard trees along safe sidewalks
        val greenPalette = listOf(0xFF1F6E3D, 0xFF2B8A3E, 0xFF1B5E32, 0xFF3B7A3B)
        var seed = 13
        for (i in 0 until 95) {
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val tx = 200f + (seed % 3600)
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val ty = 250f + (seed % 3500)
            // Keep off roads, bay, and airport runway
            if (isOnRoad(tx, ty, 38f)) continue
            if (tx < 680f && ty < 1650f) continue
            if (tx in 2750f..3900f && ty in 180f..750f) continue
            if (buildings.any { abs(it.x - tx) < it.w * 0.6f + 24f && abs(it.y - ty) < it.h * 0.6f + 24f }) continue
            add(
                WorldTree(
                    x = tx, y = ty,
                    radius = 20f + (i % 4) * 6f,
                    colorHex = greenPalette[i % greenPalette.size],
                ),
            )
        }
    }

    fun isOnRoad(x: Float, y: Float, extraMargin: Float = 0f): Boolean {
        for (r in roadLines) {
            if (r.horizontal) {
                if (x in (r.start - extraMargin)..(r.end + extraMargin) &&
                    abs(y - r.pos) <= r.halfWidth + extraMargin
                ) return true
            } else {
                if (y in (r.start - extraMargin)..(r.end + extraMargin) &&
                    abs(x - r.pos) <= r.halfWidth + extraMargin
                ) return true
            }
        }
        return false
    }

    fun isInsideTunnel(x: Float, y: Float): Boolean =
        x in 320f..700f && y in 1938f..2062f

    fun nearestLandmark(x: Float, y: Float): Landmark? =
        landmarks.minByOrNull { (it.x - x) * (it.x - x) + (it.y - y) * (it.y - y) }

    fun greenAxisIsHorizontal(intersection: TrafficIntersection, simTime: Float): Boolean {
        val phase = (simTime + intersection.cycleOffset) % 14f
        return phase < 6.5f
    }

    fun signalState(intersection: TrafficIntersection, simTime: Float, horizontal: Boolean): Int {
        // 0 = RED, 1 = AMBER, 2 = GREEN
        val phase = (simTime + intersection.cycleOffset) % 14f
        return if (horizontal) {
            when {
                phase < 5.5f -> 2
                phase < 7.0f -> 1
                else -> 0
            }
        } else {
            when {
                phase < 7.0f -> 0
                phase < 12.5f -> 2
                else -> 1
            }
        }
    }
}
