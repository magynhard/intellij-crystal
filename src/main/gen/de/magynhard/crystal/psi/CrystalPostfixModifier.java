// This is a generated file. Not intended for manual editing.
package de.magynhard.crystal.psi;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.psi.PsiElement;

public interface CrystalPostfixModifier extends PsiElement {

  @Nullable
  CrystalExpression getExpression();

  @Nullable
  CrystalNestedIndexedAssignment getNestedIndexedAssignment();

  @Nullable
  CrystalPostfixConditionAssignment getPostfixConditionAssignment();

  @Nullable
  CrystalPostfixModifier getPostfixModifier();

}
