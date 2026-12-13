package com.okusezu.hummm.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatesTest {
    @Test fun comparesVersionsAsNumbers() {
        assertTrue(Updates.newer("0.5.10", "0.5.9"))
        assertTrue(Updates.newer("0.6.0", "0.5.10"))
        assertTrue(Updates.newer("v1.0", "0.9.9"))
        assertFalse(Updates.newer("0.6.0", "0.6.0"))
        assertFalse(Updates.newer("0.6", "0.6.0"))
        assertFalse(Updates.newer("0.5.9", "0.5.10"))
    }

    @Test fun picksHighestReleaseWithAnApk() {
        val json = """[
            {"tag_name": "v0.5.9", "draft": false, "assets": [{"name": "hummm-0.5.9.apk", "browser_download_url": "u9"}]},
            {"tag_name": "v0.7.0", "draft": true, "assets": [{"name": "hummm-0.7.0.apk", "browser_download_url": "u7"}]},
            {"tag_name": "v0.6.1", "draft": false, "assets": [{"name": "notes.txt", "browser_download_url": "x"}]},
            {"tag_name": "v0.5.10", "draft": false, "prerelease": true, "assets": [{"name": "hummm-0.5.10.apk", "browser_download_url": "u10"}]}
        ]"""
        assertEquals(Updates.Release("0.5.10", "u10"), Updates.newest(json))
        assertNull(Updates.newest("[]"))
    }
}
