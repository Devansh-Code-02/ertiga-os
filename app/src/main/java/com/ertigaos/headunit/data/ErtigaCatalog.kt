package com.ertigaos.headunit.data

data class ErtigaColour(
    val id: String,
    val name: String,
    val hex: Int,
    val note: String = ""
)

data class ErtigaGeneration(
    val id: String,
    val label: String,
    val shortLabel: String,
    val yearRange: String,
    val years: List<String>,
    val variants: List<String>,
    val colours: List<ErtigaColour>,
    val platformNote: String,
    val engineNote: String,
    val wheelNote: String
)

/**
 * Factually accurate Maruti Suzuki Ertiga generation, model year, variant, and colour matrix.
 * Does NOT assume every colour is available for every generation, and excludes XL6/Swift.
 */
object ErtigaCatalog {

    val generations: List<ErtigaGeneration> = listOf(
        ErtigaGeneration(
            id = "gen1_pre",
            label = "1st Gen (Pre-Facelift)",
            shortLabel = "Gen 1",
            yearRange = "2012–2015",
            years = listOf("2012", "2013", "2014", "2015"),
            variants = listOf("LXi", "LXi CNG", "VXi", "VXi ABS", "VXi CNG", "ZXi", "LDi", "VDi", "ZDi"),
            colours = listOf(
                ErtigaColour("superior_white", "Superior White", 0xFFF2F4F7.toInt()),
                ErtigaColour("silky_silver", "Silky Silver", 0xFFB8BDC4.toInt()),
                ErtigaColour("granite_grey", "Granite Grey", 0xFF565B63.toInt()),
                ErtigaColour("serene_blue", "Serene Blue", 0xFF3E6C9E.toInt()),
                ErtigaColour("fire_brick_red", "Fire Brick Red", 0xFF8E2420.toInt()),
                ErtigaColour("dusky_brown", "Dusky Brown", 0xFF5C4332.toInt()),
                ErtigaColour("ecru_beige", "Ecru Beige", 0xFFC7B89E.toInt())
            ),
            platformNote = "Original ZE81S compact 7-seat LUV architecture",
            engineNote = "1.4L K14B Petrol (5MT) · 1.3L DDiS Diesel (5MT) · Factory CNG",
            wheelNote = "15-inch steel / 10-spoke silver alloys on ZXi/ZDi"
        ),
        ErtigaGeneration(
            id = "gen1_fl",
            label = "1st Gen Facelift (SHVS)",
            shortLabel = "Gen 1 FL",
            yearRange = "2015–2018",
            years = listOf("2015", "2016", "2017", "2018"),
            variants = listOf(
                "LXi", "LXi (O)", "VXi", "VXi AT", "VXi CNG", "ZXi", "ZXi+",
                "LDi SHVS", "VDi SHVS", "ZDi SHVS", "ZDi+ SHVS"
            ),
            colours = listOf(
                ErtigaColour("superior_white", "Superior White", 0xFFF2F4F7.toInt()),
                ErtigaColour("silky_silver", "Silky Silver", 0xFFB8BDC4.toInt()),
                ErtigaColour("granite_grey", "Granite Grey", 0xFF565B63.toInt()),
                ErtigaColour("serene_blue", "Serene Blue", 0xFF3E6C9E.toInt()),
                ErtigaColour("pearl_blue_blaze", "Pearl Blue Blaze", 0xFF1D4E89.toInt(), "Added in 2015 facelift"),
                ErtigaColour("radiant_beige", "Radiant Beige", 0xFFC3AD8B.toInt(), "Added in 2015 facelift")
            ),
            platformNote = "Restyled chrome grille, fog bezels, rear Ertiga chrome appliqué",
            engineNote = "1.4L K14B Petrol (5MT/4AT) · 1.3L DDiS 200 SHVS Smart Hybrid",
            wheelNote = "Restyled 15-inch multi-spoke alloy wheels (ZXi/ZXi+/ZDi/ZDi+)"
        ),
        ErtigaGeneration(
            id = "gen2_pre",
            label = "2nd Gen (HEARTECT)",
            shortLabel = "Gen 2",
            yearRange = "2018–2022",
            years = listOf("2018", "2019", "2020", "2021", "2022"),
            variants = listOf(
                "LXi", "VXi", "VXi AT", "VXi CNG", "ZXi", "ZXi AT", "ZXi+",
                "LDi (2018–20)", "VDi (2018–20)", "ZDi (2018–20)", "ZDi+ (2018–20)"
            ),
            colours = listOf(
                ErtigaColour("pearl_arctic_white", "Pearl Arctic White", 0xFFF4F6F9.toInt()),
                ErtigaColour("metallic_silky_silver", "Metallic Silky Silver", 0xFFBABFC6.toInt()),
                ErtigaColour("metallic_magma_grey", "Metallic Magma Grey", 0xFF525861.toInt()),
                ErtigaColour("auburn_red", "Pearl Metallic Auburn Red", 0xFF7D1F28.toInt()),
                ErtigaColour("oxford_blue", "Pearl Metallic Oxford Blue", 0xFF1C355E.toInt())
            ),
            platformNote = "All-new wider & longer HEARTECT platform, projector headlamps",
            engineNote = "1.5L K15B Smart Hybrid Petrol (5MT/4AT) · S-CNG",
            wheelNote = "15-inch machined-finish alloy wheels on ZXi/ZXi+"
        ),
        ErtigaGeneration(
            id = "gen2_fl",
            label = "2nd Gen Facelift (DualJet)",
            shortLabel = "Gen 2 FL",
            yearRange = "2022–2026",
            years = listOf("2022", "2023", "2024", "2025", "2026"),
            variants = listOf(
                "LXi (O)", "VXi (O)", "VXi AT", "VXi CNG",
                "ZXi (O)", "ZXi AT", "ZXi CNG", "ZXi+", "ZXi+ AT"
            ),
            colours = listOf(
                ErtigaColour("pearl_arctic_white", "Pearl Arctic White", 0xFFF4F6F9.toInt(), "All variants"),
                ErtigaColour("splendid_silver", "Splendid Silver", 0xFFC0C5CD.toInt(), "All variants"),
                ErtigaColour("magma_grey", "Metallic Magma Grey", 0xFF4F555E.toInt(), "All variants"),
                ErtigaColour("auburn_red", "Pearl Metallic Auburn Red", 0xFF7D1F28.toInt(), "All variants"),
                ErtigaColour("oxford_blue", "Prime Oxford Blue", 0xFF1B3A6B.toInt(), "All variants"),
                ErtigaColour("dignity_brown", "Pearl Metallic Dignity Brown", 0xFF5A4035.toInt(), "All variants"),
                ErtigaColour("midnight_black", "Pearl Midnight Black / Bluish Black", 0xFF151922.toInt(), "VXi / ZXi / ZXi+ only")
            ),
            platformNote = "Winged chrome grille, sculpted bumpers, SmartPlay Pro cabin",
            engineNote = "1.5L K15C DualJet Smart Hybrid Petrol (5MT / 6AT Paddle Shifters) · S-CNG",
            wheelNote = "Dual-tone 15-inch machined alloy wheels (ZXi/ZXi+)"
        )
    )

    fun findGeneration(id: String): ErtigaGeneration =
        generations.firstOrNull { it.id == id } ?: generations.last()

    fun findColour(gen: ErtigaGeneration, colourId: String): ErtigaColour =
        gen.colours.firstOrNull { it.id == colourId } ?: gen.colours.first()
}
