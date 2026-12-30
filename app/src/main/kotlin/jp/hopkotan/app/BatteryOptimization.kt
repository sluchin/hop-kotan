/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package jp.hopkotan.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.core.net.toUri

/**
 * 電池の最適化の対象から外すよう頼む (機種の省電力機能で, 新しいビールの定期の確認が止められないように).
 * 既に外れていれば, システムの画面は出さない.
 *
 * Google Play の規約で制限される使い方だが, このアプリは Play では配らないので問題ない.
 *
 * @receiver 画面
 */
@SuppressLint("BatteryLife")
fun Activity.ignoreBatteryOptimization() {
    if (getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)) {
        return
    }
    startActivity(
        Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            "package:$packageName".toUri(),
        ),
    )
}
