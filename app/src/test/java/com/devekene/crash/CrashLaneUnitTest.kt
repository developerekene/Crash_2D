package com.devekene.crash

import com.devekene.crash.game.Lane
import org.junit.Assert.assertEquals
import org.junit.Test

class CrashLaneUnitTest {
    @Test
    fun `lane transitions left and right clamp at highway edges`() {
        assertEquals(Lane.LEFT, Lane.CENTER.moveLeft())
        assertEquals(Lane.LEFT, Lane.LEFT.moveLeft())
        assertEquals(Lane.RIGHT, Lane.CENTER.moveRight())
        assertEquals(Lane.RIGHT, Lane.RIGHT.moveRight())
    }
}
