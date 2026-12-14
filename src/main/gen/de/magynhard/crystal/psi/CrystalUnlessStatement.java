// This is a generated file. Not intended for manual editing.
package de.magynhard.crystal.psi;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.psi.PsiElement;

public interface CrystalUnlessStatement extends PsiElement {

  @Nullable
  CrystalCondition getCondition();

  @Nullable
  CrystalElseClause getElseClause();

  @Nullable
  CrystalHeredocBodies getHeredocBodies();

  @Nullable
  CrystalStatementList getStatementList();

}
