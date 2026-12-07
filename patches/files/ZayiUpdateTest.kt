/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZayiUpdateTest {

    @Test
    fun `newer version compares by number`() {
        assertTrue(ZayiUpdate.isNewerVersion("1.0.1", "1.0.0"))
        assertTrue(ZayiUpdate.isNewerVersion("1.10.0", "1.9.9"))
        assertTrue(ZayiUpdate.isNewerVersion("v2.0.0", "1.9.9"))
        assertFalse(ZayiUpdate.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(ZayiUpdate.isNewerVersion("0.9.9", "1.0.0"))
    }

    @Test
    fun `atom feed gives version notes and hash`() {
        val xml =
            """
            <feed><entry>
            <link href="https://github.com/zayi0702/zayi-browser/releases/tag/v1.0.1"/>
            <content type="html">&lt;p&gt;Fix page buttons.&lt;/p&gt;
            &lt;p&gt;SHA-256: ${"a".repeat(64)}&lt;/p&gt;</content>
            </entry></feed>
            """
                .trimIndent()
        val release = ZayiUpdate.parseReleasesAtom(xml)
        assertEquals("1.0.1", release?.version)
        assertEquals("a".repeat(64), release?.sha256)
        assertTrue(release?.notes?.contains("Fix page buttons.") == true)
        assertFalse(release?.notes?.contains("SHA-256") == true)
    }

    @Test
    fun `bad feed gives null`() {
        assertNull(ZayiUpdate.parseReleasesAtom("<feed></feed>"))
    }
}
