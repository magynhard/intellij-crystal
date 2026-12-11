package de.magynhard.crystal

import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.psi.CrystalTypes

class CrystalForallBindingTest : BasePlatformTestCase() {
    fun testSignatureAndBodyReferencesNavigateToForallInsteadOfGlobalType() {
        myFixture.configureByText("test.cr", """
            class T
            end
            def convert(type : T.class) : T forall T
              value : T
              T
            end
        """.trimIndent())
        val text = myFixture.editor.document.text
        val declaration = text.indexOf("forall T") + "forall ".length
        val offsets = listOf(text.indexOf("T.class"), text.indexOf(": T forall") + 2,
            text.indexOf("value : T") + "value : ".length, text.lastIndexOf("T\n"))
        for (offset in offsets) {
            val reference = myFixture.file.findReferenceAt(offset)
            assertNotNull("Each type-parameter use needs a reference", reference)
            val target = reference!!.resolve()
            assertNotNull(target)
            assertEquals(CrystalTypes.CONSTANT, target!!.node.elementType)
            assertEquals(declaration, target.textOffset)
            myFixture.editor.caretModel.moveToOffset(offset)
            myFixture.performEditorAction(IdeActions.ACTION_GOTO_DECLARATION)
            assertEquals(declaration, myFixture.caretOffset)
        }
    }

    fun testMultipleForallNamesAndMethodBoundaries() {
        myFixture.configureByText("test.cr", """
            def convert(left : T.class, right : U.class) : U forall T, U
            end
            def unrelated(value : T)
            end
        """.trimIndent())
        val text = myFixture.editor.document.text
        val t = text.indexOf("forall T") + "forall ".length
        val u = text.indexOf("T, U") + 3
        assertEquals(t, myFixture.file.findReferenceAt(text.indexOf("T.class"))!!.resolve()!!.textOffset)
        assertEquals(u, myFixture.file.findReferenceAt(text.indexOf("U.class"))!!.resolve()!!.textOffset)
        assertNull(myFixture.file.findReferenceAt(text.indexOf("value : T") + "value : ".length)!!.resolve())
    }

    fun testInterpolatedTypePrefixDoesNotNavigateToStaticType() {
        myFixture.configureByText("test.cr", "class UInt\nend\ndef generated : UInt{{8}}\nend")
        val offset = myFixture.editor.document.text.indexOf("UInt{{")
        assertNull(myFixture.file.findReferenceAt(offset))
    }

    fun testInterpolatedExpressionPrefixDoesNotNavigateToStaticType() {
        myFixture.configureByText("test.cr", "class UInt\nend\ndef consume(type)\nend\nconsume(UInt{{8}})")
        val offset = myFixture.editor.document.text.indexOf("UInt{{")
        assertNull(myFixture.file.findReferenceAt(offset))
    }

    fun testForallMemberDoesNotNavigateToSameNamedGlobalNamespace() {
        myFixture.configureByText("test.cr", """
            module T
              MAX = 1
            end
            def convert(type : T.class) forall T
              T::MAX
              ::T::MAX
            end
        """.trimIndent())
        val text = myFixture.editor.document.text
        val use = text.indexOf("T::MAX")
        assertEquals(text.indexOf("forall T") + "forall ".length,
            myFixture.file.findReferenceAt(use)!!.resolve()!!.textOffset)
        assertNull(myFixture.file.findReferenceAt(use + 3)!!.resolve())
        val absoluteUse = text.lastIndexOf("::T::MAX")
        assertEquals(text.indexOf("MAX ="), myFixture.file.findReferenceAt(absoluteUse + 5)!!.resolve()!!.textOffset)
    }

    fun testEnclosingStructTypeParametersResolveAndDoNotLeakToNestedType() {
        myFixture.configureByText("hexfloat.cr", """
            struct Hexfloat(F, U)
              def parse
                inf = F::INFINITY
                raw = U.new(0)
                {inf, raw}
              end
              class Nested
                def other
                  F::INFINITY
                end
              end
            end
            def top_level
              U.new
            end
        """.trimIndent())
        val text = myFixture.editor.document.text
        val fDecl = text.indexOf("(F, U)") + 1
        val uDecl = text.indexOf("(F, U)") + 4

        val fUse = text.indexOf("F::INFINITY")
        assertEquals(fDecl, myFixture.file.findReferenceAt(fUse)!!.resolve()!!.textOffset)
        val uUse = text.indexOf("U.new(0)")
        assertEquals(uDecl, myFixture.file.findReferenceAt(uUse)!!.resolve()!!.textOffset)

        val nestedF = text.lastIndexOf("F::INFINITY")
        assertNull(myFixture.file.findReferenceAt(nestedF)!!.resolve())
        val topU = text.lastIndexOf("U.new")
        assertNull(myFixture.file.findReferenceAt(topU)!!.resolve())
    }

    fun testExplicitMethodReceiverTypeParameterResolvesInsideMethod() {
        myFixture.configureByText("from_json.cr", """
            class Array(T)
            end
            def Array.from_json
              T.new
            end
            def other
              T.new
            end
        """.trimIndent())
        val text = myFixture.editor.document.text
        val tDecl = text.indexOf("Array(T)") + "Array(".length
        val insideFromJson = text.indexOf("T.new")
        assertEquals(tDecl, myFixture.file.findReferenceAt(insideFromJson)!!.resolve()!!.textOffset)
        val outside = text.lastIndexOf("T.new")
        assertNull(myFixture.file.findReferenceAt(outside)!!.resolve())
    }

    fun testIntrinsicTResolvesInsideTupleNamedTupleUnionNewAndNotString() {
        myFixture.configureByText("primitives.cr", """
            struct Tuple
            end
            struct NamedTuple
            end
            struct Union
            end
            class String
            end

            def Tuple.new
              T
            end
            def NamedTuple.new
              T
            end
            def Union.new
              T
            end
            def String.foo
              T
            end
        """.trimIndent())
        val text = myFixture.editor.document.text
        val tupleDecl = text.indexOf("struct Tuple") + "struct ".length
        val namedTupleDecl = text.indexOf("struct NamedTuple") + "struct ".length
        val unionDecl = text.indexOf("struct Union") + "struct ".length

        val tupleT = text.indexOf("def Tuple.new\n  T") + "def Tuple.new\n  ".length
        val namedTupleT = text.indexOf("def NamedTuple.new\n  T") + "def NamedTuple.new\n  ".length
        val unionT = text.indexOf("def Union.new\n  T") + "def Union.new\n  ".length
        val stringT = text.indexOf("def String.foo\n  T") + "def String.foo\n  ".length

        assertEquals(tupleDecl, myFixture.file.findReferenceAt(tupleT)!!.resolve()!!.textOffset)
        assertEquals(namedTupleDecl, myFixture.file.findReferenceAt(namedTupleT)!!.resolve()!!.textOffset)
        assertEquals(unionDecl, myFixture.file.findReferenceAt(unionT)!!.resolve()!!.textOffset)
        assertNull(myFixture.file.findReferenceAt(stringT)!!.resolve())
    }
}
