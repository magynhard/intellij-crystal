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

public class CrystalArgumentListImpl extends ASTWrapperPsiElement implements CrystalArgumentList {

  public CrystalArgumentListImpl(@NotNull ASTNode node) {
    super(node);
  }

  public void accept(@NotNull CrystalVisitor visitor) {
    visitor.visitArgumentList(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof CrystalVisitor) accept((CrystalVisitor)visitor);
    else super.accept(visitor);
  }

  @Override
  @NotNull
  public List<CrystalArgument> getArgumentList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalArgument.class);
  }

  @Override
  @NotNull
  public List<CrystalHeredocBodies> getHeredocBodiesList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalHeredocBodies.class);
  }

  @Override
  @NotNull
  public List<CrystalMacroControl> getMacroControlList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalMacroControl.class);
  }

  @Override
  @NotNull
  public List<CrystalMacroIfEnvelope> getMacroIfEnvelopeList() {
    return PsiTreeUtil.getChildrenOfTypeAsList(this, CrystalMacroIfEnvelope.class);
  }

}
