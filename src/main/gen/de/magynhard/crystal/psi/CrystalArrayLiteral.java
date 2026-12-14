// This is a generated file. Not intended for manual editing.
package de.magynhard.crystal.psi;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.psi.PsiElement;

public interface CrystalArrayLiteral extends PsiElement {

  @Nullable
  CrystalExpressionList getExpressionList();

  @NotNull
  List<CrystalHeredocBodies> getHeredocBodiesList();

  @Nullable
  CrystalTypeReference getTypeReference();

}
