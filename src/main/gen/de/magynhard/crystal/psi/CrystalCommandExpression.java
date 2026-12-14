// This is a generated file. Not intended for manual editing.
package de.magynhard.crystal.psi;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.psi.PsiElement;

public interface CrystalCommandExpression extends PsiElement {

  @NotNull
  List<CrystalAssignment> getAssignmentList();

  @NotNull
  List<CrystalExpression> getExpressionList();

  @NotNull
  List<CrystalPostfixModifier> getPostfixModifierList();

}
