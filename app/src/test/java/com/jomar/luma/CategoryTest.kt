package com.jomar.luma

import com.jomar.luma.data.AppCategory
import com.jomar.luma.data.categorizeByPackage
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryTest {
    @Test fun knownPackages() {
        assertEquals(AppCategory.SOCIAL, categorizeByPackage("com.facebook.orca"))
        assertEquals(AppCategory.SOCIAL, categorizeByPackage("com.zhiliaoapp.musically"))
        assertEquals(AppCategory.GAMES, categorizeByPackage("com.mobile.legends"))
        assertEquals(AppCategory.ENTERTAINMENT, categorizeByPackage("com.google.android.youtube"))
        assertEquals(AppCategory.PRODUCTIVITY, categorizeByPackage("com.google.android.apps.classroom"))
        assertEquals(AppCategory.UTILITIES, categorizeByPackage("com.transsion.phonemaster"))
    }
}
