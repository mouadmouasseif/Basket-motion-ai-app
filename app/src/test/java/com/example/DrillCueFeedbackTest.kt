package com.example

import com.example.core.camera.RepCueEvent
import com.example.core.camera.classifyRepCueEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class DrillCueFeedbackTest {

    @Test
    fun classifyRepCueEvent_ignoresZeroUnchangedOrReset() {
        assertEquals(RepCueEvent.NONE, classifyRepCueEvent(0, 0))
        assertEquals(RepCueEvent.NONE, classifyRepCueEvent(5, 5))
        assertEquals(RepCueEvent.NONE, classifyRepCueEvent(8, 0))
        assertEquals(RepCueEvent.NONE, classifyRepCueEvent(12, 10))
    }

    @Test
    fun classifyRepCueEvent_emitsStandardForRegularIncrements() {
        assertEquals(RepCueEvent.STANDARD_REP, classifyRepCueEvent(0, 1))
        assertEquals(RepCueEvent.STANDARD_REP, classifyRepCueEvent(4, 5))
        assertEquals(RepCueEvent.STANDARD_REP, classifyRepCueEvent(11, 12))
        assertEquals(RepCueEvent.STANDARD_REP, classifyRepCueEvent(18, 19))
    }

    @Test
    fun classifyRepCueEvent_emitsMilestoneEveryTenRepsOrBoundaryCross() {
        assertEquals(RepCueEvent.MILESTONE_REP, classifyRepCueEvent(9, 10))
        assertEquals(RepCueEvent.MILESTONE_REP, classifyRepCueEvent(19, 20))
        assertEquals(RepCueEvent.MILESTONE_REP, classifyRepCueEvent(8, 11))
    }
}
