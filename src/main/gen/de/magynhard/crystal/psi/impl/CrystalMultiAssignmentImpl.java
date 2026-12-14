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

public class CrystalMultiAssignmentImpl extends ASTWrapperPsiElement implements CrystalMultiAssignment {

  public CrystalMultiAssignmentImpl(@NotNull ASTNode node) {
    super(node);
  }

  public void accept(@NotNull CrystalVisitor visitor) {
    visitor.visitMultiAssignment(this);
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
  public CrystalHeredocBodies getHeredocBodies() {
    return PsiTreeUtil.getChildOfType(this, CrystalHeredocBodies.class);
  }

  @Override
  @NotNull
  public List<CrystalMultiAssignTarget> getMultiAssignTargetList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalMultiAssignTarget.class);
  }

  @Override
  @NotNull
  public List<CrystalNestedAssignment> getNestedAssignmentList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalNestedAssignment.class);
  }

  @Override
  @NotNull
  public List<CrystalNestedIndexedAssignment> getNestedIndexedAssignmentList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalNestedIndexedAssignment.class);
  }

  @Override
  @Nullable
  public CrystalPostfixModifier getPostfixModifier() {
    return PsiTreeUtil.getChildOfType(this, CrystalPostfixModifier.class);
  }

}
