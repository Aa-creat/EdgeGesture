package com.omarea.gesture.core.recents

import android.content.Intent
import java.util.concurrent.CopyOnWriteArrayList

/**
 * 最近任务切换历史追踪器
 */
class RecentsTracker(
    private val homeIdentifier: String = Intent.CATEGORY_HOME
) {
    private val recents = ArrayList<String>()
    val whiteList: MutableList<String> = CopyOnWriteArrayList()
    val blackList: MutableList<String> = CopyOnWriteArrayList()
    val inputMethods: MutableList<String> = CopyOnWriteArrayList()
    val launcherApps: MutableList<String> = CopyOnWriteArrayList()

    private var index = -1
    private var currentTop = ""

    fun clear() {
        synchronized(recents) {
            recents.clear()
            currentTop = ""
            index = -1
        }
    }

    fun addRecent(packageName: String?) {
        if (packageName.isNullOrEmpty() || currentTop == packageName) {
            return
        }

        synchronized(recents) {
            val searchResult = recents.indexOf(packageName)
            if (searchResult > -1) {
                recents.removeAt(searchResult)
            }

            // 回到桌面时桌面应排在当前应用之后，确保在桌面上切换上个应用时能回到桌面之前的应用
            if (searchResult > -1 && homeIdentifier != packageName) {
                if (index in 0..recents.size) {
                    recents.add(index, packageName)
                } else {
                    recents.add(packageName)
                }
            } else {
                val indexCurrent = recents.indexOf(currentTop)
                if (indexCurrent > -1 && indexCurrent + 1 <= recents.size) {
                    recents.add(indexCurrent + 1, packageName)
                } else {
                    recents.add(packageName)
                }
            }

            index = recents.indexOf(packageName)
            currentTop = packageName
        }
    }

    fun moveNext(): String? {
        var packageName: String? = null
        synchronized(recents) {
            if (recents.isEmpty()) {
                return null
            }
            val size = recents.size
            for (i in 0 until size) {
                index = if (index < size - 1) index + 1 else 0
                packageName = recents[index]
                if (homeIdentifier != packageName || size <= 1) {
                    break
                }
            }
        }
        return packageName
    }

    fun movePrevious(): String? {
        var packageName: String? = null
        synchronized(recents) {
            if (recents.isEmpty()) {
                return null
            }
            val size = recents.size
            for (i in 0 until size) {
                index = if (index > 0) index - 1 else size - 1
                packageName = recents[index]
                if (homeIdentifier != packageName || size <= 1) {
                    break
                }
            }
        }
        return packageName
    }
}
