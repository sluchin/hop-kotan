/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package jp.hopkotan.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** [MenuMatcher] のテスト. */
class MenuMatcherTest {
    private val upopo = Tap("upopo", "PILSNER", "originals/upopo")
    private val harvest = Tap("Harvest Brew", "ALE")
    private val short = Tap("ab", "X")
    private val beers =
        listOf(
            Beer("originals/upopo", Series.ORIGINALS, "upopo", "PILSNER", "https://h/u"),
            Beer("freedoms/kagaribi", Series.FREEDOMS, "篝火 Kagaribi", "Alt", "https://h/k"),
        )

    /** 名前が含まれるビールを返す. 全角, 大文字, 空白, 記号の違いは同じ. 同じビールは 1 つ. */
    @Test
    fun find() {
        val text = "ＵＰＯＰＯ ¥750\nHARVEST-brew 700円\n篝火  kagaribi\nab"

        assertEquals(
            listOf("upopo", "Harvest Brew", "篝火 Kagaribi"),
            MenuMatcher.find(text, listOf(upopo, harvest, short), beers).map { it.name },
        )
        assertEquals("originals/upopo", MenuMatcher.find(text, listOf(upopo), beers)[0].beerId)
    }

    /** 英字の名前に日本語の読みが挟まれたり, 並べられたりしても, 英字と数字が同じなら見つかる. 数字が違えば見つからない. */
    @Test
    fun findWithJapaneseReading() {
        val kampoca = Tap("kampoca 2026", "Imperial Pumpkin Ale", "originalsplus/kampoca-2026")

        listOf(
            "kampoca 2026",
            "kampoca−カンポチャ−2026 ¥900",
            "カンポチャ-kampoca 2026",
        ).forEach { text ->
            assertEquals(
                listOf(kampoca),
                MenuMatcher.find(text, listOf(kampoca), emptyList()),
                text,
            )
        }
        assertEquals(
            emptyList(),
            MenuMatcher.find("kampoca−カンポチャ−2025", listOf(kampoca), emptyList()),
        )
        assertEquals(emptyList(), MenuMatcher.find("カンポチャ", listOf(kampoca), emptyList()))
        // 日本語を含む名前は, 今までどおり, 全体が同じときだけ
        val kagaribi = Tap("篝火 Kagaribi", "Alt", "freedoms/kagaribi")
        assertEquals(emptyList(), MenuMatcher.find("kagaribi", listOf(kagaribi), emptyList()))
    }

    /** 見つからなければ空. 短すぎる名前は探さない. */
    @Test
    fun findNothing() {
        assertEquals(emptyList(), MenuMatcher.find("nothing here", listOf(upopo), beers))
        assertEquals(emptyList(), MenuMatcher.find("ab ab ab", listOf(short), emptyList()))
    }

    /** 狭い範囲から順に見て, ビールが見つかった最初の候補のビールを返す. どこにもなければ空. */
    @Test
    fun findOrdered() {
        val candidates = listOf("M ¥780", "UPOPO", "upopo Harvest Brew")

        assertEquals(
            listOf("upopo"),
            MenuMatcher.findOrdered(candidates, listOf(upopo, harvest), beers).map { it.name },
        )
        assertEquals(emptyList(), MenuMatcher.findOrdered(listOf("none"), listOf(upopo), beers))
        assertEquals(emptyList(), MenuMatcher.findOrdered(emptyList(), listOf(upopo), beers))
    }

    /** 1 つの候補に複数のビールがあれば, 名前の終わりが一番後ろ (注文のボタンに一番近い) のビールだけを返す. */
    @Test
    fun findOrderedKeepsTheNearest() {
        val taps = listOf(upopo, harvest, Tap("篝火 Kagaribi", "Alt", "freedoms/kagaribi"))

        assertEquals(
            listOf("Harvest Brew"),
            MenuMatcher
                .findOrdered(
                    listOf("upopo ¥750\nHarvest Brew ¥700\nM L"),
                    taps,
                    emptyList(),
                ).map {
                    it.name
                },
        )
        // 日本語の読みを挟んだ名前も, 位置で比べる
        val kampoca = Tap("kampoca 2026", "Ale", "originalsplus/kampoca-2026")
        assertEquals(
            listOf("kampoca 2026"),
            MenuMatcher
                .findOrdered(
                    listOf("upopo\nカンポチャ kampoca 2026"),
                    listOf(upopo, kampoca),
                    emptyList(),
                ).map {
                    it.name
                },
        )
        // 終わりが同じ (名前が別の名前を含む) なら, 全て残す
        val both = listOf(harvest, Tap("upopo Harvest Brew", "Ale"))
        assertEquals(
            2,
            MenuMatcher.findOrdered(listOf("upopo Harvest Brew"), both, emptyList()).size,
        )
    }
}
