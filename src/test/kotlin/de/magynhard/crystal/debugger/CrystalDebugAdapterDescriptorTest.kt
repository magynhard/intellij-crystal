package de.magynhard.crystal.debugger

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class CrystalDebugAdapterDescriptorTest : BasePlatformTestCase() {
    fun testProviderCreatesDescriptorWithCrystalBreakpointTypes() {
        val descriptor = CrystalDebugAdapterSupportProvider().createDebugAdapterDescriptor(project)
        val breakpoints = descriptor.breakpointsDescription
        assertEquals(CrystalLineBreakpointType::class.java, breakpoints.sourceBreakpointType)
        assertEquals(CrystalExceptionBreakpointType::class.java, breakpoints.exceptionBreakpointType)
    }
}
