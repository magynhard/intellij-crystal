// This is a generated file. Not intended for manual editing.
package de.magynhard.crystal.psi.impl;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.util.PsiTreeUtil;
import static de.magynhard.crystal.psi.CrystalTypes.*;
import de.magynhard.crystal.psi.*;

public class CrystalArgumentImpl extends CrystalAccessorArgumentMixin implements CrystalArgument {

  public CrystalArgumentImpl(ASTNode node) {
    super(node);
  }

  public void accept(@NotNull CrystalVisitor visitor) {
    visitor.visitArgument(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof CrystalVisitor) accept((CrystalVisitor)visitor);
    else super.accept(visitor);
  }

  @Override
  @Nullable
  public CrystalAssignment getAssignment() {
    return PsiTreeUtil.getChildOfType(this, CrystalAssignment.class);
  }

  @Override
  @Nullable
  public CrystalExpression getExpression() {
    return PsiTreeUtil.getChildOfType(this, CrystalExpression.class);
  }

  @Override
  @Nullable
  public CrystalIfStatement getIfStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalIfStatement.class);
  }

  @Override
  @Nullable
  public CrystalMacroInterpolation getMacroInterpolation() {
    return PsiTreeUtil.getChildOfType(this, CrystalMacroInterpolation.class);
  }

  @Override
  @NotNull
  public List<CrystalTypeArguments> getTypeArgumentsList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalTypeArguments.class);
  }

  @Override
  @Nullable
  public CrystalTypePath getTypePath() {
    return PsiTreeUtil.getChildOfType(this, CrystalTypePath.class);
  }

  @Override
  @Nullable
  public CrystalTypeReference getTypeReference() {
    return PsiTreeUtil.getChildOfType(this, CrystalTypeReference.class);
  }

  @Override
  @Nullable
  public CrystalUnlessStatement getUnlessStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalUnlessStatement.class);
  }

}
