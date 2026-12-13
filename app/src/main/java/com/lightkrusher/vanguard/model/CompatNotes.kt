package com.lightkrusher.vanguard.model

import android.os.Build

fun compatNoteFor(titleOrId: String, fallback: String): String {
    val k = titleOrId.lowercase()
    val sdk = Build.VERSION.SDK_INT
    return when {
        k.contains("hwui") || k.contains("skiavk") || k.contains("shader") || k.contains("renderengine") ->
            "Sebagian ROM (termasuk ColorOS 12.1) membatasi setprop grafis lewat Shizuku non-root. Jika ditolak di tab Logs, biarkan default."
        k.contains("surfaceflinger") || k.contains("hw_overlays") ->
            "Perintah service call SurfaceFlinger berbeda di tiap versi Android dan sering ditolak SELinux pada shell non-root."
        k.contains("thermal") || k.contains("termal") ->
            "Dukungan thermalservice berbeda antar-vendor. Jika muncul ERR di tab Logs, berarti ROM mengunci kontrol termal."
        k.contains("phantom") ->
            "Efektif di Android 12+ (perangkat ini API $sdk). Di Android 11 ke bawah pengaturan ini tidak diperlukan."
        k.contains("freezer") ->
            "Didukung pada Android 12+ (perangkat ini API $sdk) jika kernel ROM mengaktifkan cgroup freezer."
        k.contains("game_overlay") || k.contains("downscale") || k.contains("fps") || k.contains("解像度") || k.contains("分辨率") || k.contains("разрешен") ->
            "downscaleFactor butuh Android 12+, sedangkan fps= butuh Android 13+ (perangkat ini API $sdk). Switch luar memakai com.mobile.legends; isi Paket game target di bawah untuk app lain lalu restart game."
        k.contains("anim") || k.contains("pointer") || k.contains("stay_awake") || k.contains("saat cas") || k.contains("dexopt") || k.contains("fstrim") ->
            "Kompatibel luas di Android 8.0+ (perangkat ini API $sdk) lewat izin shell Shizuku."
        else -> fallback
    }
}
