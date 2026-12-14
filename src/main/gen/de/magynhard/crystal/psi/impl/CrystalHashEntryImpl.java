// This is a generated file. Not intended for manual editing.
package de.magynhard.crystal.psi.impl;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.util.PsiTreeUtil;
import static de.magynhard.crystal.psi.CrystalTypes.*;
import com.intellij.extapi.psi.ASTWrapperPsiElement;
import de.magynhard.crystal.psi.*;

public class CrystalHashEntryImpl extends ASTWrapperPsiElement implements CrystalHashEntry {

  public CrystalHashEntryImpl(@NotNull ASTNode node) {
    super(node);
  }

  public void accept(@NotNull CrystalVisitor visitor) {
    visitor.visitHashEntry(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof CrystalVisitor) accept((CrystalVisitor)visitor);
    else super.accept(visitor);
  }

  @Override
  @NotNull
  public List<CrystalExpression> getExpressionList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalExpression.class);
  }

  @Override
  @Nullable
  public CrystalNestedAssignment getNestedAssignment() {
    return PsiTreeUtil.getChildOfType(this, CrystalNestedAssignment.class);
  }

  @Override
  @Nullable
  public CrystalNestedIndexedAssignment getNestedIndexedAssignment() {
    return PsiTreeUtil.getChildOfType(this, CrystalNestedIndexedAssignment.class);
  }

  @Override
  @Nullable
  public CrystalPropertyDeclaration getPropertyDeclaration() {
    return PsiTreeUtil.getChildOfType(this, CrystalPropertyDeclaration.class);
  }

}
