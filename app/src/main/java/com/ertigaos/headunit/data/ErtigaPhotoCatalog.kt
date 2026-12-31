package com.ertigaos.headunit.data

enum class PhotoViewAngle(val label: String) {
    FRONT("Front"),
    REAR("Rear"),
    SIDE("Side"),
    THREE_QUARTER("3/4 View"),
    INTERIOR("Interior")
}

data class ErtigaPhoto(
    val id: String,
    val generationId: String,
    val title: String,
    val angle: PhotoViewAngle,
    val year: String,
    val variantHint: String,
    val colourHint: String,
    val wikimediaFilename: String,
    val author: String,
    val license: String,
    val sourcePage: String
) {
    /** Canonical Wikimedia Commons direct image redirect (resizes cleanly to 1280px wide). */
    val remoteUrl: String
        get() {
            val encoded = java.net.URLEncoder.encode(wikimediaFilename.replace(' ', '_'), "UTF-8")
                .replace("+", "%20")
            return "https://commons.wikimedia.org/wiki/Special:FilePath/$encoded?width=1280"
        }

    /** Path if bundled offline inside APK assets/ertiga_photos/ via fetch_ertiga_photos.py */
    val assetPath: String
        get() = "ertiga_photos/$id.jpg"
}

/**
 * Curated catalog of REAL, legally licensed (CC BY-SA / CC BY / Public Domain)
 * Wikimedia Commons photographs of the Suzuki / Maruti Suzuki Ertiga.
 * Zero AI-generated cars, zero XL6, zero Swift substitutions.
 */
