package de.magynhard.crystal.intentions

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class CrystalIntentionsTest : BasePlatformTestCase() {

    fun testConvertBraceBlockToDoEnd() {
        myFixture.configureByText(
            "test.cr",
            """
                def demo(users)
                  users.map { |u| u.na<caret>me }
                end
            """.trimIndent()
        )
        val intention = myFixture.findSingleIntention("Convert '{ ... }' block to 'do ... end'")
        myFixture.launchAction(intention)
        myFixture.checkResult(
            """
                def demo(users)
                  users.map do |u|
                    u.name
                  end
                end
            """.trimIndent()
        )
    }

    fun testConvertDoEndBlockToBraces() {
        myFixture.configureByText(
            "test.cr",
            """
                def demo(users)
                  users.map do |u|
                    u.na<caret>me
                  end
                end
            """.trimIndent()
        )
        val intention = myFixture.findSingleIntention("Convert 'do ... end' block to '{ ... }'")
        myFixture.launchAction(intention)
        myFixture.checkResult(
            """
                def demo(users)
                  users.map { |u| u.name }
                end
            """.trimIndent()
        )
    }

    fun testMultiStatementDoBlockDoesNotOfferBraceConversion() {
        myFixture.configureByText(
            "test.cr",
            """
                users.each do |u|
                  puts u<caret>
                  u.save
                end
            """.trimIndent()
        )
        assertEmpty(myFixture.filterAvailableIntentions("Convert 'do ... end' block to '{ ... }'"))
    }

    fun testConvertPostfixIfToBlock() {
        myFixture.configureByText(
            "test.cr",
            """
                def check(user)
                  return nil i<caret>f user.nil?
                end
            """.trimIndent()
        )
        val intention = myFixture.findSingleIntention("Convert postfix 'if' to 'if ... end' block")
        myFixture.launchAction(intention)
        myFixture.checkResult(
            """
                def check(user)
                  if user.nil?
                    return nil
                  end
                end
            """.trimIndent()
        )
    }

    fun testConvertBlockIfToPostfix() {
        myFixture.configureByText(
            "test.cr",
            """
                def check(user)
                  i<caret>f user.nil?
                    return nil
                  end
                end
            """.trimIndent()
        )
        val intention = myFixture.findSingleIntention("Convert 'if ... end' block to postfix 'if'")
        myFixture.launchAction(intention)
        myFixture.checkResult(
            """
                def check(user)
                  return nil if user.nil?
                end
            """.trimIndent()
        )
    }

    fun testValueReturningIfExpressionDoesNotOfferPostfixConversion() {
        myFixture.configureByText(
            "test.cr",
            """
                x = i<caret>f ok
                  1
                end
            """.trimIndent()
        )
        assertEmpty(myFixture.filterAvailableIntentions("Convert 'if ... end' block to postfix 'if'"))
    }

    fun testInvertNegatedIfToUnless() {
        myFixture.configureByText(
            "test.cr",
            """
                i<caret>f !user.active?
                  deny_access
                end
            """.trimIndent()
        )
        val intention = myFixture.findSingleIntention("Replace 'if' with 'unless'")
        myFixture.launchAction(intention)
        myFixture.checkResult(
            """
                unless user.active?
                  deny_access
                end
            """.trimIndent()
        )
    }

    fun testInvertIfElseSwapsBranches() {
        myFixture.configureByText(
            "test.cr",
            """
                i<caret>f ready
                  start
                else
                  wait
                end
            """.trimIndent()
        )
        val intention = myFixture.findSingleIntention("Replace 'if' with 'unless'")
        myFixture.launchAction(intention)
        myFixture.checkResult(
            """
                unless ready
                  wait
                else
                  start
                end
            """.trimIndent()
        )
    }

    fun testInvertComparisonAndPostfixUnless() {
        assertEquals("a != b", invertConditionText("a == b"))
        assertEquals("a >= b", invertConditionText("a < b"))
        assertEquals("!(a && b)", invertConditionText("a && b"))

        myFixture.configureByText(
            "test.cr",
            """
                return un<caret>less count == 0
            """.trimIndent()
        )
        val intention = myFixture.findSingleIntention("Replace postfix 'unless' with 'if'")
        myFixture.launchAction(intention)
        myFixture.checkResult(
            """
                return if count != 0
            """.trimIndent()
        )
    }
}
