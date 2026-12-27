package de.magynhard.crystal.ameba.lsp

import com.intellij.platform.lsp.api.customization.LspCodeActionsSupport

/**
 * Enables diagnostic quick fixes (`Fix <Rule>`, `Ignore <Rule>`) while keeping
 * standalone intention actions off so `LspIntention0..14` neither duplicate
 * quick fixes nor bypass `.ecr` filtering in [AmebaLspDiagnosticsSupport].
 */
internal class AmebaLspCodeActionsSupport : LspCodeActionsSupport() {
    override val quickFixesSupport: Boolean = true
    override val intentionActionsSupport: Boolean = false
}
