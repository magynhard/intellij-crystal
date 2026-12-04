package de.magynhard.crystal.hierarchy

import com.intellij.codeInsight.daemon.RelatedItemLineMarkerInfo
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import de.magynhard.crystal.psi.CrystalClassDefinition
import de.magynhard.crystal.psi.CrystalMethodDefinition

class CrystalHierarchyAndOverrideTest : BasePlatformTestCase() {

    fun testDirectSupertypesAndSubtypesAcrossClassAndModule() {
        val file = myFixture.configureByText(
            "test.cr",
            """
                module Drawable
                  abstract def draw : String
                end

                abstract class Shape
                  include Drawable
                  def describe : String
                    "shape"
                  end
                end

                class Circle < Shape
                  def draw : String
                    "circle"
                  end

                  def describe : String
                    super
                  end
                end
            """.trimIndent()
        )
        val classes = PsiTreeUtil.findChildrenOfType(file, CrystalClassDefinition::class.java).associateBy { it.name }
        val shape = requireNotNull(classes["Shape"])
        val circle = requireNotNull(classes["Circle"])

        assertEquals(listOf("Drawable"), CrystalHierarchyQuery.directSupertypes(shape).map { it.name })
        assertEquals(listOf("Shape"), CrystalHierarchyQuery.directSupertypes(circle).map { it.name })
        assertEquals(listOf("Circle"), CrystalHierarchyQuery.directSubtypes(shape).map { it.name })

        // Verify Type Hierarchy tree structures for both supertypes and subtypes views.
        val superTree = CrystalSupertypesTreeStructure(project, circle)
        val superChildren = superTree.getChildElements(superTree.rootElement)
            .filterIsInstance<CrystalHierarchyNodeDescriptor>()
        assertEquals(listOf("Shape"), superChildren.mapNotNull { (it.psiElement as? CrystalClassDefinition)?.name })

        val subTree = CrystalSubtypesTreeStructure(project, shape)
        val subChildren = subTree.getChildElements(subTree.rootElement)
            .filterIsInstance<CrystalHierarchyNodeDescriptor>()
        assertEquals(listOf("Circle"), subChildren.mapNotNull { (it.psiElement as? CrystalClassDefinition)?.name })
    }

    fun testGutterLineMarkersForImplementingAndOverridingMethods() {
        val file = myFixture.configureByText(
            "test.cr",
            """
                module Drawable
                  abstract def draw : String
                end

                class Shape
                  include Drawable

                  def describe : String
                    "shape"
                  end
                end

                class Circle < Shape
                  def draw : String
                    "circle"
                  end

                  def describe : String
                    super
                  end
                end
            """.trimIndent()
        )
        val provider = CrystalOverrideLineMarkerProvider()
        val methods = PsiTreeUtil.findChildrenOfType(file, CrystalMethodDefinition::class.java)

        val circleDraw = methods.single {
            it.name == "draw" && (de.magynhard.crystal.psi.CrystalPsiUtils.getEnclosingType(it) as? CrystalClassDefinition)?.name == "Circle"
        }
        val circleDrawMarkers = mutableListOf<RelatedItemLineMarkerInfo<*>>()
        provider.collectNavigationMarkers(requireNotNull(circleDraw.nameIdentifier), circleDrawMarkers)
        assertEquals(1, circleDrawMarkers.size)
        assertTrue(circleDrawMarkers.single().lineMarkerTooltip.orEmpty().startsWith("Implements method 'draw'"))

        val circleDescribe = methods.last { it.name == "describe" }
        val circleDescribeMarkers = mutableListOf<RelatedItemLineMarkerInfo<*>>()
        provider.collectNavigationMarkers(requireNotNull(circleDescribe.nameIdentifier), circleDescribeMarkers)
        assertEquals(1, circleDescribeMarkers.size)
        assertTrue(circleDescribeMarkers.single().lineMarkerTooltip.orEmpty().startsWith("Overrides method 'describe'"))

        val shapeDescribe = methods.first { it.name == "describe" }
        val shapeDescribeMarkers = mutableListOf<RelatedItemLineMarkerInfo<*>>()
        provider.collectNavigationMarkers(requireNotNull(shapeDescribe.nameIdentifier), shapeDescribeMarkers)
        assertEquals(1, shapeDescribeMarkers.size)
        assertTrue(shapeDescribeMarkers.single().lineMarkerTooltip.orEmpty().contains("Is overridden"))
    }

    fun testImplementAbstractMethodsInsertsTypedStubs() {
        myFixture.configureByText(
            "test.cr",
            """
                abstract class Base
                  abstract def run(count : Int32) : Bool

                  def helper
                    1
                  end
                end

                class Worker < Base
                  <caret>
                end
            """.trimIndent()
        )

        val handler = CrystalImplementMethodsHandler()
        assertTrue(handler.isValidFor(myFixture.editor, myFixture.file))
        handler.invoke(project, myFixture.editor, myFixture.file)

        myFixture.checkResult(
            """
                abstract class Base
                  abstract def run(count : Int32) : Bool

                  def helper
                    1
                  end
                end

                class Worker < Base
                  def run(count : Int32) : Bool
                    # TODO: implement
                  end
                end
            """.trimIndent()
        )
    }

    fun testOverrideMethodsInsertsSuperStubAndSkipsAlreadyDeclared() {
        myFixture.configureByText(
            "test.cr",
            """
                class Base
                  def alpha(x : Int32) : Int32
                    x
                  end

                  def beta
                    2
                  end
                end

                class Child < Base
                  def beta
                    3
                  end
                  <caret>
                end
            """.trimIndent()
        )

        val handler = CrystalOverrideMethodsHandler()
        assertTrue(handler.isValidFor(myFixture.editor, myFixture.file))
        handler.invoke(project, myFixture.editor, myFixture.file)

        myFixture.checkResult(
            """
                class Base
                  def alpha(x : Int32) : Int32
                    x
                  end

                  def beta
                    2
                  end
                end

                class Child < Base
                  def beta
                    3
                  end

                  def alpha(x : Int32) : Int32
                    super
                  end
                end
            """.trimIndent()
        )
    }
}
