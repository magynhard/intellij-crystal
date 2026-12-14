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

public class CrystalIndexedAssignmentImpl extends ASTWrapperPsiElement implements CrystalIndexedAssignment {

  public CrystalIndexedAssignmentImpl(@NotNull ASTNode node) {
    super(node);
  }

  public void accept(@NotNull CrystalVisitor visitor) {
    visitor.visitIndexedAssignment(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof CrystalVisitor) accept((CrystalVisitor)visitor);
    else super.accept(visitor);
  }

  @Override
  @NotNull
  public List<CrystalArgumentList> getArgumentListList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalArgumentList.class);
  }

  @Override
  @NotNull
  public List<CrystalAssignment> getAssignmentList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalAssignment.class);
  }

  @Override
  @Nullable
  public CrystalClassVarAccess getClassVarAccess() {
    return PsiTreeUtil.getChildOfType(this, CrystalClassVarAccess.class);
  }

  @Override
  @NotNull
  public List<CrystalDotCallAccess> getDotCallAccessList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalDotCallAccess.class);
  }

  @Override
  @Nullable
  public CrystalExpression getExpression() {
    return PsiTreeUtil.getChildOfType(this, CrystalExpression.class);
  }

  @Override
  @Nullable
  public CrystalGroupedExpression getGroupedExpression() {
    return PsiTreeUtil.getChildOfType(this, CrystalGroupedExpression.class);
  }

  @Override
  @Nullable
  public CrystalHeredocBodies getHeredocBodies() {
    return PsiTreeUtil.getChildOfType(this, CrystalHeredocBodies.class);
  }

  @Override
  @Nullable
  public CrystalIndexedAssignment getIndexedAssignment() {
    return PsiTreeUtil.getChildOfType(this, CrystalIndexedAssignment.class);
  }

  @Override
  @Nullable
  public CrystalInstanceVarAccess getInstanceVarAccess() {
    return PsiTreeUtil.getChildOfType(this, CrystalInstanceVarAccess.class);
  }

  @Override
  @Nullable
  public CrystalMacroFreshVariable getMacroFreshVariable() {
    return PsiTreeUtil.getChildOfType(this, CrystalMacroFreshVariable.class);
  }

  @Override
  @Nullable
  public CrystalNestedAssignment getNestedAssignment() {
    return PsiTreeUtil.getChildOfType(this, CrystalNestedAssignment.class);
  }

  @Override
  @Nullable
  public CrystalPostfixModifier getPostfixModifier() {
    return PsiTreeUtil.getChildOfType(this, CrystalPostfixModifier.class);
  }

}
