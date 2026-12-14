// This is a generated file. Not intended for manual editing.
package de.magynhard.crystal.psi;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.psi.PsiElement;

public interface CrystalMultiAssignment extends PsiElement {

  @NotNull
  List<CrystalExpression> getExpressionList();

  @Nullable
  CrystalHeredocBodies getHeredocBodies();

  @NotNull
  List<CrystalMultiAssignTarget> getMultiAssignTargetList();

  @NotNull
  List<CrystalNestedAssignment> getNestedAssignmentList();

  @NotNull
  List<CrystalNestedIndexedAssignment> getNestedIndexedAssignmentList();

  @Nullable
  CrystalPostfixModifier getPostfixModifier();

}
