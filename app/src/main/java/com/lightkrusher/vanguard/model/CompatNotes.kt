package com.lightkrusher.vanguard.model

import android.os.Build

fun compatNoteFor(titleOrId: String, fallback: String, langCode: String = "id"): String {
    val k = titleOrId.lowercase()
    val sdk = Build.VERSION.SDK_INT
    return when {
        k.contains("hwui") || k.contains("skiavk") || k.contains("shader") || k.contains("renderengine") ||
            k.contains("レンダラー") || k.contains("渲染器") || k.contains("renderizador") || k.contains("рендерер") ||
            k.contains("マルチスレッド") || k.contains("多线程") || k.contains("multihilo") || k.contains("multithread") || k.contains("многопоточ") ->
            when (langCode) {
                "en" -> "Some ROMs (including ColorOS 12.1) restrict graphics setprop via non-root Shizuku. If rejected in Logs, keep default."
                "ja" -> "一部の ROM (ColorOS 12.1 など) では非 root の Shizuku から描画系 setprop が制限されます。Logs で拒否された場合は初期値のままにしてください。"
                "zh" -> "部分 ROM（包括 ColorOS 12.1）会限制非 root Shizuku 修改图形 setprop。若 Logs 显示拒绝，请保持默认。"
                "es" -> "Algunas ROM (incluida ColorOS 12.1) restringen setprop gráficos por Shizuku sin root. Si Logs lo rechaza, déjalo por defecto."
                "pt" -> "Algumas ROMs (incluindo ColorOS 12.1) restringem setprop gráficos via Shizuku sem root. Se rejeitado nos Logs, mantenha o padrão."
                "ru" -> "Некоторые прошивки (включая ColorOS 12.1) блокируют графические setprop через Shizuku без root. При отказе в Logs оставьте стандарт."
                else -> "Sebagian ROM (termasuk ColorOS 12.1) membatasi setprop grafis lewat Shizuku non-root. Jika ditolak di tab Logs, biarkan default."
            }

        k.contains("surfaceflinger") || k.contains("hw_overlays") || k.contains("合成") || k.contains("композиц") ->
            when (langCode) {
                "en" -> "SurfaceFlinger service call codes vary by Android version and are often blocked by SELinux on non-root shell."
                "ja" -> "SurfaceFlinger の service call 番号は Android バージョンごとに異なり、非 root シェルでは SELinux に拒否されることがあります。"
                "zh" -> "SurfaceFlinger 的 service call 指令因 Android 版本而异，非 root Shell 下常被 SELinux 拦截。"
                "es" -> "Los códigos service call de SurfaceFlinger varían según Android y SELinux suele bloquearlos sin root."
                "pt" -> "Os códigos service call do SurfaceFlinger variam por versão do Android e costumam ser bloqueados pelo SELinux sem root."
                "ru" -> "Коды service call SurfaceFlinger зависят от версии Android и часто блокируются SELinux в оболочке без root."
                else -> "Perintah service call SurfaceFlinger berbeda di tiap versi Android dan sering ditolak SELinux pada shell non-root."
            }

        k.contains("thermal") || k.contains("termal") || k.contains("温度") || k.contains("温控") || k.contains("térmic") || k.contains("термо") ->
            when (langCode) {
                "en" -> "thermalservice support varies by vendor. If ERR appears in Logs, the ROM locks thermal controls."
                "ja" -> "thermalservice の対応はメーカーごとに異なります。Logs に ERR が出る場合、ROM 側で温度制御がロックされています。"
                "zh" -> "thermalservice 支持因厂商而异。若 Logs 出现 ERR，说明系统锁定了温控接口。"
                "es" -> "El soporte de thermalservice varía por fabricante. Si aparece ERR en Logs, la ROM bloquea el control térmico."
                "pt" -> "O suporte a thermalservice varia por fabricante. Se aparecer ERR nos Logs, a ROM bloqueia o controle térmico."
                "ru" -> "Поддержка thermalservice зависит от производителя. Если в Logs появляется ERR, прошивка блокирует термоконтроль."
                else -> "Dukungan thermalservice berbeda antar-vendor. Jika muncul ERR di tab Logs, berarti ROM mengunci kontrol termal."
            }

        k.contains("phantom") || k.contains("幻影") ->
            when (langCode) {
                "en" -> "Effective on Android 12+ (this device is API $sdk). Not needed on Android 11 or lower."
                "ja" -> "Android 12 以降で有効です (この端末は API $sdk)。Android 11 以下では不要です。"
                "zh" -> "适用于 Android 12+（当前设备为 API $sdk）。Android 11 及以下无需此项。"
                "es" -> "Efectivo en Android 12+ (este dispositivo es API $sdk). No es necesario en Android 11 o inferior."
                "pt" -> "Efetivo no Android 12+ (este aparelho é API $sdk). Não é necessário no Android 11 ou inferior."
                "ru" -> "Работает на Android 12+ (это устройство API $sdk). На Android 11 и ниже не требуется."
                else -> "Efektif di Android 12+ (perangkat ini API $sdk). Di Android 11 ke bawah pengaturan ini tidak diperlukan."
            }

        k.contains("freezer") || k.contains("凍結") || k.contains("冻结") || k.contains("congel") || k.contains("замороз") ->
            when (langCode) {
                "en" -> "Supported on Android 12+ (this device is API $sdk) when the ROM kernel enables cgroup freezer."
                "ja" -> "ROM カーネルで cgroup freezer が有効な Android 12 以降で動作します (この端末は API $sdk)。"
                "zh" -> "当内核启用 cgroup freezer 时，支持 Android 12+（当前设备为 API $sdk）。"
                "es" -> "Compatible con Android 12+ (este dispositivo es API $sdk) si el kernel habilita cgroup freezer."
                "pt" -> "Compatível com Android 12+ (este aparelho é API $sdk) quando o kernel ativa cgroup freezer."
                "ru" -> "Поддерживается на Android 12+ (это устройство API $sdk), если ядро включает cgroup freezer."
                else -> "Didukung pada Android 12+ (perangkat ini API $sdk) jika kernel ROM mengaktifkan cgroup freezer."
            }

        k.contains("game_overlay") || k.contains("downscale") || k.contains("fps") ||
            k.contains("解像度") || k.contains("分辨率") || k.contains("resolución") || k.contains("resolução") || k.contains("разрешен") ->
            when (langCode) {
                "en" -> "downscaleFactor requires Android 12+, while fps= cap requires Android 13+ (this device is API $sdk). Outer switch targets com.mobile.legends; set Target game package below for other apps, then restart the game."
                "ja" -> "downscaleFactor は Android 12 以上、fps= 上限は Android 13 以上が必要です (この端末は API $sdk)。外側のスイッチは com.mobile.legends 対象です。他のアプリは下の対象パッケージ欄に入力し、ゲームを再起動してください。"
                "zh" -> "downscaleFactor 需要 Android 12+，fps= 帧率限制需要 Android 13+（当前设备为 API $sdk）。外部开关默认作用于 com.mobile.legends；其他游戏请在下方填写目标包名后重启游戏。"
                "es" -> "downscaleFactor requiere Android 12+ y el límite fps= requiere Android 13+ (este dispositivo es API $sdk). El interruptor externo usa com.mobile.legends; escribe otro paquete abajo y reinicia el juego."
                "pt" -> "downscaleFactor exige Android 12+ e o limite fps= exige Android 13+ (este aparelho é API $sdk). A chave externa usa com.mobile.legends; informe outro pacote abaixo e reinicie o jogo."
                "ru" -> "downscaleFactor требует Android 12+, а лимит fps= — Android 13+ (это устройство API $sdk). Внешний переключатель задаёт com.mobile.legends; для другой игры укажите пакет ниже и перезапустите её."
                else -> "downscaleFactor butuh Android 12+, sedangkan fps= butuh Android 13+ (perangkat ini API $sdk). Switch luar memakai com.mobile.legends; isi Paket game target di bawah untuk app lain lalu restart game."
            }

        k.contains("game_mode") || k.contains("mode game") || k.contains("game mode") ||
            k.contains("ゲームモード") || k.contains("游戏模式") || k.contains("modo de juego") || k.contains("modo de jogo") || k.contains("игровой режим") ->
            when (langCode) {
                "en" -> "Requires Android 12+ (this device is API $sdk). Outer switch targets com.mobile.legends; enter another package below if needed."
                "ja" -> "Android 12 以上が必要です (この端末は API $sdk)。外側のスイッチは com.mobile.legends 対象です。必要に応じて下のパッケージ名を変更してください。"
                "zh" -> "需要 Android 12+（当前设备为 API $sdk）。外部开关默认作用于 com.mobile.legends；如需其他游戏请在下方输入包名。"
                "es" -> "Requiere Android 12+ (este dispositivo es API $sdk). El interruptor externo usa com.mobile.legends; cambia el paquete abajo si lo necesitas."
                "pt" -> "Exige Android 12+ (este aparelho é API $sdk). A chave externa usa com.mobile.legends; altere o pacote abaixo se precisar."
                "ru" -> "Требуется Android 12+ (это устройство API $sdk). Внешний переключатель задаёт com.mobile.legends; при необходимости укажите другой пакет ниже."
                else -> "Butuh Android 12+ (perangkat ini API $sdk). Switch luar memakai com.mobile.legends; isi Paket game target di bawah untuk game lain."
            }

        k.contains("anim") || k.contains("pointer") || k.contains("stay_awake") || k.contains("saat cas") ||
            k.contains("dexopt") || k.contains("fstrim") || k.contains("compile_game") || k.contains("kompilasi game") ||
            k.contains("アニメ") || k.contains("动画") || k.contains("анимац") || k.contains("コンパイル") || k.contains("编译") || k.contains("компиляц") ->
            when (langCode) {
                "en" -> "Widely compatible on Android 8.0+ (this device is API $sdk) via Shizuku shell permission."
                "ja" -> "Shizuku のシェル権限により Android 8.0 以降で幅広く動作します (この端末は API $sdk)。"
                "zh" -> "通过 Shizuku Shell 权限在 Android 8.0+ 上广泛兼容（当前设备为 API $sdk）。"
                "es" -> "Amplia compatibilidad en Android 8.0+ (este dispositivo es API $sdk) mediante permisos shell de Shizuku."
                "pt" -> "Ampla compatibilidade no Android 8.0+ (este aparelho é API $sdk) via permissão shell do Shizuku."
                "ru" -> "Широко совместимо на Android 8.0+ (это устройство API $sdk) через права shell Shizuku."
                else -> "Kompatibel luas di Android 8.0+ (perangkat ini API $sdk) lewat izin shell Shizuku."
            }

        else -> fallback
    }
}
