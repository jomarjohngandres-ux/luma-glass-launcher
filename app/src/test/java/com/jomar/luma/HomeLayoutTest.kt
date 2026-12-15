package com.jomar.luma

import com.jomar.luma.core.Folder
import com.jomar.luma.core.HomeLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutTest {
    @Test fun moveReorders() {
        assertEquals(listOf("b", "c", "a"), HomeLayout.move(listOf("a", "b", "c"), 0, 2))
        assertEquals(listOf("c", "a", "b"), HomeLayout.move(listOf("a", "b", "c"), 2, 0))
        assertEquals(listOf("a", "b", "c"), HomeLayout.move(listOf("a", "b", "c"), 5, 0))
        assertEquals(listOf("b", "c", "a"), HomeLayout.move(listOf("a", "b", "c"), 0, 99))
    }

    @Test fun appOnAppMakesFolderInTargetPlace() {
        val r = HomeLayout.dropOnto(listOf("a", "b", "c"), emptyList(), "c", "a", "f1", "Social")
        assertEquals(listOf("folder:f1", "b"), r.home)
        assertEquals(listOf(Folder("f1", "Social", listOf("a", "c"))), r.folders)
    }

    @Test fun appOnFolderJoinsIt() {
        val f = listOf(Folder("f1", "Games", listOf("a", "b")))
        val r = HomeLayout.dropOnto(listOf("folder:f1", "c"), f, "c", "folder:f1", "x", "")
        assertEquals(listOf("folder:f1"), r.home)
        assertEquals(listOf("a", "b", "c"), r.folders[0].apps)
    }

    @Test fun folderCannotBeDropped() {
        val f = listOf(Folder("f1", "G", listOf("a", "b")))
        val r = HomeLayout.dropOnto(listOf("folder:f1", "c"), f, "folder:f1", "c", "x", "")
        assertEquals(listOf("folder:f1", "c"), r.home)
    }

    @Test fun removingSecondToLastDissolvesFolder() {
        val f = listOf(Folder("f1", "G", listOf("a", "b")))
        val r = HomeLayout.removeFromFolder(listOf("x", "folder:f1", "y"), f, "f1", "b")
        assertEquals(listOf("x", "a", "b", "y"), r.home)
        assertTrue(r.folders.isEmpty())
    }

    @Test fun removingFromBigFolderPlacesAppAfterIt() {
        val f = listOf(Folder("f1", "G", listOf("a", "b", "c")))
        val r = HomeLayout.removeFromFolder(listOf("folder:f1", "y"), f, "f1", "b")
        assertEquals(listOf("folder:f1", "b", "y"), r.home)
        assertEquals(listOf("a", "c"), r.folders[0].apps)
    }

    @Test fun pruneDropsUninstalled() {
        val f = listOf(Folder("f1", "G", listOf("a", "gone")), Folder("f2", "H", listOf("gone2")))
        val r = HomeLayout.prune(listOf("folder:f1", "folder:f2", "b", "gone3"), f, setOf("a", "b"))
        assertEquals(listOf("a", "b"), r.home)
        assertTrue(r.folders.isEmpty())
    }

    @Test fun encodeRoundTripAndSanitizes() {
        val f = listOf(Folder("f1", "My|Games,\nNow", listOf("com.a/.Main", "com.b/com.b.X")), Folder("f2", "", listOf("c/d")))
        val back = HomeLayout.decode(HomeLayout.encode(f))
        assertEquals(2, back.size)
        assertEquals("My Games  Now", back[0].name)
        assertEquals(listOf("com.a/.Main", "com.b/com.b.X"), back[0].apps)
        assertEquals("Folder", back[1].name)
        assertTrue(HomeLayout.decode("garbage").isEmpty())
    }

    @Test fun recentsAreUniqueNewestFirst() {
        assertEquals(listOf("b", "a", "c"), HomeLayout.pushRecent(listOf("a", "b", "c"), "b"))
        assertEquals(3, HomeLayout.pushRecent(listOf("a", "b", "c"), "d", max = 3).size)
    }
}
