package de.magynhard.crystal.lexer

import com.intellij.lexer.FlexAdapter
import com.intellij.lexer.RestartableLexer
import com.intellij.lexer.TokenIterator

/**
 * Lexer adapter that encodes `interpolationDepth` and auxiliary lexer context
 * (heredoc queue/delimiter, percent literal delimiter/depth, macro control/body
 * depth, interpolation state stack) into the lexer state.
 *
 * Only state `0` (clean `YYINITIAL` with no active auxiliary context) is
 * restartable. Whenever auxiliary context is active, [AUX_CONTEXT_BIT] keeps
 * [getState] non-zero so IntelliJ's incremental highlighter walks back to the
 * nearest clean `0` boundary before re-lexing, and [start] resets all auxiliary
 * fields on a `0` restart so no stale state leaks across lexing runs.
 *
 * State encoding:
 * - bits 0..7: JFlex `yystate`
 * - bit 8 ([AUX_CONTEXT_BIT]): non-zero whenever auxiliary lexer context is active
 * - bits 16..31: `interpolationDepth`
 */
class CrystalLexerAdapter : FlexAdapter(CrystalLexer(null)), RestartableLexer {

    private var tokenLocated = false
    private var tokenStartHasAuxContext = false
    private var tokenStartInterpolationDepth = 0

    override fun getStartState(): Int = 0

    override fun isRestartableState(state: Int): Boolean = state == 0

    override fun locateToken() {
        if (!tokenLocated) {
            val flexLexer = flex as CrystalLexer
            tokenStartHasAuxContext = flexLexer.hasActiveContextState()
            tokenStartInterpolationDepth = flexLexer.interpolationDepth
            tokenLocated = true
        }
        super.locateToken()
    }

    override fun advance() {
        super.advance()
        tokenLocated = false
    }

    override fun getState(): Int {
        locateToken()
        val baseState = super.getState() and BASE_STATE_MASK
        val auxBit = if (tokenStartHasAuxContext) AUX_CONTEXT_BIT else 0
        return baseState or auxBit or (tokenStartInterpolationDepth shl 16)
    }

    override fun start(buffer: CharSequence, startOffset: Int, endOffset: Int, initialState: Int) {
        val flexLexer = flex as CrystalLexer
        tokenLocated = false
        if (initialState == 0) {
            flexLexer.resetContextState()
            tokenStartHasAuxContext = false
            tokenStartInterpolationDepth = 0
            super.start(buffer, startOffset, endOffset, 0)
            return
        }
        val baseState = initialState and BASE_STATE_MASK
        val depth = initialState ushr 16
        super.start(buffer, startOffset, endOffset, baseState)
        flexLexer.interpolationDepth = depth
        tokenStartHasAuxContext = flexLexer.hasActiveContextState()
        tokenStartInterpolationDepth = depth
    }

    override fun start(
        buffer: CharSequence,
        startOffset: Int,
        endOffset: Int,
        initialState: Int,
        tokenIterator: TokenIterator?,
    ) {
        start(buffer, startOffset, endOffset, initialState)
    }

    private companion object {
        private const val BASE_STATE_MASK = 0xFF
        private const val AUX_CONTEXT_BIT = 1 shl 8
    }
}
