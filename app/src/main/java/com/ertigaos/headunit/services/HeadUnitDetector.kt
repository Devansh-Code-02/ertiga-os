package com.ertigaos.headunit.services

import android.content.Context
import android.os.Build
import java.util.Locale

enum class OemCategory(val label: String) {
    RADIO("FM Radio"),
    BLUETOOTH("OEM Bluetooth"),
    EQ("DSP / Equalizer"),
    CARPLAY("CarPlay / AA Link"),
    CANBUS("Vehicle / CAN Bus"),
    DVR("Camera / DVR"),
    SWC("Steering Keys")
}

data class DetectedOemApp(
    val category: OemCategory,
    val label: String,
    val packageName: String
)

data class HeadUnitInfo(
    val platform: String,
    val androidVersion: String,
    val deviceSummary: String,
    val detectedApps: Map<OemCategory, List<DetectedOemApp>>
) {
    fun firstFor(cat: OemCategory): DetectedOemApp? = detectedApps[cat]?.firstOrNull()
}

/**
 * Auto-detects aftermarket Android car head unit platforms & installed OEM apps across:
 *   Topway (TS7/TS9/TS10/TS18/T3L), FYT/SYU (UIS7862/8581A), MTK (8227L/AC8257/XYAuto),
 *   Rockchip (PX3/PX5/PX6/MTC), Allwinner (T3/T5/K2001/K2501), Qualcomm (SD662/QCM6125),
 *   and standard Android tablets/phones.
 */
object HeadUnitDetector {

    private val radioCandidates = listOf(
        "com.syu.radio" to "SYU/FYT Radio",
        "com.tw.radio" to "Topway Radio",
        "com.ts.mainui" to "TS Radio / Main",
        "com.microntek.radio" to "MTC/Rockchip Radio",
        "com.hct.radio" to "HCT Radio",
        "com.xyauto.radio" to "XYAuto Radio",
        "com.fyt.radio" to "FYT Radio",
        "com.android.fmradio" to "FM Radio",
        "com.autochips.radio" to "AC8257 Radio",
        "com.hzbhd.ui.radio" to "BHD Radio",
        "com.car.fm" to "Car FM",
        "com.goodocom.gocsdk" to "Goodocom Radio",
        "com.nwd.radio" to "NWD Radio",
        "com.didi.radio" to "OEM Radio"
    )

    private val btCandidates = listOf(
        "com.syu.bt" to "SYU/FYT Bluetooth",
        "com.tw.bt" to "Topway Bluetooth",
        "com.ts.bt" to "TS Bluetooth",
        "com.microntek.bluetooth" to "MTC Bluetooth",
        "com.xyauto.bt" to "XYAuto Bluetooth",
        "com.autochips.bluetooth" to "AC8257 Bluetooth",
        "com.nwd.bt" to "NWD Bluetooth",
        "com.szkaier.bt" to "Kaier Bluetooth",
        "com.hzbhd.ui.bt" to "BHD Bluetooth",
        "com.goodocom.gocbt" to "OEM BT Phone"
    )

    private val eqCandidates = listOf(
        "com.syu.eq" to "SYU/FYT DSP EQ",
        "com.tw.eq" to "Topway EQ",
        "com.ts.eq" to "TS DSP EQ",
        "com.microntek.eq" to "MTC Equalizer",
        "com.xyauto.eq" to "XYAuto DSP",
        "com.autochips.eq" to "AC8257 EQ",
        "com.hzbhd.ui.eq" to "BHD DSP"
    )

    private val carPlayCandidates = listOf(
        "com.zjinnova.zlink" to "ZLink (CarPlay / AA)",
        "com.zjinnova.zlink5" to "ZLink 5",
        "com.suding.speedplay" to "SpeedPlay / CarLink",
        "com.tlink.app" to "TLink (CarPlay / AA)",
        "com.autolink.carplay" to "AutoLink CarPlay",
        "cn.manstep.phonlink" to "AutoKit (Carlinkit)",
        "cn.manstep.phonlink2" to "AutoKit",
        "gb.xxy.hr" to "Headunit Reloaded",
        "com.carlink.app" to "CarLink 2.0",
        "com.easyconn" to "EasyConnection"
    )

