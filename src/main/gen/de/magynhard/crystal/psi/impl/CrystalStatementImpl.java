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

public class CrystalStatementImpl extends ASTWrapperPsiElement implements CrystalStatement {

  public CrystalStatementImpl(@NotNull ASTNode node) {
    super(node);
  }

  public void accept(@NotNull CrystalVisitor visitor) {
    visitor.visitStatement(this);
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
  public CrystalBeginStatement getBeginStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalBeginStatement.class);
  }

  @Override
  @Nullable
  public CrystalBreakStatement getBreakStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalBreakStatement.class);
  }

  @Override
  @Nullable
  public CrystalConstantAssignment getConstantAssignment() {
    return PsiTreeUtil.getChildOfType(this, CrystalConstantAssignment.class);
  }

  @Override
  @Nullable
  public CrystalExpression getExpression() {
    return PsiTreeUtil.getChildOfType(this, CrystalExpression.class);
  }

  @Override
  @Nullable
  public CrystalExpressionStatement getExpressionStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalExpressionStatement.class);
  }

  @Override
  @Nullable
  public CrystalExtendStatement getExtendStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalExtendStatement.class);
  }

  @Override
  @Nullable
  public CrystalForStatement getForStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalForStatement.class);
  }

  @Override
  @Nullable
  public CrystalIfStatement getIfStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalIfStatement.class);
  }

  @Override
  @Nullable
  public CrystalIncludeStatement getIncludeStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalIncludeStatement.class);
  }

  @Override
  @Nullable
  public CrystalIndexedAssignment getIndexedAssignment() {
    return PsiTreeUtil.getChildOfType(this, CrystalIndexedAssignment.class);
  }

  @Override
  @Nullable
  public CrystalMacroControl getMacroControl() {
    return PsiTreeUtil.getChildOfType(this, CrystalMacroControl.class);
  }

  @Override
  @Nullable
  public CrystalMacroControlEscaped getMacroControlEscaped() {
    return PsiTreeUtil.getChildOfType(this, CrystalMacroControlEscaped.class);
  }

  @Override
  @Nullable
  public CrystalMacroInterpolationEscaped getMacroInterpolationEscaped() {
    return PsiTreeUtil.getChildOfType(this, CrystalMacroInterpolationEscaped.class);
  }

  @Override
  @Nullable
  public CrystalMultiAssignment getMultiAssignment() {
    return PsiTreeUtil.getChildOfType(this, CrystalMultiAssignment.class);
  }

  @Override
  @Nullable
  public CrystalNextStatement getNextStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalNextStatement.class);
  }

  @Override
  @Nullable
  public CrystalPostfixModifier getPostfixModifier() {
    return PsiTreeUtil.getChildOfType(this, CrystalPostfixModifier.class);
  }

  @Override
  @Nullable
  public CrystalPropertyDeclaration getPropertyDeclaration() {
    return PsiTreeUtil.getChildOfType(this, CrystalPropertyDeclaration.class);
  }

  @Override
  @Nullable
  public CrystalReturnStatement getReturnStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalReturnStatement.class);
  }

  @Override
  @Nullable
  public CrystalSelectStatement getSelectStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalSelectStatement.class);
  }

  @Override
  @Nullable
  public CrystalUnlessStatement getUnlessStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalUnlessStatement.class);
  }

  @Override
  @Nullable
  public CrystalUntilStatement getUntilStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalUntilStatement.class);
  }

  @Override
  @Nullable
  public CrystalWhileStatement getWhileStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalWhileStatement.class);
  }

  @Override
  @Nullable
  public CrystalWithYieldStatement getWithYieldStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalWithYieldStatement.class);
  }

  @Override
  @Nullable
  public CrystalYieldStatement getYieldStatement() {
    return PsiTreeUtil.getChildOfType(this, CrystalYieldStatement.class);
  }

}