object ErtigaPhotoCatalog {
    val photos: List<ErtigaPhoto> = listOf(
        // === Gen 1 (2012–2015) ===
        ErtigaPhoto(
            id = "g1_2012_gl_01",
            generationId = "gen1_pre",
            title = "2012 Ertiga GL 1.4 (ZE81S)",
            angle = PhotoViewAngle.THREE_QUARTER,
            year = "2012",
            variantHint = "GL / VXi Class",
            colourHint = "Silky Silver",
            wikimediaFilename = "2012 Suzuki Ertiga GL 1.4 ZE81S (20200321) 01.jpg",
            author = "Wikimedia Commons Contributor",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2012_Suzuki_Ertiga_GL_1.4_ZE81S_(20200321)_01.jpg"
        ),
        ErtigaPhoto(
            id = "g1_2013_front",
            generationId = "gen1_pre",
            title = "2013 Ertiga GL — Front View",
            angle = PhotoViewAngle.FRONT,
            year = "2013",
            variantHint = "GL / VXi",
            colourHint = "Granite Grey",
            wikimediaFilename = "2013 Suzuki Ertiga GL (front), Candikuning.jpg",
            author = "Alex Neman",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2013_Suzuki_Ertiga_GL_(front),_Candikuning.jpg"
        ),
        ErtigaPhoto(
            id = "g1_2013_side",
            generationId = "gen1_pre",
            title = "2013 Ertiga GL — Side Profile",
            angle = PhotoViewAngle.SIDE,
            year = "2013",
            variantHint = "GL / VXi",
            colourHint = "Granite Grey",
            wikimediaFilename = "2013 Suzuki Ertiga GL (side), Candikuning.jpg",
            author = "Alex Neman",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2013_Suzuki_Ertiga_GL_(side),_Candikuning.jpg"
        ),
        ErtigaPhoto(
            id = "g1_2013_rear",
            generationId = "gen1_pre",
            title = "2013 Ertiga GL — Rear View",
            angle = PhotoViewAngle.REAR,
            year = "2013",
            variantHint = "GL / VXi",
            colourHint = "Granite Grey",
            wikimediaFilename = "2013 Suzuki Ertiga GL (rear), Candikuning.jpg",
            author = "Alex Neman",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2013_Suzuki_Ertiga_GL_(rear),_Candikuning.jpg"
        ),
        ErtigaPhoto(
            id = "g1_2015_front_beach",
            generationId = "gen1_pre",
            title = "2015 Ertiga GX — Front View",
            angle = PhotoViewAngle.FRONT,
            year = "2015",
            variantHint = "GX / ZXi",
            colourHint = "Superior White",
            wikimediaFilename = "2015 Suzuki Ertiga GX (front), Pandawa Beach.jpg",
            author = "Alex Neman",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2015_Suzuki_Ertiga_GX_(front),_Pandawa_Beach.jpg"
        ),
        ErtigaPhoto(
            id = "g1_2015_rear_beach",
            generationId = "gen1_pre",
            title = "2015 Ertiga GX — Rear View",
            angle = PhotoViewAngle.REAR,
            year = "2015",
            variantHint = "GX / ZXi",
            colourHint = "Superior White",
            wikimediaFilename = "2015 Suzuki Ertiga GX (rear), Pandawa Beach.jpg",
            author = "Alex Neman",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2015_Suzuki_Ertiga_GX_(rear),_Pandawa_Beach.jpg"
        ),

        // === Gen 1 Facelift (2015–2018) ===
        ErtigaPhoto(
            id = "g1fl_2016_gl_01",
            generationId = "gen1_fl",
            title = "2016 Ertiga GL 1.4 Facelift",
            angle = PhotoViewAngle.THREE_QUARTER,
            year = "2016",
            variantHint = "GL / VXi Facelift",
            colourHint = "Silky Silver",
            wikimediaFilename = "2016 Suzuki Ertiga GL 1.4 ZE81S (20191020) 01.jpg",
            author = "オーバードライブ83",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2016_Suzuki_Ertiga_GL_1.4_ZE81S_(20191020)_01.jpg"
        ),
        ErtigaPhoto(
            id = "g1fl_2016_dreza",
            generationId = "gen1_fl",
            title = "2016 Ertiga Dreza GS 1.4",
            angle = PhotoViewAngle.THREE_QUARTER,
            year = "2016",
            variantHint = "Dreza GS / ZXi+",
            colourHint = "Pearl Blue Blaze / Dark",
            wikimediaFilename = "2016 Suzuki Ertiga Dreza GS 1.4 ZE81S (20200225).jpg",
            author = "Wikimedia Commons Contributor",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2016_Suzuki_Ertiga_Dreza_GS_1.4_ZE81S_(20200225).jpg"
        ),
        ErtigaPhoto(
            id = "g1fl_2017_zdi_01",
            generationId = "gen1_fl",
            title = "2017 Ertiga ZDi Diesel Hybrid (SHVS)",
            angle = PhotoViewAngle.FRONT,
            year = "2017",
            variantHint = "ZDi SHVS",
            colourHint = "Granite Grey",
            wikimediaFilename = "2017 Suzuki Ertiga Diesel Hybrid ZDi 1.3 ZEK1S (20211001) 01.jpg",
            author = "Wikimedia Commons Contributor",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2017_Suzuki_Ertiga_Diesel_Hybrid_ZDi_1.3_ZEK1S_(20211001)_01.jpg"
        ),
        ErtigaPhoto(
            id = "g1fl_2017_zdi_02",
            generationId = "gen1_fl",
            title = "2017 Ertiga ZDi SHVS — Rear 3/4",
            angle = PhotoViewAngle.REAR,
            year = "2017",
            variantHint = "ZDi SHVS",
            colourHint = "Granite Grey",
            wikimediaFilename = "2017 Suzuki Ertiga Diesel Hybrid ZDi 1.3 ZEK1S (20211001) 02.jpg",
            author = "Wikimedia Commons Contributor",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2017_Suzuki_Ertiga_Diesel_Hybrid_ZDi_1.3_ZEK1S_(20211001)_02.jpg"
        ),
        ErtigaPhoto(
            id = "g1fl_mpv_front",
            generationId = "gen1_fl",
            title = "Ertiga MPV — Studio Front View",
            angle = PhotoViewAngle.FRONT,
            year = "2016",
            variantHint = "Facelift",
            colourHint = "Superior White",
            wikimediaFilename = "Suzuki Ertiga, MPV front view.jpg",
            author = "EurovisionNim",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:Suzuki_Ertiga,_MPV_front_view.jpg"
        ),
        ErtigaPhoto(
            id = "g1fl_mpv_rear",
            generationId = "gen1_fl",
            title = "Ertiga MPV — Rear View",
            angle = PhotoViewAngle.REAR,
            year = "2016",
            variantHint = "Facelift",
            colourHint = "Superior White",
            wikimediaFilename = "Suzuki Ertiga, MPV rear view.jpg",
            author = "EurovisionNim",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:Suzuki_Ertiga,_MPV_rear_view.jpg"
        ),

        // === Gen 2 (2018–2022) ===
        ErtigaPhoto(
            id = "g2_2018_grey_fl",
            generationId = "gen2_pre",
            title = "2018 Ertiga 1.5 GL — Front Left",
            angle = PhotoViewAngle.THREE_QUARTER,
            year = "2018",
            variantHint = "GL / VXi",
            colourHint = "Metallic Magma Grey",
            wikimediaFilename = "2018 Suzuki Ertiga 1.5 GL in Graphite Gray Pearl Metallic, front left.jpg",
            author = "Wikimedia Commons Contributor",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2018_Suzuki_Ertiga_1.5_GL_in_Graphite_Gray_Pearl_Metallic,_front_left.jpg"
        ),
        ErtigaPhoto(
            id = "g2_2018_rear_batu",
            generationId = "gen2_pre",
            title = "2018 Ertiga GX — Rear View",
            angle = PhotoViewAngle.REAR,
            year = "2018",
            variantHint = "GX / ZXi",
            colourHint = "Pearl Arctic White",
            wikimediaFilename = "2018 Suzuki Ertiga GX (rear), Batu City.jpg",
            author = "Alex Neman",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2018_Suzuki_Ertiga_GX_(rear),_Batu_City.jpg"
        ),
        ErtigaPhoto(
            id = "g2_2019_gl_front",
            generationId = "gen2_pre",
            title = "2019 Ertiga GL — Front View",
            angle = PhotoViewAngle.FRONT,
            year = "2019",
            variantHint = "GL / VXi",
            colourHint = "Metallic Silky Silver",
            wikimediaFilename = "2019 Suzuki Ertiga GL (front), Central Surabaya (cropped).jpg",
            author = "Alex Neman",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2019_Suzuki_Ertiga_GL_(front),_Central_Surabaya_(cropped).jpg"
        ),
        ErtigaPhoto(
            id = "g2_2020_interior",
            generationId = "gen2_pre",
            title = "2020 Ertiga 1.5 — Dashboard Interior",
            angle = PhotoViewAngle.INTERIOR,
            year = "2020",
            variantHint = "1.5 Auto",
            colourHint = "Dual-tone Brown/Black",
            wikimediaFilename = "2020 Suzuki Ertiga 1.5 Auto with Kenstyle bodykit interior view in Brunei.jpg",
            author = "AIMHO'S REBELLION 8490s",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2020_Suzuki_Ertiga_1.5_Auto_with_Kenstyle_bodykit_interior_view_in_Brunei.jpg"
        ),
        ErtigaPhoto(
            id = "g2_2020_rear",
            generationId = "gen2_pre",
            title = "2020 Ertiga 1.5 — Rear View",
            angle = PhotoViewAngle.REAR,
            year = "2020",
            variantHint = "1.5 Auto",
            colourHint = "Pearl Arctic White",
            wikimediaFilename = "2020 Suzuki Ertiga 1.5 Auto with Kenstyle bodykit rear view in Brunei.jpg",
            author = "AIMHO'S REBELLION 8490s",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2020_Suzuki_Ertiga_1.5_Auto_with_Kenstyle_bodykit_rear_view_in_Brunei.jpg"
        ),
        ErtigaPhoto(
            id = "g2_2021_glx",
            generationId = "gen2_pre",
            title = "2021 Ertiga 1.5 GLX",
            angle = PhotoViewAngle.THREE_QUARTER,
            year = "2021",
            variantHint = "GLX / ZXi+",
            colourHint = "Pearl Metallic Auburn Red / Dark",
            wikimediaFilename = "Suzuki Ertiga 1.5 GLX 2021.jpg",
            author = "Captainmorlypogi1959",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:Suzuki_Ertiga_1.5_GLX_2021.jpg"
        ),
        ErtigaPhoto(
            id = "g2_2021_interior",
            generationId = "gen2_pre",
            title = "2021 Ertiga 1.5 — Cabin Interior",
            angle = PhotoViewAngle.INTERIOR,
            year = "2021",
            variantHint = "1.5 Manual",
            colourHint = "Pearl Arctic White",
            wikimediaFilename = "2021 Suzuki Ertiga 1.5 manual white interior view in Brunei.jpg",
            author = "AIMHO'S REBELLION 8490s",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2021_Suzuki_Ertiga_1.5_manual_white_interior_view_in_Brunei.jpg"
        ),

        // === Gen 2 Facelift (2022–2026) ===
        ErtigaPhoto(
            id = "g2fl_2022_maruti_lxi",
            generationId = "gen2_fl",
            title = "2022 Maruti Suzuki Ertiga LXi (India)",
            angle = PhotoViewAngle.THREE_QUARTER,
            year = "2022",
            variantHint = "LXi (India)",
            colourHint = "Pearl Arctic White",
            wikimediaFilename = "2022 Maruti Suzuki Ertiga LXi.jpg",
            author = "Ramakrishna Mission Vidyapith",
            license = "Public Domain",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2022_Maruti_Suzuki_Ertiga_LXi.jpg"
        ),
        ErtigaPhoto(
            id = "g2fl_2022_gl",
            generationId = "gen2_fl",
            title = "2022 Ertiga 1.5 GL Facelift",
            angle = PhotoViewAngle.THREE_QUARTER,
            year = "2022",
            variantHint = "GL / VXi",
            colourHint = "Splendid Silver",
            wikimediaFilename = "Suzuki Ertiga 1.5 GL 2022.jpg",
            author = "RL GNZLZ",
            license = "CC BY-SA 2.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:Suzuki_Ertiga_1.5_GL_2022.jpg"
        ),
        ErtigaPhoto(
            id = "g2fl_2023_hybrid_front",
            generationId = "gen2_fl",
            title = "2023 Ertiga Hybrid GX — Front View",
            angle = PhotoViewAngle.FRONT,
            year = "2023",
            variantHint = "Hybrid GX / ZXi",
            colourHint = "Metallic Magma Grey",
            wikimediaFilename = "2023 Suzuki Ertiga Hybrid GX (front), South Surabaya (cropped).jpg",
            author = "Alex Neman",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2023_Suzuki_Ertiga_Hybrid_GX_(front),_South_Surabaya_(cropped).jpg"
        ),
        ErtigaPhoto(
            id = "g2fl_2024_glx_right",
            generationId = "gen2_fl",
            title = "2024 Ertiga 1.5 GLX Hybrid — Front Right",
            angle = PhotoViewAngle.THREE_QUARTER,
            year = "2024",
            variantHint = "GLX Hybrid / ZXi+",
            colourHint = "Dignity Brown / Khaki",
            wikimediaFilename = "2024 Suzuki Ertiga 1.5 GLX Hybrid in Brave Khaki Pearl, front right.jpg",
            author = "Ethan Llamas",
            license = "CC BY-SA 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2024_Suzuki_Ertiga_1.5_GLX_Hybrid_in_Brave_Khaki_Pearl,_front_right.jpg"
        ),
        ErtigaPhoto(
            id = "g2fl_2025_vxi_cng",
            generationId = "gen2_fl",
            title = "2025 Maruti Suzuki Ertiga VXi S-CNG (India)",
            angle = PhotoViewAngle.THREE_QUARTER,
            year = "2025",
            variantHint = "VXi S-CNG (India)",
            colourHint = "Pearl Arctic White",
            wikimediaFilename = "2025 Maruti Suzuki Ertiga VXi S-CNG.png",
            author = "Wikimedia Commons Contributor",
            license = "CC BY 4.0",
            sourcePage = "https://commons.wikimedia.org/wiki/File:2025_Maruti_Suzuki_Ertiga_VXi_S-CNG.png"
        )
    )

    fun forGeneration(genId: String): List<ErtigaPhoto> {
        val exact = photos.filter { it.generationId == genId }
        return if (exact.isNotEmpty()) exact else photos
    }

    fun findById(id: String?): ErtigaPhoto? = if (id == null) null else photos.firstOrNull { it.id == id }
}
