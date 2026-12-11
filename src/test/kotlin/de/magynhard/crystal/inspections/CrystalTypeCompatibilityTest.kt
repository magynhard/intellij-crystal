package de.magynhard.crystal.inspections

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bare unparameterized generics in restrictions (`paragraph : Array`) are
 * `Array(_)` in Crystal and accept every instantiation of the same base,
 * while mismatched known bases stay definite mismatches (compiler-verified
 * against Crystal 1.21: `def f(a : Array); end; f([1, "x"])` compiles,
 * `def g(a : Array(String)); end; g(1)` does not).
 */
class CrystalTypeCompatibilityTest {

    @Test
    fun bareGenericParameterAcceptsAnyInstantiation() {
        assertTrue(CrystalTypeCompatibility.isCompatible("Array(String)", "Array"))
        assertTrue(CrystalTypeCompatibility.isCompatible("Array(Int32)", "Array"))
        assertTrue(CrystalTypeCompatibility.isCompatible("Array(TestHeaderHandler)", "Array"))
    }

    @Test
    fun bareGenericParameterRejectsDifferentBase() {
        assertFalse(CrystalTypeCompatibility.isCompatible("Hash(String, Int32)", "Array"))
    }

    @Test
    fun builtinParameterStaysDefiniteAgainstGenericArgument() {
        assertFalse(CrystalTypeCompatibility.isCompatible("Array(String)", "String"))
        assertFalse(CrystalTypeCompatibility.isCompatible("Array(String)", "Int32"))
    }

    @Test
    fun genericParameterStaysDefiniteAgainstBuiltinArgument() {
        assertFalse(CrystalTypeCompatibility.isCompatible("Int32", "Enumerable(HTTP::Handler)"))
        assertFalse(CrystalTypeCompatibility.isCompatible("String", "Array(String)"))
    }

    @Test
    fun bareGenericArgumentMatchesGenericParameterBase() {
        assertTrue(CrystalTypeCompatibility.isCompatible("Array", "Array(String)"))
        assertFalse(CrystalTypeCompatibility.isCompatible("Hash", "Array(String)"))
    }

    @Test
    fun unknownUserTypesStayLenient() {
        assertTrue(CrystalTypeCompatibility.isCompatible("SomeUserType", "SomeOtherType"))
        assertTrue(CrystalTypeCompatibility.isCompatible("Array(String)", "SomeHandlerModule"))
    }

    @Test
    fun hashUnionMatchesOverloadedNamedTupleOrWideHashUnion() {
        val paramUnion = "NamedTuple | Hash(String, String | Array(String))"
        assertTrue(CrystalTypeCompatibility.isCompatible("Hash(String, String) | NamedTuple", paramUnion))
        assertTrue(CrystalTypeCompatibility.isCompatible("Hash(String, String)", paramUnion))
        assertTrue(CrystalTypeCompatibility.isCompatible("NamedTuple", paramUnion))
        assertFalse(CrystalTypeCompatibility.isCompatible("Hash(String, Int32) | NamedTuple", paramUnion))
        assertFalse(CrystalTypeCompatibility.isCompatible("Hash(String, String) | Int32", paramUnion))
    }

    @Test
    fun splitTopLevelUnionPreservesNestedGenericUnions() {
        assertEquals(
            listOf("NamedTuple", "Hash(String, String | Array(String))"),
            CrystalTypeCompatibility.splitTopLevelUnion("NamedTuple | Hash(String, String | Array(String))"),
        )
        assertEquals(
            listOf("Hash(String, String | Array(String))"),
            CrystalTypeCompatibility.splitTopLevelUnion("Hash(String, String | Array(String))"),
        )
        assertEquals(
            listOf("Array(Int32 | String)"),
            CrystalTypeCompatibility.splitTopLevelUnion("Array(Int32 | String)"),
        )
    }

    @Test
    fun parenthesizedUnionMatchesMembersAndRejectsUnrelated() {
        assertTrue(CrystalTypeCompatibility.isCompatible("Char", "(Char | String)"))
        assertTrue(CrystalTypeCompatibility.isCompatible("String", "(Char | String)"))
        assertFalse(CrystalTypeCompatibility.isCompatible("Int32", "(Char | String)"))
    }

    @Test
    fun pointerShorthandMatchesPointerGeneric() {
        assertTrue(CrystalTypeCompatibility.isCompatible("UInt8*", "Pointer(UInt8)"))
        assertTrue(CrystalTypeCompatibility.isCompatible("Pointer(UInt8)", "UInt8*"))
        assertTrue(CrystalTypeCompatibility.isCompatible("UInt8**", "Pointer(Pointer(UInt8))"))
        assertTrue(CrystalTypeCompatibility.isCompatible("Pointer(Pointer(UInt8))", "UInt8**"))
        assertFalse(CrystalTypeCompatibility.isCompatible("String", "Int32*"))
        assertFalse(CrystalTypeCompatibility.isCompatible("Int32*", "String"))
    }

    @Test
    fun abstractIntAcceptsUnsignedAndSignedIntegersOnly() {
        assertTrue(CrystalTypeCompatibility.isCompatible("UInt32", "Int"))
        assertTrue(CrystalTypeCompatibility.isCompatible("UInt64", "Int"))
        assertTrue(CrystalTypeCompatibility.isCompatible("Int32", "Int"))
        assertFalse(CrystalTypeCompatibility.isCompatible("Float64", "Int"))
    }

    private fun assertEquals(expected: Any?, actual: Any?) {
        org.junit.Assert.assertEquals(expected, actual)
    }
}
