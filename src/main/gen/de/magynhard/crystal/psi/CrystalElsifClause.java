// This is a generated file. Not intended for manual editing.
package de.magynhard.crystal.psi;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.psi.PsiElement;

public interface CrystalElsifClause extends PsiElement {

  @NotNull
  CrystalCondition getCondition();

  @Nullable
  CrystalHeredocBodies getHeredocBodies();

  @NotNull
  CrystalStatementList getStatementList();

}