    private val canbusCandidates = listOf(
        "com.syu.canbus" to "SYU Car Info / CAN",
        "com.tw.canbus" to "Topway CAN Bus",
        "com.ts.canbus" to "TS CAN Bus",
        "com.microntek.carsettings" to "MTC Car Settings",
        "com.xyauto.carinfo" to "XYAuto Car Info",
        "com.hzbhd.ui.canbus" to "BHD CAN Bus"
    )

    private val dvrCandidates = listOf(
        "com.syu.dvr" to "SYU DVR",
        "com.tw.dvr" to "Topway DVR",
        "com.ts.dvr" to "TS Dash Cam",
        "com.microntek.dvr" to "MTC DVR",
        "com.xyauto.dvr" to "XYAuto DVR",
        "com.autochips.dvr" to "DVR Camera",
        "com.ankai.cardvr" to "USB DVR",
        "com.hdvr.app" to "HD DVR"
    )

    private val swcCandidates = listOf(
        "com.syu.swc" to "SYU Steering Keys",
        "com.tw.swc" to "Topway Steering Keys",
        "com.microntek.swc" to "MTC Steering Keys",
        "com.xyauto.swc" to "XYAuto SWC",
        "com.ts.swc" to "TS Steering Keys"
    )

    fun detect(context: Context): HeadUnitInfo {
        val fp = "${Build.MANUFACTURER} ${Build.MODEL} ${Build.BRAND} ${Build.HARDWARE} ${Build.BOARD} ${Build.DISPLAY}".lowercase(Locale.US)
        val pm = context.packageManager

        fun scan(cat: OemCategory, list: List<Pair<String, String>>): List<DetectedOemApp> {
            return list.mapNotNull { (pkg, lbl) ->
                if (pm.getLaunchIntentForPackage(pkg) != null) DetectedOemApp(cat, lbl, pkg) else null
            }
        }

        val map = linkedMapOf(
            OemCategory.RADIO to scan(OemCategory.RADIO, radioCandidates),
            OemCategory.BLUETOOTH to scan(OemCategory.BLUETOOTH, btCandidates),
            OemCategory.EQ to scan(OemCategory.EQ, eqCandidates),
            OemCategory.CARPLAY to scan(OemCategory.CARPLAY, carPlayCandidates),
            OemCategory.CANBUS to scan(OemCategory.CANBUS, canbusCandidates),
            OemCategory.DVR to scan(OemCategory.DVR, dvrCandidates),
            OemCategory.SWC to scan(OemCategory.SWC, swcCandidates)
        )

        val platform = when {
            fp.contains("ts18") -> "Topway TS18"
            fp.contains("ts10") -> "Topway TS10"
            fp.contains("ts7") || fp.contains("topway") || map[OemCategory.RADIO]?.any { it.packageName.contains("tw.") || it.packageName.contains("ts.") } == true -> "Topway TS7 / T-Series"
            fp.contains("uis7862") || fp.contains("uis8581") || fp.contains("fyt") || fp.contains("syu") || map[OemCategory.RADIO]?.any { it.packageName.contains("syu") } == true -> "FYT / SYU (Unisoc)"
            fp.contains("ac8257") || fp.contains("8227l") || fp.contains("yt9216") || fp.contains("xyauto") || map[OemCategory.RADIO]?.any { it.packageName.contains("xyauto") || it.packageName.contains("autochips") } == true -> "MTK / XYAuto (8227L / 8257)"
            fp.contains("px6") || fp.contains("px5") || fp.contains("px3") || fp.contains("rk3399") || fp.contains("microntek") || map[OemCategory.RADIO]?.any { it.packageName.contains("microntek") } == true -> "Rockchip MTC (PX3/PX5/PX6)"
            fp.contains("k2001") || fp.contains("k2501") || fp.contains("t3") || fp.contains("t5") || fp.contains("allwinner") || fp.contains("sun8i") -> "Allwinner (T3 / T5 / K2501)"
            fp.contains("qcm6125") || fp.contains("sm6115") || fp.contains("bengal") || fp.contains("trinket") -> "Qualcomm Snapdragon Auto"
            else -> "Universal Android (${Build.MANUFACTURER})"
        }

        val androidVer = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val summary = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        return HeadUnitInfo(platform, androidVer, summary, map)
    }
}
