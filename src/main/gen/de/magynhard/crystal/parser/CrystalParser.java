// This is a generated file. Not intended for manual editing.
package de.magynhard.crystal.parser;

import com.intellij.lang.PsiBuilder;
import com.intellij.lang.PsiBuilder.Marker;
import static de.magynhard.crystal.psi.CrystalTypes.*;
import static com.intellij.lang.parser.GeneratedParserUtilBase.*;
import com.intellij.psi.tree.IElementType;
import com.intellij.lang.ASTNode;
import com.intellij.psi.tree.TokenSet;
import com.intellij.lang.PsiParser;
import com.intellij.lang.LightPsiParser;
import static de.magynhard.crystal.parser.CrystalParserPredicates.*;

@SuppressWarnings({"SimplifiableIfStatement", "UnusedAssignment"})
public class CrystalParser implements PsiParser, LightPsiParser {

  public ASTNode parse(IElementType root_, PsiBuilder builder_) {
    parseLight(root_, builder_);
    return builder_.getTreeBuilt();
  }

  public void parseLight(IElementType root_, PsiBuilder builder_) {
    boolean result_;
    builder_ = adapt_builder_(root_, builder_, this, null);
    Marker marker_ = enter_section_(builder_, 0, _COLLAPSE_, null);
    result_ = parse_root_(root_, builder_);
    exit_section_(builder_, 0, marker_, root_, result_, true, TRUE_CONDITION);
  }

  protected boolean parse_root_(IElementType root_, PsiBuilder builder_) {
    return parse_root_(root_, builder_, 0);
  }

  static boolean parse_root_(IElementType root_, PsiBuilder builder_, int level_) {
    return crystalFile(builder_, level_ + 1);
  }

  /* ********************************************************** */
  // NEWLINE*
  static boolean NLS(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "NLS")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!consumeToken(builder_, NEWLINE)) break;
      if (!empty_element_parsed_guard_(builder_, "NLS", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // nested_indexed_assignment | nested_assignment | expression
  static boolean abrupt_value(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "abrupt_value")) return false;
    boolean result_;
    result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // abrupt_value (COMMA NLS abrupt_value)*
  static boolean abrupt_value_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "abrupt_value_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = abrupt_value(builder_, level_ + 1);
    result_ = result_ && abrupt_value_list_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA NLS abrupt_value)*
  private static boolean abrupt_value_list_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "abrupt_value_list_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!abrupt_value_list_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "abrupt_value_list_1", pos_)) break;
    }
    return true;
  }

  // COMMA NLS abrupt_value
  private static boolean abrupt_value_list_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "abrupt_value_list_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && abrupt_value(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // &DOUBLE_COLON expression
  static boolean absolute_namespace_bare_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "absolute_namespace_bare_expression")) return false;
    if (!nextTokenIs(builder_, DOUBLE_COLON)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = absolute_namespace_bare_expression_0(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &DOUBLE_COLON
  private static boolean absolute_namespace_bare_expression_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "absolute_namespace_bare_expression_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = consumeToken(builder_, DOUBLE_COLON);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // multiplicative_expression ((PLUS | MINUS | WRAP_PLUS | WRAP_MINUS) NLS multiplicative_expression)*
  static boolean additive_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "additive_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = multiplicative_expression(builder_, level_ + 1);
    result_ = result_ && additive_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ((PLUS | MINUS | WRAP_PLUS | WRAP_MINUS) NLS multiplicative_expression)*
  private static boolean additive_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "additive_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!additive_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "additive_expression_1", pos_)) break;
    }
    return true;
  }

  // (PLUS | MINUS | WRAP_PLUS | WRAP_MINUS) NLS multiplicative_expression
  private static boolean additive_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "additive_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = additive_expression_1_0_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && multiplicative_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // PLUS | MINUS | WRAP_PLUS | WRAP_MINUS
  private static boolean additive_expression_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "additive_expression_1_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, PLUS);
    if (!result_) result_ = consumeToken(builder_, MINUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_PLUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_MINUS);
    return result_;
  }

  /* ********************************************************** */
  // ALIAS type_name ASSIGN type_reference
  public static boolean alias_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "alias_definition")) return false;
    if (!nextTokenIs(builder_, ALIAS)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, ALIAS_DEFINITION, null);
    result_ = consumeToken(builder_, ALIAS);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, type_name(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, consumeToken(builder_, ASSIGN)) && result_;
    result_ = pinned_ && type_reference(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // ALIGNOF LPAREN NLS type_reference NLS RPAREN
  public static boolean alignof_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "alignof_expression")) return false;
    if (!nextTokenIs(builder_, ALIGNOF)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, ALIGNOF_EXPRESSION, null);
    result_ = consumeTokens(builder_, 1, ALIGNOF, LPAREN);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, type_reference(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, RPAREN) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // shift_expression (AMPERSAND NLS shift_expression)*
  static boolean and_bitwise_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "and_bitwise_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = shift_expression(builder_, level_ + 1);
    result_ = result_ && and_bitwise_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (AMPERSAND NLS shift_expression)*
  private static boolean and_bitwise_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "and_bitwise_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!and_bitwise_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "and_bitwise_expression_1", pos_)) break;
    }
    return true;
  }

  // AMPERSAND NLS shift_expression
  private static boolean and_bitwise_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "and_bitwise_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, AMPERSAND);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && shift_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // comparison_expression (AND_AND macro_argument_trivia comparison_expression)*
  static boolean and_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "and_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = comparison_expression(builder_, level_ + 1);
    result_ = result_ && and_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (AND_AND macro_argument_trivia comparison_expression)*
  private static boolean and_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "and_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!and_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "and_expression_1", pos_)) break;
    }
    return true;
  }

  // AND_AND macro_argument_trivia comparison_expression
  private static boolean and_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "and_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, AND_AND);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && comparison_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // ANNOTATION type_name (NEWLINE | SEMICOLON)* END
  public static boolean annotation_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "annotation_definition")) return false;
    if (!nextTokenIs(builder_, ANNOTATION)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, ANNOTATION_DEFINITION, null);
    result_ = consumeToken(builder_, ANNOTATION);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, type_name(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, annotation_definition_2(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // (NEWLINE | SEMICOLON)*
  private static boolean annotation_definition_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "annotation_definition_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!annotation_definition_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "annotation_definition_2", pos_)) break;
    }
    return true;
  }

  // NEWLINE | SEMICOLON
  private static boolean annotation_definition_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "annotation_definition_2_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    return result_;
  }

  /* ********************************************************** */
  // AT LBRACKET type_path [LPAREN NLS argument_list NLS RPAREN] RBRACKET
  public static boolean annotation_usage(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "annotation_usage")) return false;
    if (!nextTokenIs(builder_, AT)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, AT, LBRACKET);
    result_ = result_ && type_path(builder_, level_ + 1);
    result_ = result_ && annotation_usage_3(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    exit_section_(builder_, marker_, ANNOTATION_USAGE, result_);
    return result_;
  }

  // [LPAREN NLS argument_list NLS RPAREN]
  private static boolean annotation_usage_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "annotation_usage_3")) return false;
    annotation_usage_3_0(builder_, level_ + 1);
    return true;
  }

  // LPAREN NLS argument_list NLS RPAREN
  private static boolean annotation_usage_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "annotation_usage_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && argument_list(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // STAR expression
  //            | DOUBLE_STAR expression
  //            | AMPERSAND expression
  //            | out_argument
  //            | named_type_argument
  //            | named_argument
  //            | starred_type_expression
  //            | proc_type_argument
  //            | assignment_argument
  //            | expression
  //            | ARROW type_union
  public static boolean argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, ARGUMENT, "<argument>");
    result_ = argument_0(builder_, level_ + 1);
    if (!result_) result_ = argument_1(builder_, level_ + 1);
    if (!result_) result_ = argument_2(builder_, level_ + 1);
    if (!result_) result_ = out_argument(builder_, level_ + 1);
    if (!result_) result_ = named_type_argument(builder_, level_ + 1);
    if (!result_) result_ = named_argument(builder_, level_ + 1);
    if (!result_) result_ = starred_type_expression(builder_, level_ + 1);
    if (!result_) result_ = proc_type_argument(builder_, level_ + 1);
    if (!result_) result_ = assignment_argument(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    if (!result_) result_ = argument_10(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // STAR expression
  private static boolean argument_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, STAR);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOUBLE_STAR expression
  private static boolean argument_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOUBLE_STAR);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // AMPERSAND expression
  private static boolean argument_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, AMPERSAND);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ARROW type_union
  private static boolean argument_10(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_10")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ARROW);
    result_ = result_ && type_union(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // call_argument (macro_argument_trivia COMMA [macro_argument_trivia interleaved_heredoc_bodies] call_argument | NEWLINE+ macro_argument_trivia &MACRO_INTERPOLATION_BEGIN call_argument)* [macro_argument_trivia COMMA] macro_argument_trivia
  //                 | macro_only_argument_list
  public static boolean argument_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, ARGUMENT_LIST, "<argument list>");
    result_ = argument_list_0(builder_, level_ + 1);
    if (!result_) result_ = macro_only_argument_list(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // call_argument (macro_argument_trivia COMMA [macro_argument_trivia interleaved_heredoc_bodies] call_argument | NEWLINE+ macro_argument_trivia &MACRO_INTERPOLATION_BEGIN call_argument)* [macro_argument_trivia COMMA] macro_argument_trivia
  private static boolean argument_list_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = call_argument(builder_, level_ + 1);
    result_ = result_ && argument_list_0_1(builder_, level_ + 1);
    result_ = result_ && argument_list_0_2(builder_, level_ + 1);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (macro_argument_trivia COMMA [macro_argument_trivia interleaved_heredoc_bodies] call_argument | NEWLINE+ macro_argument_trivia &MACRO_INTERPOLATION_BEGIN call_argument)*
  private static boolean argument_list_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list_0_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!argument_list_0_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "argument_list_0_1", pos_)) break;
    }
    return true;
  }

  // macro_argument_trivia COMMA [macro_argument_trivia interleaved_heredoc_bodies] call_argument | NEWLINE+ macro_argument_trivia &MACRO_INTERPOLATION_BEGIN call_argument
  private static boolean argument_list_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = argument_list_0_1_0_0(builder_, level_ + 1);
    if (!result_) result_ = argument_list_0_1_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_argument_trivia COMMA [macro_argument_trivia interleaved_heredoc_bodies] call_argument
  private static boolean argument_list_0_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list_0_1_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && argument_list_0_1_0_0_2(builder_, level_ + 1);
    result_ = result_ && call_argument(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [macro_argument_trivia interleaved_heredoc_bodies]
  private static boolean argument_list_0_1_0_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list_0_1_0_0_2")) return false;
    argument_list_0_1_0_0_2_0(builder_, level_ + 1);
    return true;
  }

  // macro_argument_trivia interleaved_heredoc_bodies
  private static boolean argument_list_0_1_0_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list_0_1_0_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && interleaved_heredoc_bodies(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NEWLINE+ macro_argument_trivia &MACRO_INTERPOLATION_BEGIN call_argument
  private static boolean argument_list_0_1_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list_0_1_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = argument_list_0_1_0_1_0(builder_, level_ + 1);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && argument_list_0_1_0_1_2(builder_, level_ + 1);
    result_ = result_ && call_argument(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NEWLINE+
  private static boolean argument_list_0_1_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list_0_1_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEWLINE);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!consumeToken(builder_, NEWLINE)) break;
      if (!empty_element_parsed_guard_(builder_, "argument_list_0_1_0_1_0", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &MACRO_INTERPOLATION_BEGIN
  private static boolean argument_list_0_1_0_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list_0_1_0_1_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = consumeToken(builder_, MACRO_INTERPOLATION_BEGIN);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [macro_argument_trivia COMMA]
  private static boolean argument_list_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list_0_2")) return false;
    argument_list_0_2_0(builder_, level_ + 1);
    return true;
  }

  // macro_argument_trivia COMMA
  private static boolean argument_list_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "argument_list_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // array_type_declaration | expression
  static boolean array_element(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_element")) return false;
    boolean result_;
    result_ = array_type_declaration(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // macro_argument_trivia array_element (macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] array_element)* [COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia]]
  public static boolean array_element_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_element_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, EXPRESSION_LIST, "<array element list>");
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && array_element(builder_, level_ + 1);
    result_ = result_ && array_element_list_2(builder_, level_ + 1);
    result_ = result_ && array_element_list_3(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] array_element)*
  private static boolean array_element_list_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_element_list_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!array_element_list_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "array_element_list_2", pos_)) break;
    }
    return true;
  }

  // macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] array_element
  private static boolean array_element_list_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_element_list_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && array_element_list_2_0_3(builder_, level_ + 1);
    result_ = result_ && array_element(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [interleaved_heredoc_bodies macro_argument_trivia]
  private static boolean array_element_list_2_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_element_list_2_0_3")) return false;
    array_element_list_2_0_3_0(builder_, level_ + 1);
    return true;
  }

  // interleaved_heredoc_bodies macro_argument_trivia
  private static boolean array_element_list_2_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_element_list_2_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = interleaved_heredoc_bodies(builder_, level_ + 1);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia]]
  private static boolean array_element_list_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_element_list_3")) return false;
    array_element_list_3_0(builder_, level_ + 1);
    return true;
  }

  // COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia]
  private static boolean array_element_list_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_element_list_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && array_element_list_3_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [interleaved_heredoc_bodies macro_argument_trivia]
  private static boolean array_element_list_3_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_element_list_3_0_2")) return false;
    array_element_list_3_0_2_0(builder_, level_ + 1);
    return true;
  }

  // interleaved_heredoc_bodies macro_argument_trivia
  private static boolean array_element_list_3_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_element_list_3_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = interleaved_heredoc_bodies(builder_, level_ + 1);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // LBRACKET NLS [interleaved_heredoc_bodies NLS] [array_element_list] [interleaved_heredoc_bodies] NLS RBRACKET [OF type_reference]
  public static boolean array_literal(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_literal")) return false;
    if (!nextTokenIs(builder_, LBRACKET)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACKET);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && array_literal_2(builder_, level_ + 1);
    result_ = result_ && array_literal_3(builder_, level_ + 1);
    result_ = result_ && array_literal_4(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    result_ = result_ && array_literal_7(builder_, level_ + 1);
    exit_section_(builder_, marker_, ARRAY_LITERAL, result_);
    return result_;
  }

  // [interleaved_heredoc_bodies NLS]
  private static boolean array_literal_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_literal_2")) return false;
    array_literal_2_0(builder_, level_ + 1);
    return true;
  }

  // interleaved_heredoc_bodies NLS
  private static boolean array_literal_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_literal_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = interleaved_heredoc_bodies(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [array_element_list]
  private static boolean array_literal_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_literal_3")) return false;
    array_element_list(builder_, level_ + 1);
    return true;
  }

  // [interleaved_heredoc_bodies]
  private static boolean array_literal_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_literal_4")) return false;
    interleaved_heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  // [OF type_reference]
  private static boolean array_literal_7(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_literal_7")) return false;
    array_literal_7_0(builder_, level_ + 1);
    return true;
  }

  // OF type_reference
  private static boolean array_literal_7_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_literal_7_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, OF);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // (instance_var_access | class_var_access | IDENTIFIER) COLON type_reference [ASSIGN expression]
  public static boolean array_type_declaration(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_type_declaration")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, PROPERTY_DECLARATION, "<array type declaration>");
    result_ = array_type_declaration_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && array_type_declaration_3(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // instance_var_access | class_var_access | IDENTIFIER
  private static boolean array_type_declaration_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_type_declaration_0")) return false;
    boolean result_;
    result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    return result_;
  }

  // [ASSIGN expression]
  private static boolean array_type_declaration_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_type_declaration_3")) return false;
    array_type_declaration_3_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN expression
  private static boolean array_type_declaration_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "array_type_declaration_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // string_expression (NLS COMMA NLS string_expression)*
  static boolean asm_clobber_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_clobber_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = string_expression(builder_, level_ + 1);
    result_ = result_ && asm_clobber_list_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (NLS COMMA NLS string_expression)*
  private static boolean asm_clobber_list_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_clobber_list_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!asm_clobber_list_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "asm_clobber_list_1", pos_)) break;
    }
    return true;
  }

  // NLS COMMA NLS string_expression
  private static boolean asm_clobber_list_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_clobber_list_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && string_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // ASM LPAREN NLS string_expression NLS [asm_sections] NLS RPAREN
  public static boolean asm_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_expression")) return false;
    if (!nextTokenIs(builder_, ASM)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, ASM_EXPRESSION, null);
    result_ = consumeTokens(builder_, 1, ASM, LPAREN);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, string_expression(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, asm_expression_5(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, RPAREN) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [asm_sections]
  private static boolean asm_expression_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_expression_5")) return false;
    asm_sections(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // (string_expression | macro_interpolation) LPAREN expression RPAREN
  public static boolean asm_operand(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_operand")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, ASM_OPERAND, "<asm operand>");
    result_ = asm_operand_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, LPAREN);
    result_ = result_ && expression(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // string_expression | macro_interpolation
  private static boolean asm_operand_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_operand_0")) return false;
    boolean result_;
    result_ = string_expression(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // asm_operand (NLS COMMA NLS asm_operand)*
  static boolean asm_operand_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_operand_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = asm_operand(builder_, level_ + 1);
    result_ = result_ && asm_operand_list_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (NLS COMMA NLS asm_operand)*
  private static boolean asm_operand_list_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_operand_list_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!asm_operand_list_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "asm_operand_list_1", pos_)) break;
    }
    return true;
  }

  // NLS COMMA NLS asm_operand
  private static boolean asm_operand_list_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_operand_list_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_operand(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // string_expression (NLS COMMA NLS string_expression)*
  static boolean asm_option_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_option_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = string_expression(builder_, level_ + 1);
    result_ = result_ && asm_option_list_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (NLS COMMA NLS string_expression)*
  private static boolean asm_option_list_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_option_list_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!asm_option_list_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "asm_option_list_1", pos_)) break;
    }
    return true;
  }

  // NLS COMMA NLS string_expression
  private static boolean asm_option_list_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_option_list_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && string_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // DOUBLE_COLON NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]
  //                        | DOUBLE_COLON NLS [asm_operand_list] [NLS DOUBLE_COLON NLS [asm_option_list] | NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]]
  //                        | COLON NLS [asm_operand_list] NLS DOUBLE_COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]
  //                        | COLON NLS [asm_operand_list] [NLS COLON NLS [asm_operand_list] [NLS DOUBLE_COLON NLS [asm_option_list] | NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]]]
  static boolean asm_sections(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections")) return false;
    if (!nextTokenIs(builder_, "", COLON, DOUBLE_COLON)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = asm_sections_0(builder_, level_ + 1);
    if (!result_) result_ = asm_sections_1(builder_, level_ + 1);
    if (!result_) result_ = asm_sections_2(builder_, level_ + 1);
    if (!result_) result_ = asm_sections_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOUBLE_COLON NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]
  private static boolean asm_sections_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOUBLE_COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_0_4(builder_, level_ + 1);
    result_ = result_ && asm_sections_0_5(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_clobber_list]
  private static boolean asm_sections_0_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_0_4")) return false;
    asm_clobber_list(builder_, level_ + 1);
    return true;
  }

  // [NLS COLON NLS [asm_option_list]]
  private static boolean asm_sections_0_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_0_5")) return false;
    asm_sections_0_5_0(builder_, level_ + 1);
    return true;
  }

  // NLS COLON NLS [asm_option_list]
  private static boolean asm_sections_0_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_0_5_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_0_5_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_option_list]
  private static boolean asm_sections_0_5_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_0_5_0_3")) return false;
    asm_option_list(builder_, level_ + 1);
    return true;
  }

  // DOUBLE_COLON NLS [asm_operand_list] [NLS DOUBLE_COLON NLS [asm_option_list] | NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]]
  private static boolean asm_sections_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOUBLE_COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_1_2(builder_, level_ + 1);
    result_ = result_ && asm_sections_1_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_operand_list]
  private static boolean asm_sections_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_1_2")) return false;
    asm_operand_list(builder_, level_ + 1);
    return true;
  }

  // [NLS DOUBLE_COLON NLS [asm_option_list] | NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]]
  private static boolean asm_sections_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_1_3")) return false;
    asm_sections_1_3_0(builder_, level_ + 1);
    return true;
  }

  // NLS DOUBLE_COLON NLS [asm_option_list] | NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]
  private static boolean asm_sections_1_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_1_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = asm_sections_1_3_0_0(builder_, level_ + 1);
    if (!result_) result_ = asm_sections_1_3_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NLS DOUBLE_COLON NLS [asm_option_list]
  private static boolean asm_sections_1_3_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_1_3_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOUBLE_COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_1_3_0_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_option_list]
  private static boolean asm_sections_1_3_0_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_1_3_0_0_3")) return false;
    asm_option_list(builder_, level_ + 1);
    return true;
  }

  // NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]
  private static boolean asm_sections_1_3_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_1_3_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_1_3_0_1_3(builder_, level_ + 1);
    result_ = result_ && asm_sections_1_3_0_1_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_clobber_list]
  private static boolean asm_sections_1_3_0_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_1_3_0_1_3")) return false;
    asm_clobber_list(builder_, level_ + 1);
    return true;
  }

  // [NLS COLON NLS [asm_option_list]]
  private static boolean asm_sections_1_3_0_1_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_1_3_0_1_4")) return false;
    asm_sections_1_3_0_1_4_0(builder_, level_ + 1);
    return true;
  }

  // NLS COLON NLS [asm_option_list]
  private static boolean asm_sections_1_3_0_1_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_1_3_0_1_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_1_3_0_1_4_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_option_list]
  private static boolean asm_sections_1_3_0_1_4_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_1_3_0_1_4_0_3")) return false;
    asm_option_list(builder_, level_ + 1);
    return true;
  }

  // COLON NLS [asm_operand_list] NLS DOUBLE_COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]
  private static boolean asm_sections_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_2_2(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOUBLE_COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_2_6(builder_, level_ + 1);
    result_ = result_ && asm_sections_2_7(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_operand_list]
  private static boolean asm_sections_2_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_2_2")) return false;
    asm_operand_list(builder_, level_ + 1);
    return true;
  }

  // [asm_clobber_list]
  private static boolean asm_sections_2_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_2_6")) return false;
    asm_clobber_list(builder_, level_ + 1);
    return true;
  }

  // [NLS COLON NLS [asm_option_list]]
  private static boolean asm_sections_2_7(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_2_7")) return false;
    asm_sections_2_7_0(builder_, level_ + 1);
    return true;
  }

  // NLS COLON NLS [asm_option_list]
  private static boolean asm_sections_2_7_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_2_7_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_2_7_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_option_list]
  private static boolean asm_sections_2_7_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_2_7_0_3")) return false;
    asm_option_list(builder_, level_ + 1);
    return true;
  }

  // COLON NLS [asm_operand_list] [NLS COLON NLS [asm_operand_list] [NLS DOUBLE_COLON NLS [asm_option_list] | NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]]]
  private static boolean asm_sections_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_3_2(builder_, level_ + 1);
    result_ = result_ && asm_sections_3_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_operand_list]
  private static boolean asm_sections_3_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_2")) return false;
    asm_operand_list(builder_, level_ + 1);
    return true;
  }

  // [NLS COLON NLS [asm_operand_list] [NLS DOUBLE_COLON NLS [asm_option_list] | NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]]]
  private static boolean asm_sections_3_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3")) return false;
    asm_sections_3_3_0(builder_, level_ + 1);
    return true;
  }

  // NLS COLON NLS [asm_operand_list] [NLS DOUBLE_COLON NLS [asm_option_list] | NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]]
  private static boolean asm_sections_3_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_3_3_0_3(builder_, level_ + 1);
    result_ = result_ && asm_sections_3_3_0_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_operand_list]
  private static boolean asm_sections_3_3_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3_0_3")) return false;
    asm_operand_list(builder_, level_ + 1);
    return true;
  }

  // [NLS DOUBLE_COLON NLS [asm_option_list] | NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]]
  private static boolean asm_sections_3_3_0_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3_0_4")) return false;
    asm_sections_3_3_0_4_0(builder_, level_ + 1);
    return true;
  }

  // NLS DOUBLE_COLON NLS [asm_option_list] | NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]
  private static boolean asm_sections_3_3_0_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3_0_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = asm_sections_3_3_0_4_0_0(builder_, level_ + 1);
    if (!result_) result_ = asm_sections_3_3_0_4_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NLS DOUBLE_COLON NLS [asm_option_list]
  private static boolean asm_sections_3_3_0_4_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3_0_4_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOUBLE_COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_3_3_0_4_0_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_option_list]
  private static boolean asm_sections_3_3_0_4_0_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3_0_4_0_0_3")) return false;
    asm_option_list(builder_, level_ + 1);
    return true;
  }

  // NLS COLON NLS [asm_clobber_list] [NLS COLON NLS [asm_option_list]]
  private static boolean asm_sections_3_3_0_4_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3_0_4_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_3_3_0_4_0_1_3(builder_, level_ + 1);
    result_ = result_ && asm_sections_3_3_0_4_0_1_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_clobber_list]
  private static boolean asm_sections_3_3_0_4_0_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3_0_4_0_1_3")) return false;
    asm_clobber_list(builder_, level_ + 1);
    return true;
  }

  // [NLS COLON NLS [asm_option_list]]
  private static boolean asm_sections_3_3_0_4_0_1_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3_0_4_0_1_4")) return false;
    asm_sections_3_3_0_4_0_1_4_0(builder_, level_ + 1);
    return true;
  }

  // NLS COLON NLS [asm_option_list]
  private static boolean asm_sections_3_3_0_4_0_1_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3_0_4_0_1_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && asm_sections_3_3_0_4_0_1_4_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [asm_option_list]
  private static boolean asm_sections_3_3_0_4_0_1_4_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "asm_sections_3_3_0_4_0_1_4_0_3")) return false;
    asm_option_list(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // ASSIGN | PLUS_ASSIGN | MINUS_ASSIGN | STAR_ASSIGN | SLASH_ASSIGN
  //                      | PERCENT_ASSIGN | AMPERSAND_ASSIGN | PIPE_ASSIGN | CARET_ASSIGN
  //                      | DOUBLE_STAR_ASSIGN | DOUBLE_SLASH_ASSIGN | LSHIFT_ASSIGN | RSHIFT_ASSIGN
  //                      | OR_OR_ASSIGN | AND_AND_ASSIGN
  //                      | WRAP_PLUS_ASSIGN | WRAP_MINUS_ASSIGN | WRAP_STAR_ASSIGN | WRAP_DOUBLE_STAR_ASSIGN
  static boolean assign_op(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assign_op")) return false;
    boolean result_;
    result_ = consumeToken(builder_, ASSIGN);
    if (!result_) result_ = consumeToken(builder_, PLUS_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, MINUS_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, STAR_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, SLASH_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, PERCENT_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, AMPERSAND_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, PIPE_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, CARET_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_STAR_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_SLASH_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, LSHIFT_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, RSHIFT_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, OR_OR_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, AND_AND_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, WRAP_PLUS_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, WRAP_MINUS_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, WRAP_STAR_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, WRAP_DOUBLE_STAR_ASSIGN);
    return result_;
  }

  /* ********************************************************** */
  // variable assign_op NLS (assignment | nested_indexed_assignment | expression) [postfix_modifier] [heredoc_bodies]
  public static boolean assignment(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assignment")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, ASSIGNMENT, "<assignment>");
    result_ = variable(builder_, level_ + 1);
    result_ = result_ && assign_op(builder_, level_ + 1);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, assignment_3(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, assignment_4(builder_, level_ + 1)) && result_;
    result_ = pinned_ && assignment_5(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // assignment | nested_indexed_assignment | expression
  private static boolean assignment_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assignment_3")) return false;
    boolean result_;
    result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  // [postfix_modifier]
  private static boolean assignment_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assignment_4")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  // [heredoc_bodies]
  private static boolean assignment_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assignment_5")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // variable assign_op NLS (assignment | nested_indexed_assignment | expression)
  public static boolean assignment_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assignment_argument")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, ASSIGNMENT, "<assignment argument>");
    result_ = variable(builder_, level_ + 1);
    result_ = result_ && assign_op(builder_, level_ + 1);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && assignment_argument_3(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // assignment | nested_indexed_assignment | expression
  private static boolean assignment_argument_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assignment_argument_3")) return false;
    boolean result_;
    result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // SELF
  //                             | variable
  //                             | instance_var_access | class_var_access
  //                             | [DOUBLE_COLON] CONSTANT (DOUBLE_COLON CONSTANT)*
  static boolean assignment_target(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assignment_target")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, SELF);
    if (!result_) result_ = variable(builder_, level_ + 1);
    if (!result_) result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    if (!result_) result_ = assignment_target_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON] CONSTANT (DOUBLE_COLON CONSTANT)*
  private static boolean assignment_target_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assignment_target_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = assignment_target_4_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, CONSTANT);
    result_ = result_ && assignment_target_4_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean assignment_target_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assignment_target_4_0")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  // (DOUBLE_COLON CONSTANT)*
  private static boolean assignment_target_4_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assignment_target_4_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!assignment_target_4_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "assignment_target_4_2", pos_)) break;
    }
    return true;
  }

  // DOUBLE_COLON CONSTANT
  private static boolean assignment_target_4_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "assignment_target_4_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, DOUBLE_COLON, CONSTANT);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // NLS DOT BANG !LPAREN
  //                       | NLS DOT BANG LPAREN NLS RPAREN
  static boolean bang_suffix(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bang_suffix")) return false;
    if (!nextTokenIs(builder_, "", DOT, NEWLINE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bang_suffix_0(builder_, level_ + 1);
    if (!result_) result_ = bang_suffix_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NLS DOT BANG !LPAREN
  private static boolean bang_suffix_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bang_suffix_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeTokens(builder_, 0, DOT, BANG);
    result_ = result_ && bang_suffix_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !LPAREN
  private static boolean bang_suffix_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bang_suffix_0_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LPAREN);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // NLS DOT BANG LPAREN NLS RPAREN
  private static boolean bang_suffix_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bang_suffix_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeTokens(builder_, 0, DOT, BANG, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // bare_multiplicative_expression ((PLUS | MINUS | WRAP_PLUS | WRAP_MINUS) NLS bare_multiplicative_expression)*
  static boolean bare_additive_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_additive_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_multiplicative_expression(builder_, level_ + 1);
    result_ = result_ && bare_additive_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ((PLUS | MINUS | WRAP_PLUS | WRAP_MINUS) NLS bare_multiplicative_expression)*
  private static boolean bare_additive_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_additive_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_additive_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_additive_expression_1", pos_)) break;
    }
    return true;
  }

  // (PLUS | MINUS | WRAP_PLUS | WRAP_MINUS) NLS bare_multiplicative_expression
  private static boolean bare_additive_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_additive_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_additive_expression_1_0_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && bare_multiplicative_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // PLUS | MINUS | WRAP_PLUS | WRAP_MINUS
  private static boolean bare_additive_expression_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_additive_expression_1_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, PLUS);
    if (!result_) result_ = consumeToken(builder_, MINUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_PLUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_MINUS);
    return result_;
  }

  /* ********************************************************** */
  // bare_shift_expression (AMPERSAND NLS bare_shift_expression)*
  static boolean bare_and_bitwise_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_and_bitwise_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_shift_expression(builder_, level_ + 1);
    result_ = result_ && bare_and_bitwise_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (AMPERSAND NLS bare_shift_expression)*
  private static boolean bare_and_bitwise_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_and_bitwise_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_and_bitwise_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_and_bitwise_expression_1", pos_)) break;
    }
    return true;
  }

  // AMPERSAND NLS bare_shift_expression
  private static boolean bare_and_bitwise_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_and_bitwise_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, AMPERSAND);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && bare_shift_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // bare_comparison_expression (AND_AND NLS bare_comparison_expression)*
  static boolean bare_and_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_and_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_comparison_expression(builder_, level_ + 1);
    result_ = result_ && bare_and_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (AND_AND NLS bare_comparison_expression)*
  private static boolean bare_and_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_and_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_and_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_and_expression_1", pos_)) break;
    }
    return true;
  }

  // AND_AND NLS bare_comparison_expression
  private static boolean bare_and_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_and_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, AND_AND);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && bare_comparison_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // out_argument
  //                 | named_type_bare_argument
  //                 | named_bare_argument
  //                 | STAR bare_expression
  //                 | DOUBLE_STAR bare_expression
  //                 | &<<isBlockPassAllowed>> AMPERSAND bare_expression
  //                 | assignment
  //                 | bare_expression
  public static boolean bare_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, BARE_ARGUMENT, "<bare argument>");
    result_ = out_argument(builder_, level_ + 1);
    if (!result_) result_ = named_type_bare_argument(builder_, level_ + 1);
    if (!result_) result_ = named_bare_argument(builder_, level_ + 1);
    if (!result_) result_ = bare_argument_3(builder_, level_ + 1);
    if (!result_) result_ = bare_argument_4(builder_, level_ + 1);
    if (!result_) result_ = bare_argument_5(builder_, level_ + 1);
    if (!result_) result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = bare_expression(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // STAR bare_expression
  private static boolean bare_argument_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, STAR);
    result_ = result_ && bare_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOUBLE_STAR bare_expression
  private static boolean bare_argument_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOUBLE_STAR);
    result_ = result_ && bare_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isBlockPassAllowed>> AMPERSAND bare_expression
  private static boolean bare_argument_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_argument_5_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, AMPERSAND);
    result_ = result_ && bare_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isBlockPassAllowed>>
  private static boolean bare_argument_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_5_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isBlockPassAllowed(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // bare_block_pass_argument
  //                      | bare_non_block_argument (macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] bare_non_block_argument)* (macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] bare_block_pass_argument | [COMMA macro_argument_trivia]) macro_control*
  public static boolean bare_argument_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, BARE_ARGUMENT_LIST, "<bare argument list>");
    result_ = bare_block_pass_argument(builder_, level_ + 1);
    if (!result_) result_ = bare_argument_list_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // bare_non_block_argument (macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] bare_non_block_argument)* (macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] bare_block_pass_argument | [COMMA macro_argument_trivia]) macro_control*
  private static boolean bare_argument_list_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_non_block_argument(builder_, level_ + 1);
    result_ = result_ && bare_argument_list_1_1(builder_, level_ + 1);
    result_ = result_ && bare_argument_list_1_2(builder_, level_ + 1);
    result_ = result_ && bare_argument_list_1_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] bare_non_block_argument)*
  private static boolean bare_argument_list_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_argument_list_1_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_argument_list_1_1", pos_)) break;
    }
    return true;
  }

  // macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] bare_non_block_argument
  private static boolean bare_argument_list_1_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && bare_argument_list_1_1_0_3(builder_, level_ + 1);
    result_ = result_ && bare_non_block_argument(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [interleaved_heredoc_bodies macro_argument_trivia]
  private static boolean bare_argument_list_1_1_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1_1_0_3")) return false;
    bare_argument_list_1_1_0_3_0(builder_, level_ + 1);
    return true;
  }

  // interleaved_heredoc_bodies macro_argument_trivia
  private static boolean bare_argument_list_1_1_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1_1_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = interleaved_heredoc_bodies(builder_, level_ + 1);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] bare_block_pass_argument | [COMMA macro_argument_trivia]
  private static boolean bare_argument_list_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_argument_list_1_2_0(builder_, level_ + 1);
    if (!result_) result_ = bare_argument_list_1_2_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] bare_block_pass_argument
  private static boolean bare_argument_list_1_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && bare_argument_list_1_2_0_3(builder_, level_ + 1);
    result_ = result_ && bare_block_pass_argument(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [interleaved_heredoc_bodies macro_argument_trivia]
  private static boolean bare_argument_list_1_2_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1_2_0_3")) return false;
    bare_argument_list_1_2_0_3_0(builder_, level_ + 1);
    return true;
  }

  // interleaved_heredoc_bodies macro_argument_trivia
  private static boolean bare_argument_list_1_2_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1_2_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = interleaved_heredoc_bodies(builder_, level_ + 1);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COMMA macro_argument_trivia]
  private static boolean bare_argument_list_1_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1_2_1")) return false;
    bare_argument_list_1_2_1_0(builder_, level_ + 1);
    return true;
  }

  // COMMA macro_argument_trivia
  private static boolean bare_argument_list_1_2_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1_2_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_control*
  private static boolean bare_argument_list_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_argument_list_1_3")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_control(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_argument_list_1_3", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // &<<isBlockPassAllowed>> AMPERSAND bare_expression
  public static boolean bare_block_pass_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_block_pass_argument")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, BARE_ARGUMENT, "<bare block pass argument>");
    result_ = bare_block_pass_argument_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, AMPERSAND);
    result_ = result_ && bare_expression(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // &<<isBlockPassAllowed>>
  private static boolean bare_block_pass_argument_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_block_pass_argument_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isBlockPassAllowed(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // IDENTIFIER | CONSTANT | SELECT | IS_A | RESPONDS_TO | NIL_QUESTION | AS | AS_QUESTION | FOR
  static boolean bare_call_callee(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_call_callee")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = consumeToken(builder_, SELECT);
    if (!result_) result_ = consumeToken(builder_, IS_A);
    if (!result_) result_ = consumeToken(builder_, RESPONDS_TO);
    if (!result_) result_ = consumeToken(builder_, NIL_QUESTION);
    if (!result_) result_ = consumeToken(builder_, AS);
    if (!result_) result_ = consumeToken(builder_, AS_QUESTION);
    if (!result_) result_ = consumeToken(builder_, FOR);
    return result_;
  }

  /* ********************************************************** */
  // bare_range_expression bare_comparison_tail*
  static boolean bare_comparison_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_comparison_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_range_expression(builder_, level_ + 1);
    result_ = result_ && bare_comparison_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // bare_comparison_tail*
  private static boolean bare_comparison_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_comparison_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_comparison_tail(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_comparison_expression_1", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // (EQ | NEQ | LT | GT | LTE | GTE | SPACESHIP | CASE_EQ | MATCH_OP | BANG_TILDE) NLS bare_range_expression
  static boolean bare_comparison_tail(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_comparison_tail")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_);
    result_ = bare_comparison_tail_0(builder_, level_ + 1);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && bare_range_expression(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // EQ | NEQ | LT | GT | LTE | GTE | SPACESHIP | CASE_EQ | MATCH_OP | BANG_TILDE
  private static boolean bare_comparison_tail_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_comparison_tail_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, EQ);
    if (!result_) result_ = consumeToken(builder_, NEQ);
    if (!result_) result_ = consumeToken(builder_, LT);
    if (!result_) result_ = consumeToken(builder_, GT);
    if (!result_) result_ = consumeToken(builder_, LTE);
    if (!result_) result_ = consumeToken(builder_, GTE);
    if (!result_) result_ = consumeToken(builder_, SPACESHIP);
    if (!result_) result_ = consumeToken(builder_, CASE_EQ);
    if (!result_) result_ = consumeToken(builder_, MATCH_OP);
    if (!result_) result_ = consumeToken(builder_, BANG_TILDE);
    return result_;
  }

  /* ********************************************************** */
  // bare_or_expression [QUESTION NLS expression NLS COLON NLS expression | QUESTION [expression COLON expression]]
  static boolean bare_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_or_expression(builder_, level_ + 1);
    result_ = result_ && bare_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [QUESTION NLS expression NLS COLON NLS expression | QUESTION [expression COLON expression]]
  private static boolean bare_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_expression_1")) return false;
    bare_expression_1_0(builder_, level_ + 1);
    return true;
  }

  // QUESTION NLS expression NLS COLON NLS expression | QUESTION [expression COLON expression]
  private static boolean bare_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_expression_1_0_0(builder_, level_ + 1);
    if (!result_) result_ = bare_expression_1_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // QUESTION NLS expression NLS COLON NLS expression
  private static boolean bare_expression_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_expression_1_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, QUESTION);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // QUESTION [expression COLON expression]
  private static boolean bare_expression_1_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_expression_1_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, QUESTION);
    result_ = result_ && bare_expression_1_0_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [expression COLON expression]
  private static boolean bare_expression_1_0_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_expression_1_0_1_1")) return false;
    bare_expression_1_0_1_1_0(builder_, level_ + 1);
    return true;
  }

  // expression COLON expression
  private static boolean bare_expression_1_0_1_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_expression_1_0_1_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = expression(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // bare_call_callee !<<isTokenTightAfterPreviousToken>> loose_grouped_postfix_argument_list
  //                                | bare_call_callee call_args
  //                               // !isDotBareArgsBinaryOp refines the old !nested_call_lookahead
  //                               // with Crystal's unary whitespace rule: `shift -span.to_i,
  //                               // -span.nanoseconds` (time.cr) negates its first bare argument,
  //                               // while a spaced `+`/`-`/`*` still starts a binary expression.
  //                               | bare_call_callee !DOT !LBRACKET !<<isDotBareArgsBinaryOp>> !DOTDOT !DOTDOTDOT !<<isHeredocBodyOpener>> bare_argument_list
  //                               | bare_call_callee !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list
  //                               // Loose (whitespace-separated) bare array argument with
  //                               // no comma (`parse_args [\n ... \n]`); the tight `[`
  //                               // stays on the index postfix path.
  //                               | bare_call_callee !DOT !LBRACE !<<isDotBareArgsBinaryOp>> !DOTDOT !DOTDOTDOT !<<isTokenTightAfterPreviousToken>> !<<isHeredocBodyOpener>> bare_argument_list
  public static boolean bare_method_call_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, BARE_METHOD_CALL_EXPRESSION, "<bare method call expression>");
    result_ = bare_method_call_expression_0(builder_, level_ + 1);
    if (!result_) result_ = bare_method_call_expression_1(builder_, level_ + 1);
    if (!result_) result_ = bare_method_call_expression_2(builder_, level_ + 1);
    if (!result_) result_ = bare_method_call_expression_3(builder_, level_ + 1);
    if (!result_) result_ = bare_method_call_expression_4(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // bare_call_callee !<<isTokenTightAfterPreviousToken>> loose_grouped_postfix_argument_list
  private static boolean bare_method_call_expression_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_call_callee(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_0_1(builder_, level_ + 1);
    result_ = result_ && loose_grouped_postfix_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean bare_method_call_expression_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // bare_call_callee call_args
  private static boolean bare_method_call_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_call_callee(builder_, level_ + 1);
    result_ = result_ && call_args(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // bare_call_callee !DOT !LBRACKET !<<isDotBareArgsBinaryOp>> !DOTDOT !DOTDOTDOT !<<isHeredocBodyOpener>> bare_argument_list
  private static boolean bare_method_call_expression_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_call_callee(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_2_1(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_2_2(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_2_3(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_2_4(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_2_5(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_2_6(builder_, level_ + 1);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !DOT
  private static boolean bare_method_call_expression_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_2_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACKET
  private static boolean bare_method_call_expression_2_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_2_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACKET);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isDotBareArgsBinaryOp>>
  private static boolean bare_method_call_expression_2_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_2_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isDotBareArgsBinaryOp(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !DOTDOT
  private static boolean bare_method_call_expression_2_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_2_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOTDOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !DOTDOTDOT
  private static boolean bare_method_call_expression_2_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_2_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOTDOTDOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isHeredocBodyOpener>>
  private static boolean bare_method_call_expression_2_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_2_6")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isHeredocBodyOpener(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // bare_call_callee !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list
  private static boolean bare_method_call_expression_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_call_callee(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_3_1(builder_, level_ + 1);
    result_ = result_ && array_literal(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean bare_method_call_expression_3_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_3_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // bare_call_callee !DOT !LBRACE !<<isDotBareArgsBinaryOp>> !DOTDOT !DOTDOTDOT !<<isTokenTightAfterPreviousToken>> !<<isHeredocBodyOpener>> bare_argument_list
  private static boolean bare_method_call_expression_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_call_callee(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_4_1(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_4_2(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_4_3(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_4_4(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_4_5(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_4_6(builder_, level_ + 1);
    result_ = result_ && bare_method_call_expression_4_7(builder_, level_ + 1);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !DOT
  private static boolean bare_method_call_expression_4_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_4_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACE
  private static boolean bare_method_call_expression_4_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_4_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isDotBareArgsBinaryOp>>
  private static boolean bare_method_call_expression_4_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_4_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isDotBareArgsBinaryOp(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !DOTDOT
  private static boolean bare_method_call_expression_4_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_4_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOTDOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !DOTDOTDOT
  private static boolean bare_method_call_expression_4_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_4_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOTDOTDOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean bare_method_call_expression_4_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_4_6")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isHeredocBodyOpener>>
  private static boolean bare_method_call_expression_4_7(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_method_call_expression_4_7")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isHeredocBodyOpener(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // bare_power_expression ((STAR | SLASH | DOUBLE_SLASH | PERCENT | WRAP_STAR) NLS bare_power_expression)*
  static boolean bare_multiplicative_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_multiplicative_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_power_expression(builder_, level_ + 1);
    result_ = result_ && bare_multiplicative_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ((STAR | SLASH | DOUBLE_SLASH | PERCENT | WRAP_STAR) NLS bare_power_expression)*
  private static boolean bare_multiplicative_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_multiplicative_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_multiplicative_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_multiplicative_expression_1", pos_)) break;
    }
    return true;
  }

  // (STAR | SLASH | DOUBLE_SLASH | PERCENT | WRAP_STAR) NLS bare_power_expression
  private static boolean bare_multiplicative_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_multiplicative_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_multiplicative_expression_1_0_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && bare_power_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // STAR | SLASH | DOUBLE_SLASH | PERCENT | WRAP_STAR
  private static boolean bare_multiplicative_expression_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_multiplicative_expression_1_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, SLASH);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_SLASH);
    if (!result_) result_ = consumeToken(builder_, PERCENT);
    if (!result_) result_ = consumeToken(builder_, WRAP_STAR);
    return result_;
  }

  /* ********************************************************** */
  // !(&<<isBlockPassAllowed>> AMPERSAND) bare_argument
  static boolean bare_non_block_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_non_block_argument")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_non_block_argument_0(builder_, level_ + 1);
    result_ = result_ && bare_argument(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !(&<<isBlockPassAllowed>> AMPERSAND)
  private static boolean bare_non_block_argument_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_non_block_argument_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !bare_non_block_argument_0_0(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // &<<isBlockPassAllowed>> AMPERSAND
  private static boolean bare_non_block_argument_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_non_block_argument_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_non_block_argument_0_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, AMPERSAND);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isBlockPassAllowed>>
  private static boolean bare_non_block_argument_0_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_non_block_argument_0_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isBlockPassAllowed(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // bare_xor_expression (PIPE NLS bare_xor_expression)*
  static boolean bare_or_bitwise_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_or_bitwise_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_xor_expression(builder_, level_ + 1);
    result_ = result_ && bare_or_bitwise_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (PIPE NLS bare_xor_expression)*
  private static boolean bare_or_bitwise_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_or_bitwise_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_or_bitwise_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_or_bitwise_expression_1", pos_)) break;
    }
    return true;
  }

  // PIPE NLS bare_xor_expression
  private static boolean bare_or_bitwise_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_or_bitwise_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PIPE);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && bare_xor_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // bare_and_expression (OR_OR NLS bare_and_expression)*
  static boolean bare_or_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_or_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_and_expression(builder_, level_ + 1);
    result_ = result_ && bare_or_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (OR_OR NLS bare_and_expression)*
  private static boolean bare_or_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_or_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_or_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_or_expression_1", pos_)) break;
    }
    return true;
  }

  // OR_OR NLS bare_and_expression
  private static boolean bare_or_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_or_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, OR_OR);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && bare_and_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // bare_primary_expression bare_postfix_op*
  static boolean bare_postfix_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_primary_expression(builder_, level_ + 1);
    result_ = result_ && bare_postfix_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // bare_postfix_op*
  private static boolean bare_postfix_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_postfix_op(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_postfix_expression_1", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // NLS DOT (AS | AS_QUESTION | IS_A) (LPAREN type_reference RPAREN | !LPAREN type_reference)
  //                            | NLS bang_suffix
  //                            | NLS DOT LBRACKET argument_list RBRACKET [&<<isTokenTightAfterPreviousToken>> QUESTION]
  //                            // Brace blocks bind to the nearest call (`assert_prints
  //                            // JSON.build { |json| ... }, expected` keeps the block
  //                            // on `build` so the trailing arguments survive); this
  //                            // mirrors the `NLS dot_call_access [block]` postfix
  //                            // alternative. Only braces qualify: `do ... end`
  //                            // binds to the outermost command (`write_extra_newlines
  //                            // (a).b, c.d do ... end` keeps the block outside),
  //                            // and trailing arguments after a `do` block would be
  //                            // invalid Crystal anyway.
  //                            | NLS dot_call_access [brace_block]
  //                           | namespace_access
  //                           | bracket_call_access
  //                           | LBRACKET argument_list RBRACKET [&<<isTokenTightAfterPreviousToken>> QUESTION]
  //                           | call_args
  static boolean bare_postfix_op(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_postfix_op_0(builder_, level_ + 1);
    if (!result_) result_ = bare_postfix_op_1(builder_, level_ + 1);
    if (!result_) result_ = bare_postfix_op_2(builder_, level_ + 1);
    if (!result_) result_ = bare_postfix_op_3(builder_, level_ + 1);
    if (!result_) result_ = namespace_access(builder_, level_ + 1);
    if (!result_) result_ = bracket_call_access(builder_, level_ + 1);
    if (!result_) result_ = bare_postfix_op_6(builder_, level_ + 1);
    if (!result_) result_ = call_args(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NLS DOT (AS | AS_QUESTION | IS_A) (LPAREN type_reference RPAREN | !LPAREN type_reference)
  private static boolean bare_postfix_op_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOT);
    result_ = result_ && bare_postfix_op_0_2(builder_, level_ + 1);
    result_ = result_ && bare_postfix_op_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // AS | AS_QUESTION | IS_A
  private static boolean bare_postfix_op_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_0_2")) return false;
    boolean result_;
    result_ = consumeToken(builder_, AS);
    if (!result_) result_ = consumeToken(builder_, AS_QUESTION);
    if (!result_) result_ = consumeToken(builder_, IS_A);
    return result_;
  }

  // LPAREN type_reference RPAREN | !LPAREN type_reference
  private static boolean bare_postfix_op_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_0_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_postfix_op_0_3_0(builder_, level_ + 1);
    if (!result_) result_ = bare_postfix_op_0_3_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LPAREN type_reference RPAREN
  private static boolean bare_postfix_op_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !LPAREN type_reference
  private static boolean bare_postfix_op_0_3_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_0_3_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_postfix_op_0_3_1_0(builder_, level_ + 1);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !LPAREN
  private static boolean bare_postfix_op_0_3_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_0_3_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LPAREN);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // NLS bang_suffix
  private static boolean bare_postfix_op_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && bang_suffix(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NLS DOT LBRACKET argument_list RBRACKET [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean bare_postfix_op_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeTokens(builder_, 0, DOT, LBRACKET);
    result_ = result_ && argument_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    result_ = result_ && bare_postfix_op_2_5(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean bare_postfix_op_2_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_2_5")) return false;
    bare_postfix_op_2_5_0(builder_, level_ + 1);
    return true;
  }

  // &<<isTokenTightAfterPreviousToken>> QUESTION
  private static boolean bare_postfix_op_2_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_2_5_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_postfix_op_2_5_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, QUESTION);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean bare_postfix_op_2_5_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_2_5_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // NLS dot_call_access [brace_block]
  private static boolean bare_postfix_op_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && dot_call_access(builder_, level_ + 1);
    result_ = result_ && bare_postfix_op_3_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [brace_block]
  private static boolean bare_postfix_op_3_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_3_2")) return false;
    brace_block(builder_, level_ + 1);
    return true;
  }

  // LBRACKET argument_list RBRACKET [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean bare_postfix_op_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_6")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACKET);
    result_ = result_ && argument_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    result_ = result_ && bare_postfix_op_6_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean bare_postfix_op_6_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_6_3")) return false;
    bare_postfix_op_6_3_0(builder_, level_ + 1);
    return true;
  }

  // &<<isTokenTightAfterPreviousToken>> QUESTION
  private static boolean bare_postfix_op_6_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_6_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_postfix_op_6_3_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, QUESTION);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean bare_postfix_op_6_3_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_postfix_op_6_3_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // bare_unary_expression ((DOUBLE_STAR | WRAP_DOUBLE_STAR) NLS bare_unary_expression)*
  static boolean bare_power_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_power_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_unary_expression(builder_, level_ + 1);
    result_ = result_ && bare_power_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ((DOUBLE_STAR | WRAP_DOUBLE_STAR) NLS bare_unary_expression)*
  private static boolean bare_power_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_power_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_power_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_power_expression_1", pos_)) break;
    }
    return true;
  }

  // (DOUBLE_STAR | WRAP_DOUBLE_STAR) NLS bare_unary_expression
  private static boolean bare_power_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_power_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_power_expression_1_0_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && bare_unary_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOUBLE_STAR | WRAP_DOUBLE_STAR
  private static boolean bare_power_expression_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_power_expression_1_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, DOUBLE_STAR);
    if (!result_) result_ = consumeToken(builder_, WRAP_DOUBLE_STAR);
    return result_;
  }

  /* ********************************************************** */
  // grouped_expression
  //                                   | control_flow_expression
  //                                   | with_yield_statement
  //                                   | array_literal
  //                                   | hash_literal
  //                                   | typed_collection_literal
  //                                   | tuple_literal
  //                                   | proc_literal
  //                                   | require_statement
  //                                   | bare_method_call_expression
  //                                   // Absolute namespace path as a bare argument:
  //                                   // `expect_raises ::JSON::SerializableError, msg`
  //                                   // (serializable_spec.cr). Gated on a spaced `::`
  //                                   // after an identifier callee, so receiver-first
  //                                   // paths (`Outer :: Service`, `Qualified::Entry`)
  //                                   // keep their variable + postfix namespace shape
  //                                   // instead of becoming `callee(::Name)`.
  //                                   | &<<isSpacedAbsoluteNamespaceArgument>> namespace_access
  //                                   | implicit_object_call
  //                                   | macro_interpolation_call
  //                                   | literal
  //                                   | instance_var_access
  //                                   | class_var_access
  //                                   | variable_reference
  //                                   | macro_fresh_variable
  //                                   | typeof_expression
  //                                   | sizeof_expression
  //                                   | instance_sizeof_expression
  //                                   | alignof_expression
  //                                   | instance_alignof_expression
  //                                   | pointerof_expression
  //                                   | offsetof_expression
  //                                   | uninitialized_expression
  //                                   | asm_expression
  //                                   | macro_interpolation_call
  //                                   // After the interpolation-call form (PEG longest-match-first):
  //                                   // the bare `{{method.id}}` callee must keep binding its
  //                                   // arguments through macro_interpolation_call.
  //                                   | macro_content_expression
  //                                   | SELF
  static boolean bare_primary_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_primary_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = grouped_expression(builder_, level_ + 1);
    if (!result_) result_ = control_flow_expression(builder_, level_ + 1);
    if (!result_) result_ = with_yield_statement(builder_, level_ + 1);
    if (!result_) result_ = array_literal(builder_, level_ + 1);
    if (!result_) result_ = hash_literal(builder_, level_ + 1);
    if (!result_) result_ = typed_collection_literal(builder_, level_ + 1);
    if (!result_) result_ = tuple_literal(builder_, level_ + 1);
    if (!result_) result_ = proc_literal(builder_, level_ + 1);
    if (!result_) result_ = require_statement(builder_, level_ + 1);
    if (!result_) result_ = bare_method_call_expression(builder_, level_ + 1);
    if (!result_) result_ = bare_primary_expression_10(builder_, level_ + 1);
    if (!result_) result_ = implicit_object_call(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_call(builder_, level_ + 1);
    if (!result_) result_ = literal(builder_, level_ + 1);
    if (!result_) result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    if (!result_) result_ = variable_reference(builder_, level_ + 1);
    if (!result_) result_ = macro_fresh_variable(builder_, level_ + 1);
    if (!result_) result_ = typeof_expression(builder_, level_ + 1);
    if (!result_) result_ = sizeof_expression(builder_, level_ + 1);
    if (!result_) result_ = instance_sizeof_expression(builder_, level_ + 1);
    if (!result_) result_ = alignof_expression(builder_, level_ + 1);
    if (!result_) result_ = instance_alignof_expression(builder_, level_ + 1);
    if (!result_) result_ = pointerof_expression(builder_, level_ + 1);
    if (!result_) result_ = offsetof_expression(builder_, level_ + 1);
    if (!result_) result_ = uninitialized_expression(builder_, level_ + 1);
    if (!result_) result_ = asm_expression(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_call(builder_, level_ + 1);
    if (!result_) result_ = macro_content_expression(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, SELF);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isSpacedAbsoluteNamespaceArgument>> namespace_access
  private static boolean bare_primary_expression_10(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_primary_expression_10")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_primary_expression_10_0(builder_, level_ + 1);
    result_ = result_ && namespace_access(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isSpacedAbsoluteNamespaceArgument>>
  private static boolean bare_primary_expression_10_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_primary_expression_10_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isSpacedAbsoluteNamespaceArgument(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // (DOTDOT | DOTDOTDOT) [bare_or_bitwise_expression]
  //                                | bare_or_bitwise_expression [(DOTDOT | DOTDOTDOT) [bare_or_bitwise_expression]]
  static boolean bare_range_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_range_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_range_expression_0(builder_, level_ + 1);
    if (!result_) result_ = bare_range_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (DOTDOT | DOTDOTDOT) [bare_or_bitwise_expression]
  private static boolean bare_range_expression_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_range_expression_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_range_expression_0_0(builder_, level_ + 1);
    result_ = result_ && bare_range_expression_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOTDOT | DOTDOTDOT
  private static boolean bare_range_expression_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_range_expression_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, DOTDOT);
    if (!result_) result_ = consumeToken(builder_, DOTDOTDOT);
    return result_;
  }

  // [bare_or_bitwise_expression]
  private static boolean bare_range_expression_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_range_expression_0_1")) return false;
    bare_or_bitwise_expression(builder_, level_ + 1);
    return true;
  }

  // bare_or_bitwise_expression [(DOTDOT | DOTDOTDOT) [bare_or_bitwise_expression]]
  private static boolean bare_range_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_range_expression_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_or_bitwise_expression(builder_, level_ + 1);
    result_ = result_ && bare_range_expression_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [(DOTDOT | DOTDOTDOT) [bare_or_bitwise_expression]]
  private static boolean bare_range_expression_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_range_expression_1_1")) return false;
    bare_range_expression_1_1_0(builder_, level_ + 1);
    return true;
  }

  // (DOTDOT | DOTDOTDOT) [bare_or_bitwise_expression]
  private static boolean bare_range_expression_1_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_range_expression_1_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_range_expression_1_1_0_0(builder_, level_ + 1);
    result_ = result_ && bare_range_expression_1_1_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOTDOT | DOTDOTDOT
  private static boolean bare_range_expression_1_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_range_expression_1_1_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, DOTDOT);
    if (!result_) result_ = consumeToken(builder_, DOTDOTDOT);
    return result_;
  }

  // [bare_or_bitwise_expression]
  private static boolean bare_range_expression_1_1_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_range_expression_1_1_0_1")) return false;
    bare_or_bitwise_expression(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // bare_additive_expression ((LSHIFT | RSHIFT) NLS bare_additive_expression)*
  static boolean bare_shift_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_shift_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_additive_expression(builder_, level_ + 1);
    result_ = result_ && bare_shift_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ((LSHIFT | RSHIFT) NLS bare_additive_expression)*
  private static boolean bare_shift_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_shift_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_shift_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_shift_expression_1", pos_)) break;
    }
    return true;
  }

  // (LSHIFT | RSHIFT) NLS bare_additive_expression
  private static boolean bare_shift_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_shift_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_shift_expression_1_0_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && bare_additive_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LSHIFT | RSHIFT
  private static boolean bare_shift_expression_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_shift_expression_1_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, LSHIFT);
    if (!result_) result_ = consumeToken(builder_, RSHIFT);
    return result_;
  }

  /* ********************************************************** */
  // STAR &(COMMA | RPAREN | NEWLINE)
  static boolean bare_splat_separator(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_splat_separator")) return false;
    if (!nextTokenIs(builder_, STAR)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, STAR);
    result_ = result_ && bare_splat_separator_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &(COMMA | RPAREN | NEWLINE)
  private static boolean bare_splat_separator_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_splat_separator_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = bare_splat_separator_1_0(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // COMMA | RPAREN | NEWLINE
  private static boolean bare_splat_separator_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_splat_separator_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, COMMA);
    if (!result_) result_ = consumeToken(builder_, RPAREN);
    if (!result_) result_ = consumeToken(builder_, NEWLINE);
    return result_;
  }

  /* ********************************************************** */
  // (PLUS | MINUS | TILDE | STAR | BANG) bare_unary_expression
  //                                 | &<<isBlockPassAllowed>> AMPERSAND bare_unary_expression
  //                                 | &<<isWrapUnaryAllowed>> (WRAP_PLUS | WRAP_MINUS) bare_unary_expression
  //                                 | bare_postfix_expression
  static boolean bare_unary_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_unary_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_unary_expression_0(builder_, level_ + 1);
    if (!result_) result_ = bare_unary_expression_1(builder_, level_ + 1);
    if (!result_) result_ = bare_unary_expression_2(builder_, level_ + 1);
    if (!result_) result_ = bare_postfix_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (PLUS | MINUS | TILDE | STAR | BANG) bare_unary_expression
  private static boolean bare_unary_expression_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_unary_expression_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_unary_expression_0_0(builder_, level_ + 1);
    result_ = result_ && bare_unary_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // PLUS | MINUS | TILDE | STAR | BANG
  private static boolean bare_unary_expression_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_unary_expression_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, PLUS);
    if (!result_) result_ = consumeToken(builder_, MINUS);
    if (!result_) result_ = consumeToken(builder_, TILDE);
    if (!result_) result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, BANG);
    return result_;
  }

  // &<<isBlockPassAllowed>> AMPERSAND bare_unary_expression
  private static boolean bare_unary_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_unary_expression_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_unary_expression_1_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, AMPERSAND);
    result_ = result_ && bare_unary_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isBlockPassAllowed>>
  private static boolean bare_unary_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_unary_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isBlockPassAllowed(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // &<<isWrapUnaryAllowed>> (WRAP_PLUS | WRAP_MINUS) bare_unary_expression
  private static boolean bare_unary_expression_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_unary_expression_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_unary_expression_2_0(builder_, level_ + 1);
    result_ = result_ && bare_unary_expression_2_1(builder_, level_ + 1);
    result_ = result_ && bare_unary_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isWrapUnaryAllowed>>
  private static boolean bare_unary_expression_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_unary_expression_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isWrapUnaryAllowed(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // WRAP_PLUS | WRAP_MINUS
  private static boolean bare_unary_expression_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_unary_expression_2_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, WRAP_PLUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_MINUS);
    return result_;
  }

  /* ********************************************************** */
  // bare_and_bitwise_expression (CARET NLS bare_and_bitwise_expression)*
  static boolean bare_xor_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_xor_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_and_bitwise_expression(builder_, level_ + 1);
    result_ = result_ && bare_xor_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (CARET NLS bare_and_bitwise_expression)*
  private static boolean bare_xor_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_xor_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!bare_xor_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "bare_xor_expression_1", pos_)) break;
    }
    return true;
  }

  // CARET NLS bare_and_bitwise_expression
  private static boolean bare_xor_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bare_xor_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, CARET);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && bare_and_bitwise_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // BEGIN statement_list rescue_clause* [else_clause] [ensure_clause] END
  public static boolean begin_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "begin_statement")) return false;
    if (!nextTokenIs(builder_, BEGIN)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, BEGIN_STATEMENT, null);
    result_ = consumeToken(builder_, BEGIN);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, statement_list(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, begin_statement_2(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, begin_statement_3(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, begin_statement_4(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // rescue_clause*
  private static boolean begin_statement_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "begin_statement_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!rescue_clause(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "begin_statement_2", pos_)) break;
    }
    return true;
  }

  // [else_clause]
  private static boolean begin_statement_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "begin_statement_3")) return false;
    else_clause(builder_, level_ + 1);
    return true;
  }

  // [ensure_clause]
  private static boolean begin_statement_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "begin_statement_4")) return false;
    ensure_clause(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // (PLUS | MINUS | STAR | SLASH | DOUBLE_SLASH | PERCENT | DOUBLE_STAR)
  //     (IDENTIFIER | CONSTANT | STRING_LITERAL | INTEGER_LITERAL | FLOAT_LITERAL | CHAR_LITERAL
  //      | SYMBOL_LITERAL | NIL | TRUE | FALSE | SELF | SUPER | PREVIOUS_DEF
  //      | INSTANCE_VAR | CLASS_VAR | GLOBAL_VAR
  //      | REQUIRE
  //      | LPAREN | LBRACKET | LBRACE
  //      | PERCENT_LITERAL_BEGIN | PERCENT_SYMBOL_BEGIN
  //      | HEREDOC_START | COMMAND_BEGIN | REGEX_BEGIN | MACRO_INTERPOLATION_BEGIN)
  static boolean binary_op_lookahead(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "binary_op_lookahead")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = binary_op_lookahead_0(builder_, level_ + 1);
    result_ = result_ && binary_op_lookahead_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // PLUS | MINUS | STAR | SLASH | DOUBLE_SLASH | PERCENT | DOUBLE_STAR
  private static boolean binary_op_lookahead_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "binary_op_lookahead_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, PLUS);
    if (!result_) result_ = consumeToken(builder_, MINUS);
    if (!result_) result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, SLASH);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_SLASH);
    if (!result_) result_ = consumeToken(builder_, PERCENT);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_STAR);
    return result_;
  }

  // IDENTIFIER | CONSTANT | STRING_LITERAL | INTEGER_LITERAL | FLOAT_LITERAL | CHAR_LITERAL
  //      | SYMBOL_LITERAL | NIL | TRUE | FALSE | SELF | SUPER | PREVIOUS_DEF
  //      | INSTANCE_VAR | CLASS_VAR | GLOBAL_VAR
  //      | REQUIRE
  //      | LPAREN | LBRACKET | LBRACE
  //      | PERCENT_LITERAL_BEGIN | PERCENT_SYMBOL_BEGIN
  //      | HEREDOC_START | COMMAND_BEGIN | REGEX_BEGIN | MACRO_INTERPOLATION_BEGIN
  private static boolean binary_op_lookahead_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "binary_op_lookahead_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = consumeToken(builder_, STRING_LITERAL);
    if (!result_) result_ = consumeToken(builder_, INTEGER_LITERAL);
    if (!result_) result_ = consumeToken(builder_, FLOAT_LITERAL);
    if (!result_) result_ = consumeToken(builder_, CHAR_LITERAL);
    if (!result_) result_ = consumeToken(builder_, SYMBOL_LITERAL);
    if (!result_) result_ = consumeToken(builder_, NIL);
    if (!result_) result_ = consumeToken(builder_, TRUE);
    if (!result_) result_ = consumeToken(builder_, FALSE);
    if (!result_) result_ = consumeToken(builder_, SELF);
    if (!result_) result_ = consumeToken(builder_, SUPER);
    if (!result_) result_ = consumeToken(builder_, PREVIOUS_DEF);
    if (!result_) result_ = consumeToken(builder_, INSTANCE_VAR);
    if (!result_) result_ = consumeToken(builder_, CLASS_VAR);
    if (!result_) result_ = consumeToken(builder_, GLOBAL_VAR);
    if (!result_) result_ = consumeToken(builder_, REQUIRE);
    if (!result_) result_ = consumeToken(builder_, LPAREN);
    if (!result_) result_ = consumeToken(builder_, LBRACKET);
    if (!result_) result_ = consumeToken(builder_, LBRACE);
    if (!result_) result_ = consumeToken(builder_, PERCENT_LITERAL_BEGIN);
    if (!result_) result_ = consumeToken(builder_, PERCENT_SYMBOL_BEGIN);
    if (!result_) result_ = consumeToken(builder_, HEREDOC_START);
    if (!result_) result_ = consumeToken(builder_, COMMAND_BEGIN);
    if (!result_) result_ = consumeToken(builder_, REGEX_BEGIN);
    if (!result_) result_ = consumeToken(builder_, MACRO_INTERPOLATION_BEGIN);
    return result_;
  }

  /* ********************************************************** */
  // DO [PIPE NLS parameter_list NLS PIPE] [block_statement_list] rescue_clause* [else_clause] [ensure_clause] END
  //         | LBRACE [PIPE NLS parameter_list NLS PIPE] [block_statement_list] RBRACE
  public static boolean block(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block")) return false;
    if (!nextTokenIs(builder_, "<block>", DO, LBRACE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, BLOCK, "<block>");
    result_ = block_0(builder_, level_ + 1);
    if (!result_) result_ = block_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // DO [PIPE NLS parameter_list NLS PIPE] [block_statement_list] rescue_clause* [else_clause] [ensure_clause] END
  private static boolean block_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DO);
    result_ = result_ && block_0_1(builder_, level_ + 1);
    result_ = result_ && block_0_2(builder_, level_ + 1);
    result_ = result_ && block_0_3(builder_, level_ + 1);
    result_ = result_ && block_0_4(builder_, level_ + 1);
    result_ = result_ && block_0_5(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [PIPE NLS parameter_list NLS PIPE]
  private static boolean block_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_0_1")) return false;
    block_0_1_0(builder_, level_ + 1);
    return true;
  }

  // PIPE NLS parameter_list NLS PIPE
  private static boolean block_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PIPE);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && parameter_list(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, PIPE);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [block_statement_list]
  private static boolean block_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_0_2")) return false;
    block_statement_list(builder_, level_ + 1);
    return true;
  }

  // rescue_clause*
  private static boolean block_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_0_3")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!rescue_clause(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "block_0_3", pos_)) break;
    }
    return true;
  }

  // [else_clause]
  private static boolean block_0_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_0_4")) return false;
    else_clause(builder_, level_ + 1);
    return true;
  }

  // [ensure_clause]
  private static boolean block_0_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_0_5")) return false;
    ensure_clause(builder_, level_ + 1);
    return true;
  }

  // LBRACE [PIPE NLS parameter_list NLS PIPE] [block_statement_list] RBRACE
  private static boolean block_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACE);
    result_ = result_ && block_1_1(builder_, level_ + 1);
    result_ = result_ && block_1_2(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACE);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [PIPE NLS parameter_list NLS PIPE]
  private static boolean block_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_1_1")) return false;
    block_1_1_0(builder_, level_ + 1);
    return true;
  }

  // PIPE NLS parameter_list NLS PIPE
  private static boolean block_1_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_1_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PIPE);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && parameter_list(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, PIPE);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [block_statement_list]
  private static boolean block_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_1_2")) return false;
    block_statement_list(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // (heredoc_bodies | class_definition | module_definition | struct_definition | enum_definition | method_definition | statement_or_separator)*
  public static boolean block_statement_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_statement_list")) return false;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, STATEMENT_LIST, "<block statement list>");
    while (true) {
      int pos_ = current_position_(builder_);
      if (!block_statement_list_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "block_statement_list", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, true, false, null);
    return true;
  }

  // heredoc_bodies | class_definition | module_definition | struct_definition | enum_definition | method_definition | statement_or_separator
  private static boolean block_statement_list_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "block_statement_list_0")) return false;
    boolean result_;
    result_ = heredoc_bodies(builder_, level_ + 1);
    if (!result_) result_ = class_definition(builder_, level_ + 1);
    if (!result_) result_ = module_definition(builder_, level_ + 1);
    if (!result_) result_ = struct_definition(builder_, level_ + 1);
    if (!result_) result_ = enum_definition(builder_, level_ + 1);
    if (!result_) result_ = method_definition(builder_, level_ + 1);
    if (!result_) result_ = statement_or_separator(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // LBRACE [PIPE NLS parameter_list NLS PIPE] [block_statement_list] RBRACE
  public static boolean brace_block(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "brace_block")) return false;
    if (!nextTokenIs(builder_, LBRACE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACE);
    result_ = result_ && brace_block_1(builder_, level_ + 1);
    result_ = result_ && brace_block_2(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACE);
    exit_section_(builder_, marker_, BLOCK, result_);
    return result_;
  }

  // [PIPE NLS parameter_list NLS PIPE]
  private static boolean brace_block_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "brace_block_1")) return false;
    brace_block_1_0(builder_, level_ + 1);
    return true;
  }

  // PIPE NLS parameter_list NLS PIPE
  private static boolean brace_block_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "brace_block_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PIPE);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && parameter_list(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, PIPE);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [block_statement_list]
  private static boolean brace_block_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "brace_block_2")) return false;
    block_statement_list(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // &<<isTokenTightAfterPreviousToken>> LBRACKET [argument_list] RBRACKET [&<<isTokenTightAfterPreviousToken>> QUESTION]
  public static boolean bracket_call_access(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bracket_call_access")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, BRACKET_CALL_ACCESS, "<bracket call access>");
    result_ = bracket_call_access_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, LBRACKET);
    result_ = result_ && bracket_call_access_2(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    result_ = result_ && bracket_call_access_4(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean bracket_call_access_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bracket_call_access_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [argument_list]
  private static boolean bracket_call_access_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bracket_call_access_2")) return false;
    argument_list(builder_, level_ + 1);
    return true;
  }

  // [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean bracket_call_access_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bracket_call_access_4")) return false;
    bracket_call_access_4_0(builder_, level_ + 1);
    return true;
  }

  // &<<isTokenTightAfterPreviousToken>> QUESTION
  private static boolean bracket_call_access_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bracket_call_access_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bracket_call_access_4_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, QUESTION);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean bracket_call_access_4_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "bracket_call_access_4_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // BREAK postfix_modifier
  //                   | BREAK abrupt_value_list [postfix_modifier] [heredoc_bodies]
  //                   | BREAK
  public static boolean break_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "break_statement")) return false;
    if (!nextTokenIs(builder_, BREAK)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = break_statement_0(builder_, level_ + 1);
    if (!result_) result_ = break_statement_1(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, BREAK);
    exit_section_(builder_, marker_, BREAK_STATEMENT, result_);
    return result_;
  }

  // BREAK postfix_modifier
  private static boolean break_statement_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "break_statement_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, BREAK);
    result_ = result_ && postfix_modifier(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // BREAK abrupt_value_list [postfix_modifier] [heredoc_bodies]
  private static boolean break_statement_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "break_statement_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, BREAK);
    result_ = result_ && abrupt_value_list(builder_, level_ + 1);
    result_ = result_ && break_statement_1_2(builder_, level_ + 1);
    result_ = result_ && break_statement_1_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [postfix_modifier]
  private static boolean break_statement_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "break_statement_1_2")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  // [heredoc_bodies]
  private static boolean break_statement_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "break_statement_1_3")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // LPAREN NLS argument_list heredoc_bodies_with_postfix? NLS RPAREN
  //             | LPAREN RPAREN
  public static boolean call_args(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "call_args")) return false;
    if (!nextTokenIs(builder_, LPAREN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = call_args_0(builder_, level_ + 1);
    if (!result_) result_ = parseTokens(builder_, 0, LPAREN, RPAREN);
    exit_section_(builder_, marker_, CALL_ARGS, result_);
    return result_;
  }

  // LPAREN NLS argument_list heredoc_bodies_with_postfix? NLS RPAREN
  private static boolean call_args_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "call_args_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && argument_list(builder_, level_ + 1);
    result_ = result_ && call_args_0_3(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // heredoc_bodies_with_postfix?
  private static boolean call_args_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "call_args_0_3")) return false;
    heredoc_bodies_with_postfix(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // NLS macro_if_envelope | macro_argument_trivia argument
  static boolean call_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "call_argument")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = call_argument_0(builder_, level_ + 1);
    if (!result_) result_ = call_argument_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NLS macro_if_envelope
  private static boolean call_argument_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "call_argument_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && macro_if_envelope(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_argument_trivia argument
  private static boolean call_argument_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "call_argument_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && argument(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // IDENTIFIER | CONSTANT | SELECT | IS_A | RESPONDS_TO | NIL_QUESTION | AS | AS_QUESTION | FOR
  static boolean call_callee(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "call_callee")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = consumeToken(builder_, SELECT);
    if (!result_) result_ = consumeToken(builder_, IS_A);
    if (!result_) result_ = consumeToken(builder_, RESPONDS_TO);
    if (!result_) result_ = consumeToken(builder_, NIL_QUESTION);
    if (!result_) result_ = consumeToken(builder_, AS);
    if (!result_) result_ = consumeToken(builder_, AS_QUESTION);
    if (!result_) result_ = consumeToken(builder_, FOR);
    return result_;
  }

  /* ********************************************************** */
  // (NEWLINE | SEMICOLON | macro_control)*
  static boolean case_clause_trivia(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "case_clause_trivia")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!case_clause_trivia_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "case_clause_trivia", pos_)) break;
    }
    return true;
  }

  // NEWLINE | SEMICOLON | macro_control
  private static boolean case_clause_trivia_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "case_clause_trivia_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // CASE [case_subject] case_clause_trivia ((when_clause | in_clause | macro_interpolation) case_clause_trivia)+ [else_clause] END
  public static boolean case_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "case_statement")) return false;
    if (!nextTokenIs(builder_, CASE)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, CASE_STATEMENT, null);
    result_ = consumeToken(builder_, CASE);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, case_statement_1(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, case_clause_trivia(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, case_statement_3(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, case_statement_4(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [case_subject]
  private static boolean case_statement_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "case_statement_1")) return false;
    case_subject(builder_, level_ + 1);
    return true;
  }

  // ((when_clause | in_clause | macro_interpolation) case_clause_trivia)+
  private static boolean case_statement_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "case_statement_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = case_statement_3_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!case_statement_3_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "case_statement_3", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (when_clause | in_clause | macro_interpolation) case_clause_trivia
  private static boolean case_statement_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "case_statement_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = case_statement_3_0_0(builder_, level_ + 1);
    result_ = result_ && case_clause_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // when_clause | in_clause | macro_interpolation
  private static boolean case_statement_3_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "case_statement_3_0_0")) return false;
    boolean result_;
    result_ = when_clause(builder_, level_ + 1);
    if (!result_) result_ = in_clause(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  // [else_clause]
  private static boolean case_statement_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "case_statement_4")) return false;
    else_clause(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // multi_assignment | assignment | constant_assignment | expression
  static boolean case_subject(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "case_subject")) return false;
    boolean result_;
    result_ = multi_assignment(builder_, level_ + 1);
    if (!result_) result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = constant_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // class_member*
  public static boolean class_body(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "class_body")) return false;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, CLASS_BODY, "<class body>");
    while (true) {
      int pos_ = current_position_(builder_);
      if (!class_member(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "class_body", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, true, false, null);
    return true;
  }

  /* ********************************************************** */
  // [ABSTRACT] CLASS type_name [type_parameters] [superclass_clause] class_body END
  public static boolean class_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "class_definition")) return false;
    if (!nextTokenIs(builder_, "<class definition>", ABSTRACT, CLASS)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, CLASS_DEFINITION, "<class definition>");
    result_ = class_definition_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, CLASS);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, type_name(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, class_definition_3(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, class_definition_4(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, class_body(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [ABSTRACT]
  private static boolean class_definition_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "class_definition_0")) return false;
    consumeToken(builder_, ABSTRACT);
    return true;
  }

  // [type_parameters]
  private static boolean class_definition_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "class_definition_3")) return false;
    type_parameters(builder_, level_ + 1);
    return true;
  }

  // [superclass_clause]
  private static boolean class_definition_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "class_definition_4")) return false;
    superclass_clause(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // NEWLINE
  //                         | SEMICOLON
  //                         | annotation_usage
  //                         | annotation_definition
  //                         | macro_conditional_method_definition
  //                         | method_definition
  //                         | macro_definition
  //                         | class_definition
  //                         | module_definition
  //                         | struct_definition
  //                         | enum_definition
  //                         | lib_definition
  //                         | include_statement
  //                         | extend_statement
  //                         | alias_definition
  //                         | visibility_modifier
  //                         | property_declaration
  //                         | macro_control
  //                         | macro_control_escaped
  //                         | macro_interpolation_escaped
  //                         | statement
  //                         | <<recoverClassMember>>
  static boolean class_member(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "class_member")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    if (!result_) result_ = annotation_usage(builder_, level_ + 1);
    if (!result_) result_ = annotation_definition(builder_, level_ + 1);
    if (!result_) result_ = macro_conditional_method_definition(builder_, level_ + 1);
    if (!result_) result_ = method_definition(builder_, level_ + 1);
    if (!result_) result_ = macro_definition(builder_, level_ + 1);
    if (!result_) result_ = class_definition(builder_, level_ + 1);
    if (!result_) result_ = module_definition(builder_, level_ + 1);
    if (!result_) result_ = struct_definition(builder_, level_ + 1);
    if (!result_) result_ = enum_definition(builder_, level_ + 1);
    if (!result_) result_ = lib_definition(builder_, level_ + 1);
    if (!result_) result_ = include_statement(builder_, level_ + 1);
    if (!result_) result_ = extend_statement(builder_, level_ + 1);
    if (!result_) result_ = alias_definition(builder_, level_ + 1);
    if (!result_) result_ = visibility_modifier(builder_, level_ + 1);
    if (!result_) result_ = property_declaration(builder_, level_ + 1);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    if (!result_) result_ = macro_control_escaped(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_escaped(builder_, level_ + 1);
    if (!result_) result_ = statement(builder_, level_ + 1);
    if (!result_) result_ = recoverClassMember(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // CLASS_VAR
  public static boolean class_var_access(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "class_var_access")) return false;
    if (!nextTokenIs(builder_, CLASS_VAR)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, CLASS_VAR);
    exit_section_(builder_, marker_, CLASS_VAR_ACCESS, result_);
    return result_;
  }

  /* ********************************************************** */
  // COMMAND_BEGIN (COMMAND_LITERAL | STRING_ESCAPE | interpolation_expression)* COMMAND_END
  public static boolean command_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "command_expression")) return false;
    if (!nextTokenIs(builder_, COMMAND_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMAND_BEGIN);
    result_ = result_ && command_expression_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMAND_END);
    exit_section_(builder_, marker_, COMMAND_EXPRESSION, result_);
    return result_;
  }

  // (COMMAND_LITERAL | STRING_ESCAPE | interpolation_expression)*
  private static boolean command_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "command_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!command_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "command_expression_1", pos_)) break;
    }
    return true;
  }

  // COMMAND_LITERAL | STRING_ESCAPE | interpolation_expression
  private static boolean command_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "command_expression_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, COMMAND_LITERAL);
    if (!result_) result_ = consumeToken(builder_, STRING_ESCAPE);
    if (!result_) result_ = interpolation_expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // !<<colonHasLeadingDeclarationWhitespace>> COLON
  static boolean compact_colon(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "compact_colon")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = compact_colon_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !<<colonHasLeadingDeclarationWhitespace>>
  private static boolean compact_colon_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "compact_colon_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !colonHasLeadingDeclarationWhitespace(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // range_expression comparison_tail*
  static boolean comparison_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "comparison_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = range_expression(builder_, level_ + 1);
    result_ = result_ && comparison_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // comparison_tail*
  private static boolean comparison_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "comparison_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!comparison_tail(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "comparison_expression_1", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // (EQ | NEQ | LT | GT | LTE | GTE | SPACESHIP | CASE_EQ | MATCH_OP | BANG_TILDE) NLS range_expression
  static boolean comparison_tail(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "comparison_tail")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_);
    result_ = comparison_tail_0(builder_, level_ + 1);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && range_expression(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // EQ | NEQ | LT | GT | LTE | GTE | SPACESHIP | CASE_EQ | MATCH_OP | BANG_TILDE
  private static boolean comparison_tail_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "comparison_tail_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, EQ);
    if (!result_) result_ = consumeToken(builder_, NEQ);
    if (!result_) result_ = consumeToken(builder_, LT);
    if (!result_) result_ = consumeToken(builder_, GT);
    if (!result_) result_ = consumeToken(builder_, LTE);
    if (!result_) result_ = consumeToken(builder_, GTE);
    if (!result_) result_ = consumeToken(builder_, SPACESHIP);
    if (!result_) result_ = consumeToken(builder_, CASE_EQ);
    if (!result_) result_ = consumeToken(builder_, MATCH_OP);
    if (!result_) result_ = consumeToken(builder_, BANG_TILDE);
    return result_;
  }

  /* ********************************************************** */
  // PLUS_ASSIGN | MINUS_ASSIGN | STAR_ASSIGN | SLASH_ASSIGN
  //                               | PERCENT_ASSIGN | AMPERSAND_ASSIGN | PIPE_ASSIGN | CARET_ASSIGN
  //                               | DOUBLE_STAR_ASSIGN | DOUBLE_SLASH_ASSIGN | LSHIFT_ASSIGN | RSHIFT_ASSIGN
  //                               | OR_OR_ASSIGN | AND_AND_ASSIGN
  //                               | WRAP_PLUS_ASSIGN | WRAP_MINUS_ASSIGN | WRAP_STAR_ASSIGN | WRAP_DOUBLE_STAR_ASSIGN
  static boolean compound_assign_op(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "compound_assign_op")) return false;
    boolean result_;
    result_ = consumeToken(builder_, PLUS_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, MINUS_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, STAR_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, SLASH_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, PERCENT_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, AMPERSAND_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, PIPE_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, CARET_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_STAR_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_SLASH_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, LSHIFT_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, RSHIFT_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, OR_OR_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, AND_AND_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, WRAP_PLUS_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, WRAP_MINUS_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, WRAP_STAR_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, WRAP_DOUBLE_STAR_ASSIGN);
    return result_;
  }

  /* ********************************************************** */
  // condition_assignment | expression
  public static boolean condition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "condition")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, CONDITION, "<condition>");
    result_ = condition_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // variable assign_op NLS expression
  static boolean condition_assignment(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "condition_assignment")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = variable(builder_, level_ + 1);
    result_ = result_ && assign_op(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // CONSTANT ASSIGN NLS expression [postfix_modifier] [heredoc_bodies]
  public static boolean constant_assignment(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "constant_assignment")) return false;
    if (!nextTokenIs(builder_, CONSTANT)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, CONSTANT_ASSIGNMENT, null);
    result_ = consumeTokens(builder_, 2, CONSTANT, ASSIGN);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, expression(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, constant_assignment_4(builder_, level_ + 1)) && result_;
    result_ = pinned_ && constant_assignment_5(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [postfix_modifier]
  private static boolean constant_assignment_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "constant_assignment_4")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  // [heredoc_bodies]
  private static boolean constant_assignment_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "constant_assignment_5")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // RETURN [!IF !UNLESS !WHILE !UNTIL abrupt_value_list]
  //                                    | BREAK [!IF !UNLESS !WHILE !UNTIL abrupt_value_list]
  //                                    | NEXT [!IF !UNLESS !WHILE !UNTIL abrupt_value_list]
  static boolean control_flow_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = control_flow_expression_0(builder_, level_ + 1);
    if (!result_) result_ = control_flow_expression_1(builder_, level_ + 1);
    if (!result_) result_ = control_flow_expression_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // RETURN [!IF !UNLESS !WHILE !UNTIL abrupt_value_list]
  private static boolean control_flow_expression_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, RETURN);
    result_ = result_ && control_flow_expression_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [!IF !UNLESS !WHILE !UNTIL abrupt_value_list]
  private static boolean control_flow_expression_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_0_1")) return false;
    control_flow_expression_0_1_0(builder_, level_ + 1);
    return true;
  }

  // !IF !UNLESS !WHILE !UNTIL abrupt_value_list
  private static boolean control_flow_expression_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = control_flow_expression_0_1_0_0(builder_, level_ + 1);
    result_ = result_ && control_flow_expression_0_1_0_1(builder_, level_ + 1);
    result_ = result_ && control_flow_expression_0_1_0_2(builder_, level_ + 1);
    result_ = result_ && control_flow_expression_0_1_0_3(builder_, level_ + 1);
    result_ = result_ && abrupt_value_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !IF
  private static boolean control_flow_expression_0_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_0_1_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, IF);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !UNLESS
  private static boolean control_flow_expression_0_1_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_0_1_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, UNLESS);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !WHILE
  private static boolean control_flow_expression_0_1_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_0_1_0_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, WHILE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !UNTIL
  private static boolean control_flow_expression_0_1_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_0_1_0_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, UNTIL);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // BREAK [!IF !UNLESS !WHILE !UNTIL abrupt_value_list]
  private static boolean control_flow_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, BREAK);
    result_ = result_ && control_flow_expression_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [!IF !UNLESS !WHILE !UNTIL abrupt_value_list]
  private static boolean control_flow_expression_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_1_1")) return false;
    control_flow_expression_1_1_0(builder_, level_ + 1);
    return true;
  }

  // !IF !UNLESS !WHILE !UNTIL abrupt_value_list
  private static boolean control_flow_expression_1_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_1_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = control_flow_expression_1_1_0_0(builder_, level_ + 1);
    result_ = result_ && control_flow_expression_1_1_0_1(builder_, level_ + 1);
    result_ = result_ && control_flow_expression_1_1_0_2(builder_, level_ + 1);
    result_ = result_ && control_flow_expression_1_1_0_3(builder_, level_ + 1);
    result_ = result_ && abrupt_value_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !IF
  private static boolean control_flow_expression_1_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_1_1_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, IF);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !UNLESS
  private static boolean control_flow_expression_1_1_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_1_1_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, UNLESS);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !WHILE
  private static boolean control_flow_expression_1_1_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_1_1_0_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, WHILE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !UNTIL
  private static boolean control_flow_expression_1_1_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_1_1_0_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, UNTIL);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // NEXT [!IF !UNLESS !WHILE !UNTIL abrupt_value_list]
  private static boolean control_flow_expression_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEXT);
    result_ = result_ && control_flow_expression_2_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [!IF !UNLESS !WHILE !UNTIL abrupt_value_list]
  private static boolean control_flow_expression_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_2_1")) return false;
    control_flow_expression_2_1_0(builder_, level_ + 1);
    return true;
  }

  // !IF !UNLESS !WHILE !UNTIL abrupt_value_list
  private static boolean control_flow_expression_2_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_2_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = control_flow_expression_2_1_0_0(builder_, level_ + 1);
    result_ = result_ && control_flow_expression_2_1_0_1(builder_, level_ + 1);
    result_ = result_ && control_flow_expression_2_1_0_2(builder_, level_ + 1);
    result_ = result_ && control_flow_expression_2_1_0_3(builder_, level_ + 1);
    result_ = result_ && abrupt_value_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !IF
  private static boolean control_flow_expression_2_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_2_1_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, IF);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !UNLESS
  private static boolean control_flow_expression_2_1_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_2_1_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, UNLESS);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !WHILE
  private static boolean control_flow_expression_2_1_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_2_1_0_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, WHILE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !UNTIL
  private static boolean control_flow_expression_2_1_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_flow_expression_2_1_0_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, UNTIL);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // if_statement | unless_statement | out_argument
  static boolean control_value(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "control_value")) return false;
    boolean result_;
    result_ = if_statement(builder_, level_ + 1);
    if (!result_) result_ = unless_statement(builder_, level_ + 1);
    if (!result_) result_ = out_argument(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // top_level_statement*
  static boolean crystalFile(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "crystalFile")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!top_level_statement(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "crystalFile", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // DOT ( (IDENTIFIER | CONSTANT | keyword_as_method) macro_fragment_suffix*
  //                         | INSTANCE_VAR | CLASS_VAR | AT macro_interpolation | macro_interpolation
  //                         ) [&<<isTokenTightAfterPreviousToken>> QUESTION]
  //                             [!<<isTokenTightAfterPreviousToken>> loose_grouped_postfix_argument_list
  //                             | !<<isTokenTightAfterPreviousToken>> call_args COMMA bare_argument_list
  //                            | call_args
  //                            // The lookahead mirrors method_call_expression's bare
  //                            // alternative with Crystal's unary-operator whitespace rule:
  //                            // `Time.monotonic - start` is the spaced binary minus, never a
  //                            // bare argument of the dot-call, while the tight minus in
  //                            // `file.seek -ZIP_TAIL_SIZE` stays the unary negation of the
  //                            // first argument (stdlib time.cr `shift -span.to_i`).
  //                            | !DOT !LBRACKET !LBRACE !<<isDotBareArgsBinaryOp>> !<<isHeredocBodyOpener>> bare_argument_list
  //                            // Loose (whitespace-separated) bare array argument with
  //                            // no comma: `CLI.parse_args [\n ... \n]` (ameba cmd_spec)
  //                            // is a call with the array as its only argument, never an
  //                            // index postfix. The looseness predicate replaces the
  //                            // !LBRACKET veto: a tight `[` (`config.foo["key"]`) still
  //                            // binds as the index postfix. !LBRACE keeps `obj.m { }` on
  //                            // the block path; the binary/range ops (`obj.m ..5` — Crystal
  //                            // rejects a leading `..` here) stay blocked.
  //                            | !DOT !LBRACE !<<isDotBareArgsBinaryOp>> !<<isTokenTightAfterPreviousToken>> !<<isHeredocBodyOpener>> bare_argument_list
  //                            // Array-comma bare arguments (`obj.f [1], 2`) are a
  //                            // whitespace-separated form: a tight `[` directly after
  //                            // the method name is the receiver's INDEX postfix
  //                            // (`identity.headers["Etag"], "gzip"` as another call's
  //                            // argument — kemal static_file_handler_spec:135) and
  //                            // must never swallow the enclosing call's next argument.
  //                            | !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list]
  //                           | DOT &<<isDotAccessIncomplete>>
  public static boolean dot_call_access(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access")) return false;
    if (!nextTokenIs(builder_, DOT)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = dot_call_access_0(builder_, level_ + 1);
    if (!result_) result_ = dot_call_access_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, DOT_CALL_ACCESS, result_);
    return result_;
  }

  // DOT ( (IDENTIFIER | CONSTANT | keyword_as_method) macro_fragment_suffix*
  //                         | INSTANCE_VAR | CLASS_VAR | AT macro_interpolation | macro_interpolation
  //                         ) [&<<isTokenTightAfterPreviousToken>> QUESTION]
  //                             [!<<isTokenTightAfterPreviousToken>> loose_grouped_postfix_argument_list
  //                             | !<<isTokenTightAfterPreviousToken>> call_args COMMA bare_argument_list
  //                            | call_args
  //                            // The lookahead mirrors method_call_expression's bare
  //                            // alternative with Crystal's unary-operator whitespace rule:
  //                            // `Time.monotonic - start` is the spaced binary minus, never a
  //                            // bare argument of the dot-call, while the tight minus in
  //                            // `file.seek -ZIP_TAIL_SIZE` stays the unary negation of the
  //                            // first argument (stdlib time.cr `shift -span.to_i`).
  //                            | !DOT !LBRACKET !LBRACE !<<isDotBareArgsBinaryOp>> !<<isHeredocBodyOpener>> bare_argument_list
  //                            // Loose (whitespace-separated) bare array argument with
  //                            // no comma: `CLI.parse_args [\n ... \n]` (ameba cmd_spec)
  //                            // is a call with the array as its only argument, never an
  //                            // index postfix. The looseness predicate replaces the
  //                            // !LBRACKET veto: a tight `[` (`config.foo["key"]`) still
  //                            // binds as the index postfix. !LBRACE keeps `obj.m { }` on
  //                            // the block path; the binary/range ops (`obj.m ..5` — Crystal
  //                            // rejects a leading `..` here) stay blocked.
  //                            | !DOT !LBRACE !<<isDotBareArgsBinaryOp>> !<<isTokenTightAfterPreviousToken>> !<<isHeredocBodyOpener>> bare_argument_list
  //                            // Array-comma bare arguments (`obj.f [1], 2`) are a
  //                            // whitespace-separated form: a tight `[` directly after
  //                            // the method name is the receiver's INDEX postfix
  //                            // (`identity.headers["Etag"], "gzip"` as another call's
  //                            // argument — kemal static_file_handler_spec:135) and
  //                            // must never swallow the enclosing call's next argument.
  //                            | !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list]
  private static boolean dot_call_access_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOT);
    result_ = result_ && dot_call_access_0_1(builder_, level_ + 1);
    result_ = result_ && dot_call_access_0_2(builder_, level_ + 1);
    result_ = result_ && dot_call_access_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (IDENTIFIER | CONSTANT | keyword_as_method) macro_fragment_suffix*
  //                         | INSTANCE_VAR | CLASS_VAR | AT macro_interpolation | macro_interpolation
  private static boolean dot_call_access_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = dot_call_access_0_1_0(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, INSTANCE_VAR);
    if (!result_) result_ = consumeToken(builder_, CLASS_VAR);
    if (!result_) result_ = dot_call_access_0_1_3(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (IDENTIFIER | CONSTANT | keyword_as_method) macro_fragment_suffix*
  private static boolean dot_call_access_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = dot_call_access_0_1_0_0(builder_, level_ + 1);
    result_ = result_ && dot_call_access_0_1_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | CONSTANT | keyword_as_method
  private static boolean dot_call_access_0_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_1_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = keyword_as_method(builder_, level_ + 1);
    return result_;
  }

  // macro_fragment_suffix*
  private static boolean dot_call_access_0_1_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_1_0_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_fragment_suffix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "dot_call_access_0_1_0_1", pos_)) break;
    }
    return true;
  }

  // AT macro_interpolation
  private static boolean dot_call_access_0_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_1_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, AT);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean dot_call_access_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_2")) return false;
    dot_call_access_0_2_0(builder_, level_ + 1);
    return true;
  }

  // &<<isTokenTightAfterPreviousToken>> QUESTION
  private static boolean dot_call_access_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = dot_call_access_0_2_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, QUESTION);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean dot_call_access_0_2_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_2_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [!<<isTokenTightAfterPreviousToken>> loose_grouped_postfix_argument_list
  //                             | !<<isTokenTightAfterPreviousToken>> call_args COMMA bare_argument_list
  //                            | call_args
  //                            // The lookahead mirrors method_call_expression's bare
  //                            // alternative with Crystal's unary-operator whitespace rule:
  //                            // `Time.monotonic - start` is the spaced binary minus, never a
  //                            // bare argument of the dot-call, while the tight minus in
  //                            // `file.seek -ZIP_TAIL_SIZE` stays the unary negation of the
  //                            // first argument (stdlib time.cr `shift -span.to_i`).
  //                            | !DOT !LBRACKET !LBRACE !<<isDotBareArgsBinaryOp>> !<<isHeredocBodyOpener>> bare_argument_list
  //                            // Loose (whitespace-separated) bare array argument with
  //                            // no comma: `CLI.parse_args [\n ... \n]` (ameba cmd_spec)
  //                            // is a call with the array as its only argument, never an
  //                            // index postfix. The looseness predicate replaces the
  //                            // !LBRACKET veto: a tight `[` (`config.foo["key"]`) still
  //                            // binds as the index postfix. !LBRACE keeps `obj.m { }` on
  //                            // the block path; the binary/range ops (`obj.m ..5` — Crystal
  //                            // rejects a leading `..` here) stay blocked.
  //                            | !DOT !LBRACE !<<isDotBareArgsBinaryOp>> !<<isTokenTightAfterPreviousToken>> !<<isHeredocBodyOpener>> bare_argument_list
  //                            // Array-comma bare arguments (`obj.f [1], 2`) are a
  //                            // whitespace-separated form: a tight `[` directly after
  //                            // the method name is the receiver's INDEX postfix
  //                            // (`identity.headers["Etag"], "gzip"` as another call's
  //                            // argument — kemal static_file_handler_spec:135) and
  //                            // must never swallow the enclosing call's next argument.
  //                            | !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list]
  private static boolean dot_call_access_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3")) return false;
    dot_call_access_0_3_0(builder_, level_ + 1);
    return true;
  }

  // !<<isTokenTightAfterPreviousToken>> loose_grouped_postfix_argument_list
  //                             | !<<isTokenTightAfterPreviousToken>> call_args COMMA bare_argument_list
  //                            | call_args
  //                            // The lookahead mirrors method_call_expression's bare
  //                            // alternative with Crystal's unary-operator whitespace rule:
  //                            // `Time.monotonic - start` is the spaced binary minus, never a
  //                            // bare argument of the dot-call, while the tight minus in
  //                            // `file.seek -ZIP_TAIL_SIZE` stays the unary negation of the
  //                            // first argument (stdlib time.cr `shift -span.to_i`).
  //                            | !DOT !LBRACKET !LBRACE !<<isDotBareArgsBinaryOp>> !<<isHeredocBodyOpener>> bare_argument_list
  //                            // Loose (whitespace-separated) bare array argument with
  //                            // no comma: `CLI.parse_args [\n ... \n]` (ameba cmd_spec)
  //                            // is a call with the array as its only argument, never an
  //                            // index postfix. The looseness predicate replaces the
  //                            // !LBRACKET veto: a tight `[` (`config.foo["key"]`) still
  //                            // binds as the index postfix. !LBRACE keeps `obj.m { }` on
  //                            // the block path; the binary/range ops (`obj.m ..5` — Crystal
  //                            // rejects a leading `..` here) stay blocked.
  //                            | !DOT !LBRACE !<<isDotBareArgsBinaryOp>> !<<isTokenTightAfterPreviousToken>> !<<isHeredocBodyOpener>> bare_argument_list
  //                            // Array-comma bare arguments (`obj.f [1], 2`) are a
  //                            // whitespace-separated form: a tight `[` directly after
  //                            // the method name is the receiver's INDEX postfix
  //                            // (`identity.headers["Etag"], "gzip"` as another call's
  //                            // argument — kemal static_file_handler_spec:135) and
  //                            // must never swallow the enclosing call's next argument.
  //                            | !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list
  private static boolean dot_call_access_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = dot_call_access_0_3_0_0(builder_, level_ + 1);
    if (!result_) result_ = dot_call_access_0_3_0_1(builder_, level_ + 1);
    if (!result_) result_ = call_args(builder_, level_ + 1);
    if (!result_) result_ = dot_call_access_0_3_0_3(builder_, level_ + 1);
    if (!result_) result_ = dot_call_access_0_3_0_4(builder_, level_ + 1);
    if (!result_) result_ = dot_call_access_0_3_0_5(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>> loose_grouped_postfix_argument_list
  private static boolean dot_call_access_0_3_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = dot_call_access_0_3_0_0_0(builder_, level_ + 1);
    result_ = result_ && loose_grouped_postfix_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean dot_call_access_0_3_0_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>> call_args COMMA bare_argument_list
  private static boolean dot_call_access_0_3_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = dot_call_access_0_3_0_1_0(builder_, level_ + 1);
    result_ = result_ && call_args(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean dot_call_access_0_3_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !DOT !LBRACKET !LBRACE !<<isDotBareArgsBinaryOp>> !<<isHeredocBodyOpener>> bare_argument_list
  private static boolean dot_call_access_0_3_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = dot_call_access_0_3_0_3_0(builder_, level_ + 1);
    result_ = result_ && dot_call_access_0_3_0_3_1(builder_, level_ + 1);
    result_ = result_ && dot_call_access_0_3_0_3_2(builder_, level_ + 1);
    result_ = result_ && dot_call_access_0_3_0_3_3(builder_, level_ + 1);
    result_ = result_ && dot_call_access_0_3_0_3_4(builder_, level_ + 1);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !DOT
  private static boolean dot_call_access_0_3_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACKET
  private static boolean dot_call_access_0_3_0_3_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_3_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACKET);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACE
  private static boolean dot_call_access_0_3_0_3_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_3_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isDotBareArgsBinaryOp>>
  private static boolean dot_call_access_0_3_0_3_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_3_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isDotBareArgsBinaryOp(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isHeredocBodyOpener>>
  private static boolean dot_call_access_0_3_0_3_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_3_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isHeredocBodyOpener(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !DOT !LBRACE !<<isDotBareArgsBinaryOp>> !<<isTokenTightAfterPreviousToken>> !<<isHeredocBodyOpener>> bare_argument_list
  private static boolean dot_call_access_0_3_0_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = dot_call_access_0_3_0_4_0(builder_, level_ + 1);
    result_ = result_ && dot_call_access_0_3_0_4_1(builder_, level_ + 1);
    result_ = result_ && dot_call_access_0_3_0_4_2(builder_, level_ + 1);
    result_ = result_ && dot_call_access_0_3_0_4_3(builder_, level_ + 1);
    result_ = result_ && dot_call_access_0_3_0_4_4(builder_, level_ + 1);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !DOT
  private static boolean dot_call_access_0_3_0_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACE
  private static boolean dot_call_access_0_3_0_4_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_4_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isDotBareArgsBinaryOp>>
  private static boolean dot_call_access_0_3_0_4_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_4_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isDotBareArgsBinaryOp(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean dot_call_access_0_3_0_4_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_4_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isHeredocBodyOpener>>
  private static boolean dot_call_access_0_3_0_4_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_4_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isHeredocBodyOpener(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list
  private static boolean dot_call_access_0_3_0_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = dot_call_access_0_3_0_5_0(builder_, level_ + 1);
    result_ = result_ && array_literal(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean dot_call_access_0_3_0_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_0_3_0_5_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // DOT &<<isDotAccessIncomplete>>
  private static boolean dot_call_access_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOT);
    result_ = result_ && dot_call_access_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isDotAccessIncomplete>>
  private static boolean dot_call_access_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "dot_call_access_1_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isDotAccessIncomplete(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // ELSE statement_list
  public static boolean else_clause(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "else_clause")) return false;
    if (!nextTokenIs(builder_, ELSE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ELSE);
    result_ = result_ && statement_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, ELSE_CLAUSE, result_);
    return result_;
  }

  /* ********************************************************** */
  // ELSIF condition [heredoc_bodies] then_clause statement_list
  public static boolean elsif_clause(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "elsif_clause")) return false;
    if (!nextTokenIs(builder_, ELSIF)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ELSIF);
    result_ = result_ && condition(builder_, level_ + 1);
    result_ = result_ && elsif_clause_2(builder_, level_ + 1);
    result_ = result_ && then_clause(builder_, level_ + 1);
    result_ = result_ && statement_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, ELSIF_CLAUSE, result_);
    return result_;
  }

  // [heredoc_bodies]
  private static boolean elsif_clause_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "elsif_clause_2")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // ENSURE statement_list
  public static boolean ensure_clause(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "ensure_clause")) return false;
    if (!nextTokenIs(builder_, ENSURE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ENSURE);
    result_ = result_ && statement_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, ENSURE_CLAUSE, result_);
    return result_;
  }

  /* ********************************************************** */
  // enum_member*
  public static boolean enum_body(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_body")) return false;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, ENUM_BODY, "<enum body>");
    while (true) {
      int pos_ = current_position_(builder_);
      if (!enum_member(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "enum_body", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, true, false, null);
    return true;
  }

  /* ********************************************************** */
  // CLASS_VAR ASSIGN NLS (assignment | nested_indexed_assignment | expression)
  public static boolean enum_class_var_assignment(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_class_var_assignment")) return false;
    if (!nextTokenIs(builder_, CLASS_VAR)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, CLASS_VAR, ASSIGN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && enum_class_var_assignment_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, ASSIGNMENT, result_);
    return result_;
  }

  // assignment | nested_indexed_assignment | expression
  private static boolean enum_class_var_assignment_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_class_var_assignment_3")) return false;
    boolean result_;
    result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // (CONSTANT | macro_interpolation) [ASSIGN expression]
  public static boolean enum_constant(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_constant")) return false;
    if (!nextTokenIs(builder_, "<enum constant>", CONSTANT, MACRO_INTERPOLATION_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, ENUM_CONSTANT, "<enum constant>");
    result_ = enum_constant_0(builder_, level_ + 1);
    result_ = result_ && enum_constant_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // CONSTANT | macro_interpolation
  private static boolean enum_constant_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_constant_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  // [ASSIGN expression]
  private static boolean enum_constant_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_constant_1")) return false;
    enum_constant_1_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN expression
  private static boolean enum_constant_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_constant_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // ENUM type_name [COLON type_reference] enum_body END
  public static boolean enum_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_definition")) return false;
    if (!nextTokenIs(builder_, ENUM)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, ENUM_DEFINITION, null);
    result_ = consumeToken(builder_, ENUM);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, type_name(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, enum_definition_2(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, enum_body(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [COLON type_reference]
  private static boolean enum_definition_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_definition_2")) return false;
    enum_definition_2_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean enum_definition_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_definition_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // NEWLINE | SEMICOLON | COMMA | annotation_usage | macro_control | macro_control_escaped | macro_interpolation !ASSIGN | macro_interpolation_escaped | enum_constant | method_definition | enum_class_var_assignment | enum_visibility_method | <<recoverClassMember>>
  static boolean enum_member(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_member")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    if (!result_) result_ = consumeToken(builder_, COMMA);
    if (!result_) result_ = annotation_usage(builder_, level_ + 1);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    if (!result_) result_ = macro_control_escaped(builder_, level_ + 1);
    if (!result_) result_ = enum_member_6(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_escaped(builder_, level_ + 1);
    if (!result_) result_ = enum_constant(builder_, level_ + 1);
    if (!result_) result_ = method_definition(builder_, level_ + 1);
    if (!result_) result_ = enum_class_var_assignment(builder_, level_ + 1);
    if (!result_) result_ = enum_visibility_method(builder_, level_ + 1);
    if (!result_) result_ = recoverClassMember(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_interpolation !ASSIGN
  private static boolean enum_member_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_member_6")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_interpolation(builder_, level_ + 1);
    result_ = result_ && enum_member_6_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !ASSIGN
  private static boolean enum_member_6_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_member_6_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, ASSIGN);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // (PRIVATE | PROTECTED) (method_definition | macro_definition)
  public static boolean enum_visibility_method(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_visibility_method")) return false;
    if (!nextTokenIs(builder_, "<enum visibility method>", PRIVATE, PROTECTED)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, VISIBILITY_MODIFIER, "<enum visibility method>");
    result_ = enum_visibility_method_0(builder_, level_ + 1);
    result_ = result_ && enum_visibility_method_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // PRIVATE | PROTECTED
  private static boolean enum_visibility_method_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_visibility_method_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, PRIVATE);
    if (!result_) result_ = consumeToken(builder_, PROTECTED);
    return result_;
  }

  // method_definition | macro_definition
  private static boolean enum_visibility_method_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "enum_visibility_method_1")) return false;
    boolean result_;
    result_ = method_definition(builder_, level_ + 1);
    if (!result_) result_ = macro_definition(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // or_expression [QUESTION NLS expression [heredoc_bodies] NLS COLON NLS expression | QUESTION [expression COLON expression]]
  public static boolean expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, EXPRESSION, "<expression>");
    result_ = or_expression(builder_, level_ + 1);
    result_ = result_ && expression_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [QUESTION NLS expression [heredoc_bodies] NLS COLON NLS expression | QUESTION [expression COLON expression]]
  private static boolean expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_1")) return false;
    expression_1_0(builder_, level_ + 1);
    return true;
  }

  // QUESTION NLS expression [heredoc_bodies] NLS COLON NLS expression | QUESTION [expression COLON expression]
  private static boolean expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = expression_1_0_0(builder_, level_ + 1);
    if (!result_) result_ = expression_1_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // QUESTION NLS expression [heredoc_bodies] NLS COLON NLS expression
  private static boolean expression_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_1_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, QUESTION);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    result_ = result_ && expression_1_0_0_3(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [heredoc_bodies]
  private static boolean expression_1_0_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_1_0_0_3")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  // QUESTION [expression COLON expression]
  private static boolean expression_1_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_1_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, QUESTION);
    result_ = result_ && expression_1_0_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [expression COLON expression]
  private static boolean expression_1_0_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_1_0_1_1")) return false;
    expression_1_0_1_1_0(builder_, level_ + 1);
    return true;
  }

  // expression COLON expression
  private static boolean expression_1_0_1_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_1_0_1_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = expression(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // assign_op NLS (nested_assignment | nested_indexed_assignment | expression)
  static boolean expression_assign_suffix(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_assign_suffix")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = assign_op(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression_assign_suffix_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // nested_assignment | nested_indexed_assignment | expression
  private static boolean expression_assign_suffix_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_assign_suffix_2")) return false;
    boolean result_;
    result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // macro_argument_trivia expression (macro_argument_trivia COMMA macro_argument_trivia expression)* [COMMA macro_argument_trivia]
  public static boolean expression_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, EXPRESSION_LIST, "<expression list>");
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    result_ = result_ && expression_list_2(builder_, level_ + 1);
    result_ = result_ && expression_list_3(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (macro_argument_trivia COMMA macro_argument_trivia expression)*
  private static boolean expression_list_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_list_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!expression_list_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "expression_list_2", pos_)) break;
    }
    return true;
  }

  // macro_argument_trivia COMMA macro_argument_trivia expression
  private static boolean expression_list_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_list_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COMMA macro_argument_trivia]
  private static boolean expression_list_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_list_3")) return false;
    expression_list_3_0(builder_, level_ + 1);
    return true;
  }

  // COMMA macro_argument_trivia
  private static boolean expression_list_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_list_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // expression [expression_assign_suffix [postfix_modifier] | postfix_modifier] [heredoc_bodies]
  public static boolean expression_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_statement")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, EXPRESSION_STATEMENT, "<expression statement>");
    result_ = expression(builder_, level_ + 1);
    result_ = result_ && expression_statement_1(builder_, level_ + 1);
    result_ = result_ && expression_statement_2(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [expression_assign_suffix [postfix_modifier] | postfix_modifier]
  private static boolean expression_statement_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_statement_1")) return false;
    expression_statement_1_0(builder_, level_ + 1);
    return true;
  }

  // expression_assign_suffix [postfix_modifier] | postfix_modifier
  private static boolean expression_statement_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_statement_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = expression_statement_1_0_0(builder_, level_ + 1);
    if (!result_) result_ = postfix_modifier(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // expression_assign_suffix [postfix_modifier]
  private static boolean expression_statement_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_statement_1_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = expression_assign_suffix(builder_, level_ + 1);
    result_ = result_ && expression_statement_1_0_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [postfix_modifier]
  private static boolean expression_statement_1_0_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_statement_1_0_0_1")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  // [heredoc_bodies]
  private static boolean expression_statement_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "expression_statement_2")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // EXTEND (type_reference | SELF)
  public static boolean extend_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "extend_statement")) return false;
    if (!nextTokenIs(builder_, EXTEND)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, EXTEND_STATEMENT, null);
    result_ = consumeToken(builder_, EXTEND);
    pinned_ = result_; // pin = 1
    result_ = result_ && extend_statement_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // type_reference | SELF
  private static boolean extend_statement_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "extend_statement_1")) return false;
    boolean result_;
    result_ = type_reference(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, SELF);
    return result_;
  }

  /* ********************************************************** */
  // FOR IDENTIFIER IN expression then_clause statement_list END
  public static boolean for_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "for_statement")) return false;
    if (!nextTokenIs(builder_, FOR)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, FOR_STATEMENT, null);
    result_ = consumeTokens(builder_, 3, FOR, IDENTIFIER, IN);
    pinned_ = result_; // pin = 3
    result_ = result_ && report_error_(builder_, expression(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, then_clause(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, statement_list(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // FUN lib_fun_name [NLS ASSIGN NLS lib_fun_external_symbol [NLS &(LPAREN | COLON)]] [LPAREN NLS lib_fun_parameter_list NLS RPAREN] [COLON type_reference]
  public static boolean fun_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "fun_definition")) return false;
    if (!nextTokenIs(builder_, FUN)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, FUN_DEFINITION, null);
    result_ = consumeToken(builder_, FUN);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, lib_fun_name(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, fun_definition_2(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, fun_definition_3(builder_, level_ + 1)) && result_;
    result_ = pinned_ && fun_definition_4(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [NLS ASSIGN NLS lib_fun_external_symbol [NLS &(LPAREN | COLON)]]
  private static boolean fun_definition_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "fun_definition_2")) return false;
    fun_definition_2_0(builder_, level_ + 1);
    return true;
  }

  // NLS ASSIGN NLS lib_fun_external_symbol [NLS &(LPAREN | COLON)]
  private static boolean fun_definition_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "fun_definition_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, ASSIGN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && lib_fun_external_symbol(builder_, level_ + 1);
    result_ = result_ && fun_definition_2_0_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [NLS &(LPAREN | COLON)]
  private static boolean fun_definition_2_0_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "fun_definition_2_0_4")) return false;
    fun_definition_2_0_4_0(builder_, level_ + 1);
    return true;
  }

  // NLS &(LPAREN | COLON)
  private static boolean fun_definition_2_0_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "fun_definition_2_0_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && fun_definition_2_0_4_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &(LPAREN | COLON)
  private static boolean fun_definition_2_0_4_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "fun_definition_2_0_4_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = fun_definition_2_0_4_0_1_0(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // LPAREN | COLON
  private static boolean fun_definition_2_0_4_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "fun_definition_2_0_4_0_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, LPAREN);
    if (!result_) result_ = consumeToken(builder_, COLON);
    return result_;
  }

  // [LPAREN NLS lib_fun_parameter_list NLS RPAREN]
  private static boolean fun_definition_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "fun_definition_3")) return false;
    fun_definition_3_0(builder_, level_ + 1);
    return true;
  }

  // LPAREN NLS lib_fun_parameter_list NLS RPAREN
  private static boolean fun_definition_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "fun_definition_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && lib_fun_parameter_list(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COLON type_reference]
  private static boolean fun_definition_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "fun_definition_4")) return false;
    fun_definition_4_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean fun_definition_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "fun_definition_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // LPAREN NLS expression [assign_op NLS (nested_indexed_assignment | nested_assignment | expression)] (SEMICOLON NLS expression [assign_op NLS (nested_indexed_assignment | nested_assignment | expression)])* [postfix_modifier] [heredoc_bodies] NLS RPAREN
  public static boolean grouped_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "grouped_expression")) return false;
    if (!nextTokenIs(builder_, LPAREN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    result_ = result_ && grouped_expression_3(builder_, level_ + 1);
    result_ = result_ && grouped_expression_4(builder_, level_ + 1);
    result_ = result_ && grouped_expression_5(builder_, level_ + 1);
    result_ = result_ && grouped_expression_6(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, GROUPED_EXPRESSION, result_);
    return result_;
  }

  // [assign_op NLS (nested_indexed_assignment | nested_assignment | expression)]
  private static boolean grouped_expression_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "grouped_expression_3")) return false;
    grouped_expression_3_0(builder_, level_ + 1);
    return true;
  }

  // assign_op NLS (nested_indexed_assignment | nested_assignment | expression)
  private static boolean grouped_expression_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "grouped_expression_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = assign_op(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && grouped_expression_3_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // nested_indexed_assignment | nested_assignment | expression
  private static boolean grouped_expression_3_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "grouped_expression_3_0_2")) return false;
    boolean result_;
    result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  // (SEMICOLON NLS expression [assign_op NLS (nested_indexed_assignment | nested_assignment | expression)])*
  private static boolean grouped_expression_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "grouped_expression_4")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!grouped_expression_4_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "grouped_expression_4", pos_)) break;
    }
    return true;
  }

  // SEMICOLON NLS expression [assign_op NLS (nested_indexed_assignment | nested_assignment | expression)]
  private static boolean grouped_expression_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "grouped_expression_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, SEMICOLON);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    result_ = result_ && grouped_expression_4_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [assign_op NLS (nested_indexed_assignment | nested_assignment | expression)]
  private static boolean grouped_expression_4_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "grouped_expression_4_0_3")) return false;
    grouped_expression_4_0_3_0(builder_, level_ + 1);
    return true;
  }

  // assign_op NLS (nested_indexed_assignment | nested_assignment | expression)
  private static boolean grouped_expression_4_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "grouped_expression_4_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = assign_op(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && grouped_expression_4_0_3_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // nested_indexed_assignment | nested_assignment | expression
  private static boolean grouped_expression_4_0_3_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "grouped_expression_4_0_3_0_2")) return false;
    boolean result_;
    result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  // [postfix_modifier]
  private static boolean grouped_expression_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "grouped_expression_5")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  // [heredoc_bodies]
  private static boolean grouped_expression_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "grouped_expression_6")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // keyword_identifier compact_colon NLS (array_type_declaration | nested_indexed_assignment | nested_assignment | expression)
  //              | hash_key (DOUBLE_ARROW | COLON) NLS (array_type_declaration | nested_indexed_assignment | nested_assignment | expression)
  public static boolean hash_entry(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, HASH_ENTRY, "<hash entry>");
    result_ = hash_entry_0(builder_, level_ + 1);
    if (!result_) result_ = hash_entry_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // keyword_identifier compact_colon NLS (array_type_declaration | nested_indexed_assignment | nested_assignment | expression)
  private static boolean hash_entry_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = keyword_identifier(builder_, level_ + 1);
    result_ = result_ && compact_colon(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && hash_entry_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // array_type_declaration | nested_indexed_assignment | nested_assignment | expression
  private static boolean hash_entry_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_0_3")) return false;
    boolean result_;
    result_ = array_type_declaration(builder_, level_ + 1);
    if (!result_) result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  // hash_key (DOUBLE_ARROW | COLON) NLS (array_type_declaration | nested_indexed_assignment | nested_assignment | expression)
  private static boolean hash_entry_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = hash_key(builder_, level_ + 1);
    result_ = result_ && hash_entry_1_1(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && hash_entry_1_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOUBLE_ARROW | COLON
  private static boolean hash_entry_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_1_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, DOUBLE_ARROW);
    if (!result_) result_ = consumeToken(builder_, COLON);
    return result_;
  }

  // array_type_declaration | nested_indexed_assignment | nested_assignment | expression
  private static boolean hash_entry_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_1_3")) return false;
    boolean result_;
    result_ = array_type_declaration(builder_, level_ + 1);
    if (!result_) result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // macro_trivia hash_entry (hash_entry_separator hash_entry)* [macro_trivia COMMA [macro_trivia interleaved_heredoc_bodies]] macro_trivia
  //                    | macro_only_hash_entry_list
  public static boolean hash_entry_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, HASH_ENTRY_LIST, "<hash entry list>");
    result_ = hash_entry_list_0(builder_, level_ + 1);
    if (!result_) result_ = macro_only_hash_entry_list(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // macro_trivia hash_entry (hash_entry_separator hash_entry)* [macro_trivia COMMA [macro_trivia interleaved_heredoc_bodies]] macro_trivia
  private static boolean hash_entry_list_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_list_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_trivia(builder_, level_ + 1);
    result_ = result_ && hash_entry(builder_, level_ + 1);
    result_ = result_ && hash_entry_list_0_2(builder_, level_ + 1);
    result_ = result_ && hash_entry_list_0_3(builder_, level_ + 1);
    result_ = result_ && macro_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (hash_entry_separator hash_entry)*
  private static boolean hash_entry_list_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_list_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!hash_entry_list_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "hash_entry_list_0_2", pos_)) break;
    }
    return true;
  }

  // hash_entry_separator hash_entry
  private static boolean hash_entry_list_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_list_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = hash_entry_separator(builder_, level_ + 1);
    result_ = result_ && hash_entry(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [macro_trivia COMMA [macro_trivia interleaved_heredoc_bodies]]
  private static boolean hash_entry_list_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_list_0_3")) return false;
    hash_entry_list_0_3_0(builder_, level_ + 1);
    return true;
  }

  // macro_trivia COMMA [macro_trivia interleaved_heredoc_bodies]
  private static boolean hash_entry_list_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_list_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && hash_entry_list_0_3_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [macro_trivia interleaved_heredoc_bodies]
  private static boolean hash_entry_list_0_3_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_list_0_3_0_2")) return false;
    hash_entry_list_0_3_0_2_0(builder_, level_ + 1);
    return true;
  }

  // macro_trivia interleaved_heredoc_bodies
  private static boolean hash_entry_list_0_3_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_list_0_3_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_trivia(builder_, level_ + 1);
    result_ = result_ && interleaved_heredoc_bodies(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // macro_trivia COMMA [macro_trivia interleaved_heredoc_bodies] macro_trivia
  //                                | NEWLINE* macro_control (NEWLINE | macro_control)* [COMMA] (NEWLINE | macro_control)*
  static boolean hash_entry_separator(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_separator")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = hash_entry_separator_0(builder_, level_ + 1);
    if (!result_) result_ = hash_entry_separator_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_trivia COMMA [macro_trivia interleaved_heredoc_bodies] macro_trivia
  private static boolean hash_entry_separator_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_separator_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && hash_entry_separator_0_2(builder_, level_ + 1);
    result_ = result_ && macro_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [macro_trivia interleaved_heredoc_bodies]
  private static boolean hash_entry_separator_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_separator_0_2")) return false;
    hash_entry_separator_0_2_0(builder_, level_ + 1);
    return true;
  }

  // macro_trivia interleaved_heredoc_bodies
  private static boolean hash_entry_separator_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_separator_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_trivia(builder_, level_ + 1);
    result_ = result_ && interleaved_heredoc_bodies(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NEWLINE* macro_control (NEWLINE | macro_control)* [COMMA] (NEWLINE | macro_control)*
  private static boolean hash_entry_separator_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_separator_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = hash_entry_separator_1_0(builder_, level_ + 1);
    result_ = result_ && macro_control(builder_, level_ + 1);
    result_ = result_ && hash_entry_separator_1_2(builder_, level_ + 1);
    result_ = result_ && hash_entry_separator_1_3(builder_, level_ + 1);
    result_ = result_ && hash_entry_separator_1_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NEWLINE*
  private static boolean hash_entry_separator_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_separator_1_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!consumeToken(builder_, NEWLINE)) break;
      if (!empty_element_parsed_guard_(builder_, "hash_entry_separator_1_0", pos_)) break;
    }
    return true;
  }

  // (NEWLINE | macro_control)*
  private static boolean hash_entry_separator_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_separator_1_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!hash_entry_separator_1_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "hash_entry_separator_1_2", pos_)) break;
    }
    return true;
  }

  // NEWLINE | macro_control
  private static boolean hash_entry_separator_1_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_separator_1_2_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    return result_;
  }

  // [COMMA]
  private static boolean hash_entry_separator_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_separator_1_3")) return false;
    consumeToken(builder_, COMMA);
    return true;
  }

  // (NEWLINE | macro_control)*
  private static boolean hash_entry_separator_1_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_separator_1_4")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!hash_entry_separator_1_4_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "hash_entry_separator_1_4", pos_)) break;
    }
    return true;
  }

  // NEWLINE | macro_control
  private static boolean hash_entry_separator_1_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_entry_separator_1_4_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // spliced_hash_key | expression
  static boolean hash_key(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_key")) return false;
    boolean result_;
    result_ = spliced_hash_key(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // LBRACE NLS [interleaved_heredoc_bodies NLS] [hash_entry_list] [interleaved_heredoc_bodies] NLS RBRACE [OF type_reference DOUBLE_ARROW type_reference]
  public static boolean hash_literal(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_literal")) return false;
    if (!nextTokenIs(builder_, LBRACE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACE);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && hash_literal_2(builder_, level_ + 1);
    result_ = result_ && hash_literal_3(builder_, level_ + 1);
    result_ = result_ && hash_literal_4(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACE);
    result_ = result_ && hash_literal_7(builder_, level_ + 1);
    exit_section_(builder_, marker_, HASH_LITERAL, result_);
    return result_;
  }

  // [interleaved_heredoc_bodies NLS]
  private static boolean hash_literal_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_literal_2")) return false;
    hash_literal_2_0(builder_, level_ + 1);
    return true;
  }

  // interleaved_heredoc_bodies NLS
  private static boolean hash_literal_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_literal_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = interleaved_heredoc_bodies(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [hash_entry_list]
  private static boolean hash_literal_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_literal_3")) return false;
    hash_entry_list(builder_, level_ + 1);
    return true;
  }

  // [interleaved_heredoc_bodies]
  private static boolean hash_literal_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_literal_4")) return false;
    interleaved_heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  // [OF type_reference DOUBLE_ARROW type_reference]
  private static boolean hash_literal_7(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_literal_7")) return false;
    hash_literal_7_0(builder_, level_ + 1);
    return true;
  }

  // OF type_reference DOUBLE_ARROW type_reference
  private static boolean hash_literal_7_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "hash_literal_7_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, OF);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOUBLE_ARROW);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // heredoc_literal+
  public static boolean heredoc_bodies(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "heredoc_bodies")) return false;
    if (!nextTokenIs(builder_, HEREDOC_START)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = heredoc_literal(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!heredoc_literal(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "heredoc_bodies", pos_)) break;
    }
    exit_section_(builder_, marker_, HEREDOC_BODIES, result_);
    return result_;
  }

  /* ********************************************************** */
  // heredoc_bodies (NLS dot_call_access)*
  public static boolean heredoc_bodies_with_postfix(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "heredoc_bodies_with_postfix")) return false;
    if (!nextTokenIs(builder_, HEREDOC_START)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, HEREDOC_BODIES, null);
    result_ = heredoc_bodies(builder_, level_ + 1);
    result_ = result_ && heredoc_bodies_with_postfix_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (NLS dot_call_access)*
  private static boolean heredoc_bodies_with_postfix_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "heredoc_bodies_with_postfix_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!heredoc_bodies_with_postfix_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "heredoc_bodies_with_postfix_1", pos_)) break;
    }
    return true;
  }

  // NLS dot_call_access
  private static boolean heredoc_bodies_with_postfix_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "heredoc_bodies_with_postfix_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && dot_call_access(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // HEREDOC_START (HEREDOC_CONTENT | STRING_ESCAPE | interpolation_expression)* [HEREDOC_END]
  public static boolean heredoc_literal(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "heredoc_literal")) return false;
    if (!nextTokenIs(builder_, HEREDOC_START)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, HEREDOC_START);
    result_ = result_ && heredoc_literal_1(builder_, level_ + 1);
    result_ = result_ && heredoc_literal_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, HEREDOC_LITERAL, result_);
    return result_;
  }

  // (HEREDOC_CONTENT | STRING_ESCAPE | interpolation_expression)*
  private static boolean heredoc_literal_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "heredoc_literal_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!heredoc_literal_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "heredoc_literal_1", pos_)) break;
    }
    return true;
  }

  // HEREDOC_CONTENT | STRING_ESCAPE | interpolation_expression
  private static boolean heredoc_literal_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "heredoc_literal_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, HEREDOC_CONTENT);
    if (!result_) result_ = consumeToken(builder_, STRING_ESCAPE);
    if (!result_) result_ = interpolation_expression(builder_, level_ + 1);
    return result_;
  }

  // [HEREDOC_END]
  private static boolean heredoc_literal_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "heredoc_literal_2")) return false;
    consumeToken(builder_, HEREDOC_END);
    return true;
  }

  /* ********************************************************** */
  // HEREDOC_START
  static boolean heredoc_marker(PsiBuilder builder_, int level_) {
    return consumeToken(builder_, HEREDOC_START);
  }

  /* ********************************************************** */
  // IF condition [heredoc_bodies] then_clause statement_list elsif_clause* [else_clause] END
  public static boolean if_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "if_statement")) return false;
    if (!nextTokenIs(builder_, IF)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, IF_STATEMENT, null);
    result_ = consumeToken(builder_, IF);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, condition(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, if_statement_2(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, then_clause(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, statement_list(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, if_statement_5(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, if_statement_6(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [heredoc_bodies]
  private static boolean if_statement_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "if_statement_2")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  // elsif_clause*
  private static boolean if_statement_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "if_statement_5")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!elsif_clause(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "if_statement_5", pos_)) break;
    }
    return true;
  }

  // [else_clause]
  private static boolean if_statement_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "if_statement_6")) return false;
    else_clause(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // DOT (IDENTIFIER | keyword_as_method | INSTANCE_VAR | CLASS_VAR | RESPONDS_TO | IS_A | NIL_QUESTION | AS | AS_QUESTION | macro_interpolation | operator_method_name) [&<<isTokenTightAfterPreviousToken>> QUESTION]
  //                            [assign_op NLS expression | call_args [block] | !DOT !LBRACKET !LBRACE !<<isHeredocBodyOpener>> bare_argument_list [block] | !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list | block]
  //                        | DOT LBRACKET argument_list RBRACKET [&<<isTokenTightAfterPreviousToken>> QUESTION] [assign_op expression]
  //                        // Pseudo-method `.!` shorthand (`find(&.!)`); same !LPAREN
  //                        // strictness as bang_suffix.
  //                        | DOT BANG !LPAREN
  //                        | DOT BANG LPAREN NLS RPAREN
  public static boolean implicit_object_call(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call")) return false;
    if (!nextTokenIs(builder_, DOT)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = implicit_object_call_0(builder_, level_ + 1);
    if (!result_) result_ = implicit_object_call_1(builder_, level_ + 1);
    if (!result_) result_ = implicit_object_call_2(builder_, level_ + 1);
    if (!result_) result_ = implicit_object_call_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, IMPLICIT_OBJECT_CALL, result_);
    return result_;
  }

  // DOT (IDENTIFIER | keyword_as_method | INSTANCE_VAR | CLASS_VAR | RESPONDS_TO | IS_A | NIL_QUESTION | AS | AS_QUESTION | macro_interpolation | operator_method_name) [&<<isTokenTightAfterPreviousToken>> QUESTION]
  //                            [assign_op NLS expression | call_args [block] | !DOT !LBRACKET !LBRACE !<<isHeredocBodyOpener>> bare_argument_list [block] | !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list | block]
  private static boolean implicit_object_call_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOT);
    result_ = result_ && implicit_object_call_0_1(builder_, level_ + 1);
    result_ = result_ && implicit_object_call_0_2(builder_, level_ + 1);
    result_ = result_ && implicit_object_call_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | keyword_as_method | INSTANCE_VAR | CLASS_VAR | RESPONDS_TO | IS_A | NIL_QUESTION | AS | AS_QUESTION | macro_interpolation | operator_method_name
  private static boolean implicit_object_call_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_as_method(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, INSTANCE_VAR);
    if (!result_) result_ = consumeToken(builder_, CLASS_VAR);
    if (!result_) result_ = consumeToken(builder_, RESPONDS_TO);
    if (!result_) result_ = consumeToken(builder_, IS_A);
    if (!result_) result_ = consumeToken(builder_, NIL_QUESTION);
    if (!result_) result_ = consumeToken(builder_, AS);
    if (!result_) result_ = consumeToken(builder_, AS_QUESTION);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    if (!result_) result_ = operator_method_name(builder_, level_ + 1);
    return result_;
  }

  // [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean implicit_object_call_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_2")) return false;
    implicit_object_call_0_2_0(builder_, level_ + 1);
    return true;
  }

  // &<<isTokenTightAfterPreviousToken>> QUESTION
  private static boolean implicit_object_call_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = implicit_object_call_0_2_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, QUESTION);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean implicit_object_call_0_2_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_2_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [assign_op NLS expression | call_args [block] | !DOT !LBRACKET !LBRACE !<<isHeredocBodyOpener>> bare_argument_list [block] | !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list | block]
  private static boolean implicit_object_call_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3")) return false;
    implicit_object_call_0_3_0(builder_, level_ + 1);
    return true;
  }

  // assign_op NLS expression | call_args [block] | !DOT !LBRACKET !LBRACE !<<isHeredocBodyOpener>> bare_argument_list [block] | !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list | block
  private static boolean implicit_object_call_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = implicit_object_call_0_3_0_0(builder_, level_ + 1);
    if (!result_) result_ = implicit_object_call_0_3_0_1(builder_, level_ + 1);
    if (!result_) result_ = implicit_object_call_0_3_0_2(builder_, level_ + 1);
    if (!result_) result_ = implicit_object_call_0_3_0_3(builder_, level_ + 1);
    if (!result_) result_ = block(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // assign_op NLS expression
  private static boolean implicit_object_call_0_3_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = assign_op(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // call_args [block]
  private static boolean implicit_object_call_0_3_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = call_args(builder_, level_ + 1);
    result_ = result_ && implicit_object_call_0_3_0_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [block]
  private static boolean implicit_object_call_0_3_0_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0_1_1")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // !DOT !LBRACKET !LBRACE !<<isHeredocBodyOpener>> bare_argument_list [block]
  private static boolean implicit_object_call_0_3_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = implicit_object_call_0_3_0_2_0(builder_, level_ + 1);
    result_ = result_ && implicit_object_call_0_3_0_2_1(builder_, level_ + 1);
    result_ = result_ && implicit_object_call_0_3_0_2_2(builder_, level_ + 1);
    result_ = result_ && implicit_object_call_0_3_0_2_3(builder_, level_ + 1);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    result_ = result_ && implicit_object_call_0_3_0_2_5(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !DOT
  private static boolean implicit_object_call_0_3_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACKET
  private static boolean implicit_object_call_0_3_0_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0_2_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACKET);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACE
  private static boolean implicit_object_call_0_3_0_2_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0_2_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isHeredocBodyOpener>>
  private static boolean implicit_object_call_0_3_0_2_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0_2_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isHeredocBodyOpener(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [block]
  private static boolean implicit_object_call_0_3_0_2_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0_2_5")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list
  private static boolean implicit_object_call_0_3_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = implicit_object_call_0_3_0_3_0(builder_, level_ + 1);
    result_ = result_ && array_literal(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean implicit_object_call_0_3_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_0_3_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // DOT LBRACKET argument_list RBRACKET [&<<isTokenTightAfterPreviousToken>> QUESTION] [assign_op expression]
  private static boolean implicit_object_call_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, DOT, LBRACKET);
    result_ = result_ && argument_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    result_ = result_ && implicit_object_call_1_4(builder_, level_ + 1);
    result_ = result_ && implicit_object_call_1_5(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean implicit_object_call_1_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_1_4")) return false;
    implicit_object_call_1_4_0(builder_, level_ + 1);
    return true;
  }

  // &<<isTokenTightAfterPreviousToken>> QUESTION
  private static boolean implicit_object_call_1_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_1_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = implicit_object_call_1_4_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, QUESTION);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean implicit_object_call_1_4_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_1_4_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [assign_op expression]
  private static boolean implicit_object_call_1_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_1_5")) return false;
    implicit_object_call_1_5_0(builder_, level_ + 1);
    return true;
  }

  // assign_op expression
  private static boolean implicit_object_call_1_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_1_5_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = assign_op(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOT BANG !LPAREN
  private static boolean implicit_object_call_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, DOT, BANG);
    result_ = result_ && implicit_object_call_2_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !LPAREN
  private static boolean implicit_object_call_2_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_2_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LPAREN);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // DOT BANG LPAREN NLS RPAREN
  private static boolean implicit_object_call_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_object_call_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, DOT, BANG, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // DOT operator_method_name (call_args [block] | NLS expression)
  static boolean implicit_when_comparison(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_when_comparison")) return false;
    if (!nextTokenIs(builder_, DOT)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOT);
    result_ = result_ && operator_method_name(builder_, level_ + 1);
    result_ = result_ && implicit_when_comparison_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // call_args [block] | NLS expression
  private static boolean implicit_when_comparison_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_when_comparison_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = implicit_when_comparison_2_0(builder_, level_ + 1);
    if (!result_) result_ = implicit_when_comparison_2_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // call_args [block]
  private static boolean implicit_when_comparison_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_when_comparison_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = call_args(builder_, level_ + 1);
    result_ = result_ && implicit_when_comparison_2_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [block]
  private static boolean implicit_when_comparison_2_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_when_comparison_2_0_1")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // NLS expression
  private static boolean implicit_when_comparison_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "implicit_when_comparison_2_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // IN expression_list [IF condition] then_clause statement_list
  public static boolean in_clause(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "in_clause")) return false;
    if (!nextTokenIs(builder_, IN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, IN);
    result_ = result_ && expression_list(builder_, level_ + 1);
    result_ = result_ && in_clause_2(builder_, level_ + 1);
    result_ = result_ && then_clause(builder_, level_ + 1);
    result_ = result_ && statement_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, IN_CLAUSE, result_);
    return result_;
  }

  // [IF condition]
  private static boolean in_clause_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "in_clause_2")) return false;
    in_clause_2_0(builder_, level_ + 1);
    return true;
  }

  // IF condition
  private static boolean in_clause_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "in_clause_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, IF);
    result_ = result_ && condition(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // INCLUDE type_reference
  public static boolean include_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "include_statement")) return false;
    if (!nextTokenIs(builder_, INCLUDE)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, INCLUDE_STATEMENT, null);
    result_ = consumeToken(builder_, INCLUDE);
    pinned_ = result_; // pin = 1
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // indexed_assignment_target (LBRACKET indexed_assignment_index RBRACKET)+ assign_op NLS (indexed_assignment | nested_assignment | expression) [postfix_modifier] [heredoc_bodies]
  public static boolean indexed_assignment(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "indexed_assignment")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, INDEXED_ASSIGNMENT, "<indexed assignment>");
    result_ = indexed_assignment_target(builder_, level_ + 1);
    result_ = result_ && indexed_assignment_1(builder_, level_ + 1);
    result_ = result_ && assign_op(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && indexed_assignment_4(builder_, level_ + 1);
    result_ = result_ && indexed_assignment_5(builder_, level_ + 1);
    result_ = result_ && indexed_assignment_6(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (LBRACKET indexed_assignment_index RBRACKET)+
  private static boolean indexed_assignment_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "indexed_assignment_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = indexed_assignment_1_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!indexed_assignment_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "indexed_assignment_1", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LBRACKET indexed_assignment_index RBRACKET
  private static boolean indexed_assignment_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "indexed_assignment_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACKET);
    result_ = result_ && indexed_assignment_index(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // indexed_assignment | nested_assignment | expression
  private static boolean indexed_assignment_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "indexed_assignment_4")) return false;
    boolean result_;
    result_ = indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  // [postfix_modifier]
  private static boolean indexed_assignment_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "indexed_assignment_5")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  // [heredoc_bodies]
  private static boolean indexed_assignment_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "indexed_assignment_6")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // assignment | argument_list
  static boolean indexed_assignment_index(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "indexed_assignment_index")) return false;
    boolean result_;
    result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = argument_list(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // (grouped_expression | assignment_target) dot_call_access*
  static boolean indexed_assignment_target(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "indexed_assignment_target")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = indexed_assignment_target_0(builder_, level_ + 1);
    result_ = result_ && indexed_assignment_target_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // grouped_expression | assignment_target
  private static boolean indexed_assignment_target_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "indexed_assignment_target_0")) return false;
    boolean result_;
    result_ = grouped_expression(builder_, level_ + 1);
    if (!result_) result_ = assignment_target(builder_, level_ + 1);
    return result_;
  }

  // dot_call_access*
  private static boolean indexed_assignment_target_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "indexed_assignment_target_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!dot_call_access(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "indexed_assignment_target_1", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // INSTANCE_ALIGNOF LPAREN NLS type_reference NLS RPAREN
  public static boolean instance_alignof_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "instance_alignof_expression")) return false;
    if (!nextTokenIs(builder_, INSTANCE_ALIGNOF)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, INSTANCE_ALIGNOF_EXPRESSION, null);
    result_ = consumeTokens(builder_, 1, INSTANCE_ALIGNOF, LPAREN);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, type_reference(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, RPAREN) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // INSTANCE_SIZEOF LPAREN NLS type_reference NLS RPAREN
  public static boolean instance_sizeof_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "instance_sizeof_expression")) return false;
    if (!nextTokenIs(builder_, INSTANCE_SIZEOF)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, INSTANCE_SIZEOF_EXPRESSION, null);
    result_ = consumeTokens(builder_, 1, INSTANCE_SIZEOF, LPAREN);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, type_reference(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, RPAREN) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // INSTANCE_VAR
  //                       | AT macro_interpolation [IDENTIFIER]
  public static boolean instance_var_access(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "instance_var_access")) return false;
    if (!nextTokenIs(builder_, "<instance var access>", AT, INSTANCE_VAR)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, INSTANCE_VAR_ACCESS, "<instance var access>");
    result_ = consumeToken(builder_, INSTANCE_VAR);
    if (!result_) result_ = instance_var_access_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // AT macro_interpolation [IDENTIFIER]
  private static boolean instance_var_access_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "instance_var_access_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, AT);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    result_ = result_ && instance_var_access_1_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [IDENTIFIER]
  private static boolean instance_var_access_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "instance_var_access_1_2")) return false;
    consumeToken(builder_, IDENTIFIER);
    return true;
  }

  /* ********************************************************** */
  // (&<<isHeredocBodyOpener>> heredoc_literal)+
  public static boolean interleaved_heredoc_bodies(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "interleaved_heredoc_bodies")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, HEREDOC_BODIES, "<interleaved heredoc bodies>");
    result_ = interleaved_heredoc_bodies_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!interleaved_heredoc_bodies_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "interleaved_heredoc_bodies", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // &<<isHeredocBodyOpener>> heredoc_literal
  private static boolean interleaved_heredoc_bodies_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "interleaved_heredoc_bodies_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = interleaved_heredoc_bodies_0_0(builder_, level_ + 1);
    result_ = result_ && heredoc_literal(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isHeredocBodyOpener>>
  private static boolean interleaved_heredoc_bodies_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "interleaved_heredoc_bodies_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isHeredocBodyOpener(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // STRING_INTERPOLATION_BEGIN (assignment | expression [postfix_modifier]) STRING_INTERPOLATION_END
  static boolean interpolation_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "interpolation_expression")) return false;
    if (!nextTokenIs(builder_, STRING_INTERPOLATION_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, STRING_INTERPOLATION_BEGIN);
    result_ = result_ && interpolation_expression_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, STRING_INTERPOLATION_END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // assignment | expression [postfix_modifier]
  private static boolean interpolation_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "interpolation_expression_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = interpolation_expression_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // expression [postfix_modifier]
  private static boolean interpolation_expression_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "interpolation_expression_1_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = expression(builder_, level_ + 1);
    result_ = result_ && interpolation_expression_1_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [postfix_modifier]
  private static boolean interpolation_expression_1_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "interpolation_expression_1_1_1")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // keyword_identifier
  //                              | PLUS | MINUS | STAR | SLASH | PERCENT | DOUBLE_STAR
  //                              | WRAP_PLUS | WRAP_MINUS | WRAP_STAR | WRAP_DOUBLE_STAR
  //                              | EQ | NEQ | CASE_EQ | MATCH_OP | BANG_TILDE | LT | GT | LTE | GTE | SPACESHIP
  //                             | LSHIFT | RSHIFT | AMPERSAND | PIPE | CARET | TILDE
  //                             | DOUBLE_SLASH
  static boolean keyword_as_method(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "keyword_as_method")) return false;
    boolean result_;
    result_ = keyword_identifier(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, PLUS);
    if (!result_) result_ = consumeToken(builder_, MINUS);
    if (!result_) result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, SLASH);
    if (!result_) result_ = consumeToken(builder_, PERCENT);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_STAR);
    if (!result_) result_ = consumeToken(builder_, WRAP_PLUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_MINUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_STAR);
    if (!result_) result_ = consumeToken(builder_, WRAP_DOUBLE_STAR);
    if (!result_) result_ = consumeToken(builder_, EQ);
    if (!result_) result_ = consumeToken(builder_, NEQ);
    if (!result_) result_ = consumeToken(builder_, CASE_EQ);
    if (!result_) result_ = consumeToken(builder_, MATCH_OP);
    if (!result_) result_ = consumeToken(builder_, BANG_TILDE);
    if (!result_) result_ = consumeToken(builder_, LT);
    if (!result_) result_ = consumeToken(builder_, GT);
    if (!result_) result_ = consumeToken(builder_, LTE);
    if (!result_) result_ = consumeToken(builder_, GTE);
    if (!result_) result_ = consumeToken(builder_, SPACESHIP);
    if (!result_) result_ = consumeToken(builder_, LSHIFT);
    if (!result_) result_ = consumeToken(builder_, RSHIFT);
    if (!result_) result_ = consumeToken(builder_, AMPERSAND);
    if (!result_) result_ = consumeToken(builder_, PIPE);
    if (!result_) result_ = consumeToken(builder_, CARET);
    if (!result_) result_ = consumeToken(builder_, TILDE);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_SLASH);
    return result_;
  }

  /* ********************************************************** */
  // ABSTRACT | ALIAS | ALIGNOF | ANNOTATION | AS | AS_QUESTION | ASM
  //                              | BEGIN | BREAK
  //                              | CASE | CLASS
  //                              | DEF | DO
  //                              | ELSE | ELSIF | END | ENSURE | ENUM | EXTEND
  //                              | FALSE | FOR | FORALL | FUN
  //                              | IF | IN | INCLUDE | INSTANCE_ALIGNOF | INSTANCE_SIZEOF | IS_A
  //                              | LIB
  //                              | MACRO | MODULE
  //                              | NEXT | NIL | NIL_QUESTION
  //                              | OF | OFFSETOF | OUT
  //                              | POINTEROF | PREVIOUS_DEF | PRIVATE | PROTECTED
  //                              | REQUIRE | RESCUE | RESPONDS_TO | RETURN
  //                              | SELECT | SELF | SIZEOF | STRUCT | SUPER
  //                              | THEN | TRUE | TYPEOF
  //                              | UNINITIALIZED | UNION | UNLESS | UNTIL
  //                              | VERBATIM
  //                              | WHEN | WHILE | WITH
  //                              | YIELD
  static boolean keyword_identifier(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "keyword_identifier")) return false;
    boolean result_;
    result_ = consumeToken(builder_, ABSTRACT);
    if (!result_) result_ = consumeToken(builder_, ALIAS);
    if (!result_) result_ = consumeToken(builder_, ALIGNOF);
    if (!result_) result_ = consumeToken(builder_, ANNOTATION);
    if (!result_) result_ = consumeToken(builder_, AS);
    if (!result_) result_ = consumeToken(builder_, AS_QUESTION);
    if (!result_) result_ = consumeToken(builder_, ASM);
    if (!result_) result_ = consumeToken(builder_, BEGIN);
    if (!result_) result_ = consumeToken(builder_, BREAK);
    if (!result_) result_ = consumeToken(builder_, CASE);
    if (!result_) result_ = consumeToken(builder_, CLASS);
    if (!result_) result_ = consumeToken(builder_, DEF);
    if (!result_) result_ = consumeToken(builder_, DO);
    if (!result_) result_ = consumeToken(builder_, ELSE);
    if (!result_) result_ = consumeToken(builder_, ELSIF);
    if (!result_) result_ = consumeToken(builder_, END);
    if (!result_) result_ = consumeToken(builder_, ENSURE);
    if (!result_) result_ = consumeToken(builder_, ENUM);
    if (!result_) result_ = consumeToken(builder_, EXTEND);
    if (!result_) result_ = consumeToken(builder_, FALSE);
    if (!result_) result_ = consumeToken(builder_, FOR);
    if (!result_) result_ = consumeToken(builder_, FORALL);
    if (!result_) result_ = consumeToken(builder_, FUN);
    if (!result_) result_ = consumeToken(builder_, IF);
    if (!result_) result_ = consumeToken(builder_, IN);
    if (!result_) result_ = consumeToken(builder_, INCLUDE);
    if (!result_) result_ = consumeToken(builder_, INSTANCE_ALIGNOF);
    if (!result_) result_ = consumeToken(builder_, INSTANCE_SIZEOF);
    if (!result_) result_ = consumeToken(builder_, IS_A);
    if (!result_) result_ = consumeToken(builder_, LIB);
    if (!result_) result_ = consumeToken(builder_, MACRO);
    if (!result_) result_ = consumeToken(builder_, MODULE);
    if (!result_) result_ = consumeToken(builder_, NEXT);
    if (!result_) result_ = consumeToken(builder_, NIL);
    if (!result_) result_ = consumeToken(builder_, NIL_QUESTION);
    if (!result_) result_ = consumeToken(builder_, OF);
    if (!result_) result_ = consumeToken(builder_, OFFSETOF);
    if (!result_) result_ = consumeToken(builder_, OUT);
    if (!result_) result_ = consumeToken(builder_, POINTEROF);
    if (!result_) result_ = consumeToken(builder_, PREVIOUS_DEF);
    if (!result_) result_ = consumeToken(builder_, PRIVATE);
    if (!result_) result_ = consumeToken(builder_, PROTECTED);
    if (!result_) result_ = consumeToken(builder_, REQUIRE);
    if (!result_) result_ = consumeToken(builder_, RESCUE);
    if (!result_) result_ = consumeToken(builder_, RESPONDS_TO);
    if (!result_) result_ = consumeToken(builder_, RETURN);
    if (!result_) result_ = consumeToken(builder_, SELECT);
    if (!result_) result_ = consumeToken(builder_, SELF);
    if (!result_) result_ = consumeToken(builder_, SIZEOF);
    if (!result_) result_ = consumeToken(builder_, STRUCT);
    if (!result_) result_ = consumeToken(builder_, SUPER);
    if (!result_) result_ = consumeToken(builder_, THEN);
    if (!result_) result_ = consumeToken(builder_, TRUE);
    if (!result_) result_ = consumeToken(builder_, TYPEOF);
    if (!result_) result_ = consumeToken(builder_, UNINITIALIZED);
    if (!result_) result_ = consumeToken(builder_, UNION);
    if (!result_) result_ = consumeToken(builder_, UNLESS);
    if (!result_) result_ = consumeToken(builder_, UNTIL);
    if (!result_) result_ = consumeToken(builder_, VERBATIM);
    if (!result_) result_ = consumeToken(builder_, WHEN);
    if (!result_) result_ = consumeToken(builder_, WHILE);
    if (!result_) result_ = consumeToken(builder_, WITH);
    if (!result_) result_ = consumeToken(builder_, YIELD);
    return result_;
  }

  /* ********************************************************** */
  // OF | UNION | UNINITIALIZED | FORALL | PREVIOUS_DEF | WHEN | FOR
  static boolean keyword_parameter_name(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "keyword_parameter_name")) return false;
    boolean result_;
    result_ = consumeToken(builder_, OF);
    if (!result_) result_ = consumeToken(builder_, UNION);
    if (!result_) result_ = consumeToken(builder_, UNINITIALIZED);
    if (!result_) result_ = consumeToken(builder_, FORALL);
    if (!result_) result_ = consumeToken(builder_, PREVIOUS_DEF);
    if (!result_) result_ = consumeToken(builder_, WHEN);
    if (!result_) result_ = consumeToken(builder_, FOR);
    return result_;
  }

  /* ********************************************************** */
  // OF | UNION | UNINITIALIZED | FORALL | PREVIOUS_DEF | OUT | FOR
  static boolean keyword_variable(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "keyword_variable")) return false;
    boolean result_;
    result_ = consumeToken(builder_, OF);
    if (!result_) result_ = consumeToken(builder_, UNION);
    if (!result_) result_ = consumeToken(builder_, UNINITIALIZED);
    if (!result_) result_ = consumeToken(builder_, FORALL);
    if (!result_) result_ = consumeToken(builder_, PREVIOUS_DEF);
    if (!result_) result_ = consumeToken(builder_, OUT);
    if (!result_) result_ = consumeToken(builder_, FOR);
    return result_;
  }

  /* ********************************************************** */
  // OF | UNION | FORALL | PREVIOUS_DEF | OUT | WHEN | FOR
  static boolean keyword_variable_value(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "keyword_variable_value")) return false;
    boolean result_;
    result_ = consumeToken(builder_, OF);
    if (!result_) result_ = consumeToken(builder_, UNION);
    if (!result_) result_ = consumeToken(builder_, FORALL);
    if (!result_) result_ = consumeToken(builder_, PREVIOUS_DEF);
    if (!result_) result_ = consumeToken(builder_, OUT);
    if (!result_) result_ = consumeToken(builder_, WHEN);
    if (!result_) result_ = consumeToken(builder_, FOR);
    return result_;
  }

  /* ********************************************************** */
  // lib_member*
  public static boolean lib_body(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_body")) return false;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, LIB_BODY, "<lib body>");
    while (true) {
      int pos_ = current_position_(builder_);
      if (!lib_member(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "lib_body", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, true, false, null);
    return true;
  }

  /* ********************************************************** */
  // LIB CONSTANT lib_outer_body END
  public static boolean lib_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_definition")) return false;
    if (!nextTokenIs(builder_, LIB)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, LIB_DEFINITION, null);
    result_ = consumeTokens(builder_, 1, LIB, CONSTANT);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, lib_outer_body(builder_, level_ + 1));
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // IDENTIFIER | CONSTANT | keyword_identifier | string_expression
  static boolean lib_external_symbol(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_external_symbol")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    if (!result_) result_ = string_expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // GLOBAL_VAR [ASSIGN lib_external_symbol] COLON type_reference
  public static boolean lib_external_var(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_external_var")) return false;
    if (!nextTokenIs(builder_, GLOBAL_VAR)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, GLOBAL_VAR);
    result_ = result_ && lib_external_var_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, LIB_EXTERNAL_VAR, result_);
    return result_;
  }

  // [ASSIGN lib_external_symbol]
  private static boolean lib_external_var_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_external_var_1")) return false;
    lib_external_var_1_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN lib_external_symbol
  private static boolean lib_external_var_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_external_var_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && lib_external_symbol(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // DOT IDENTIFIER
  public static boolean lib_external_var_access(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_external_var_access")) return false;
    if (!nextTokenIs(builder_, DOT)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, DOT, IDENTIFIER);
    exit_section_(builder_, marker_, DOT_CALL_ACCESS, result_);
    return result_;
  }

  /* ********************************************************** */
  // lib_field_name (COMMA NLS lib_field_name)* COLON type_reference
  public static boolean lib_field(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_field")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, LIB_FIELD, "<lib field>");
    result_ = lib_field_name(builder_, level_ + 1);
    result_ = result_ && lib_field_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (COMMA NLS lib_field_name)*
  private static boolean lib_field_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_field_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!lib_field_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "lib_field_1", pos_)) break;
    }
    return true;
  }

  // COMMA NLS lib_field_name
  private static boolean lib_field_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_field_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && lib_field_name(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // IDENTIFIER | keyword_identifier
  static boolean lib_field_name(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_field_name")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // (STRING_LITERAL | STRING_ESCAPE)+
  public static boolean lib_fun_external_string(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_external_string")) return false;
    if (!nextTokenIs(builder_, "<lib fun external string>", STRING_ESCAPE, STRING_LITERAL)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, STRING_EXPRESSION, "<lib fun external string>");
    result_ = lib_fun_external_string_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!lib_fun_external_string_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "lib_fun_external_string", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // STRING_LITERAL | STRING_ESCAPE
  private static boolean lib_fun_external_string_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_external_string_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, STRING_LITERAL);
    if (!result_) result_ = consumeToken(builder_, STRING_ESCAPE);
    return result_;
  }

  /* ********************************************************** */
  // macro_spliced_name | IDENTIFIER | CONSTANT | keyword_identifier | lib_fun_external_string
  static boolean lib_fun_external_symbol(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_external_symbol")) return false;
    boolean result_;
    result_ = macro_spliced_name(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    if (!result_) result_ = lib_fun_external_string(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // keyword_identifier COLON type_reference
  public static boolean lib_fun_keyword_parameter(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_keyword_parameter")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, PARAMETER, "<lib fun keyword parameter>");
    result_ = keyword_identifier(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // macro_spliced_name | IDENTIFIER | CONSTANT | keyword_identifier
  static boolean lib_fun_name(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_name")) return false;
    boolean result_;
    result_ = macro_spliced_name(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // bare_splat_separator | DOTDOTDOT | lib_fun_keyword_parameter | parameter | lib_fun_unnamed_parameter
  static boolean lib_fun_parameter_item(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_parameter_item")) return false;
    boolean result_;
    result_ = bare_splat_separator(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, DOTDOTDOT);
    if (!result_) result_ = lib_fun_keyword_parameter(builder_, level_ + 1);
    if (!result_) result_ = parameter(builder_, level_ + 1);
    if (!result_) result_ = lib_fun_unnamed_parameter(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // [lib_fun_parameter_item (COMMA NLS lib_fun_parameter_item)* [COMMA]]
  public static boolean lib_fun_parameter_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_parameter_list")) return false;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, PARAMETER_LIST, "<lib fun parameter list>");
    lib_fun_parameter_list_0(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, true, false, null);
    return true;
  }

  // lib_fun_parameter_item (COMMA NLS lib_fun_parameter_item)* [COMMA]
  private static boolean lib_fun_parameter_list_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_parameter_list_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = lib_fun_parameter_item(builder_, level_ + 1);
    result_ = result_ && lib_fun_parameter_list_0_1(builder_, level_ + 1);
    result_ = result_ && lib_fun_parameter_list_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA NLS lib_fun_parameter_item)*
  private static boolean lib_fun_parameter_list_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_parameter_list_0_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!lib_fun_parameter_list_0_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "lib_fun_parameter_list_0_1", pos_)) break;
    }
    return true;
  }

  // COMMA NLS lib_fun_parameter_item
  private static boolean lib_fun_parameter_list_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_parameter_list_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && lib_fun_parameter_item(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COMMA]
  private static boolean lib_fun_parameter_list_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_parameter_list_0_2")) return false;
    consumeToken(builder_, COMMA);
    return true;
  }

  /* ********************************************************** */
  // LPAREN type_reference (COMMA type_reference)* RPAREN ARROW [type_union]
  //                                     | type_union
  static boolean lib_fun_unnamed_parameter(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_unnamed_parameter")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = lib_fun_unnamed_parameter_0(builder_, level_ + 1);
    if (!result_) result_ = type_union(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LPAREN type_reference (COMMA type_reference)* RPAREN ARROW [type_union]
  private static boolean lib_fun_unnamed_parameter_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_unnamed_parameter_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && lib_fun_unnamed_parameter_0_2(builder_, level_ + 1);
    result_ = result_ && consumeTokens(builder_, 0, RPAREN, ARROW);
    result_ = result_ && lib_fun_unnamed_parameter_0_5(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA type_reference)*
  private static boolean lib_fun_unnamed_parameter_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_unnamed_parameter_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!lib_fun_unnamed_parameter_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "lib_fun_unnamed_parameter_0_2", pos_)) break;
    }
    return true;
  }

  // COMMA type_reference
  private static boolean lib_fun_unnamed_parameter_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_unnamed_parameter_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [type_union]
  private static boolean lib_fun_unnamed_parameter_0_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_fun_unnamed_parameter_0_5")) return false;
    type_union(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // NEWLINE | SEMICOLON | annotation_usage | macro_control | macro_control_escaped | macro_interpolation | macro_interpolation_escaped | constant_assignment | fun_definition | type_alias_lib | lib_type_alias | lib_struct_definition | lib_union_definition | enum_definition | lib_external_var | lib_field | <<recoverClassMember>>
  static boolean lib_member(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_member")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    if (!result_) result_ = annotation_usage(builder_, level_ + 1);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    if (!result_) result_ = macro_control_escaped(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_escaped(builder_, level_ + 1);
    if (!result_) result_ = constant_assignment(builder_, level_ + 1);
    if (!result_) result_ = fun_definition(builder_, level_ + 1);
    if (!result_) result_ = type_alias_lib(builder_, level_ + 1);
    if (!result_) result_ = lib_type_alias(builder_, level_ + 1);
    if (!result_) result_ = lib_struct_definition(builder_, level_ + 1);
    if (!result_) result_ = lib_union_definition(builder_, level_ + 1);
    if (!result_) result_ = enum_definition(builder_, level_ + 1);
    if (!result_) result_ = lib_external_var(builder_, level_ + 1);
    if (!result_) result_ = lib_field(builder_, level_ + 1);
    if (!result_) result_ = recoverClassMember(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // lib_outer_member*
  public static boolean lib_outer_body(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_outer_body")) return false;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, LIB_BODY, "<lib outer body>");
    while (true) {
      int pos_ = current_position_(builder_);
      if (!lib_outer_member(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "lib_outer_body", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, true, false, null);
    return true;
  }

  /* ********************************************************** */
  // NEWLINE | SEMICOLON | annotation_usage | macro_control | macro_control_escaped | macro_interpolation | macro_interpolation_escaped | constant_assignment | fun_definition | type_alias_lib | lib_type_alias | lib_struct_definition | lib_union_definition | enum_definition | lib_external_var | <<recoverClassMember>>
  static boolean lib_outer_member(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_outer_member")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    if (!result_) result_ = annotation_usage(builder_, level_ + 1);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    if (!result_) result_ = macro_control_escaped(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_escaped(builder_, level_ + 1);
    if (!result_) result_ = constant_assignment(builder_, level_ + 1);
    if (!result_) result_ = fun_definition(builder_, level_ + 1);
    if (!result_) result_ = type_alias_lib(builder_, level_ + 1);
    if (!result_) result_ = lib_type_alias(builder_, level_ + 1);
    if (!result_) result_ = lib_struct_definition(builder_, level_ + 1);
    if (!result_) result_ = lib_union_definition(builder_, level_ + 1);
    if (!result_) result_ = enum_definition(builder_, level_ + 1);
    if (!result_) result_ = lib_external_var(builder_, level_ + 1);
    if (!result_) result_ = recoverClassMember(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // lib_struct_member*
  public static boolean lib_struct_body(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_struct_body")) return false;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, LIB_BODY, "<lib struct body>");
    while (true) {
      int pos_ = current_position_(builder_);
      if (!lib_struct_member(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "lib_struct_body", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, true, false, null);
    return true;
  }

  /* ********************************************************** */
  // STRUCT CONSTANT lib_struct_body END
  public static boolean lib_struct_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_struct_definition")) return false;
    if (!nextTokenIs(builder_, STRUCT)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, STRUCT, CONSTANT);
    result_ = result_ && lib_struct_body(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, END);
    exit_section_(builder_, marker_, LIB_STRUCT_DEFINITION, result_);
    return result_;
  }

  /* ********************************************************** */
  // NEWLINE | SEMICOLON | include_statement | macro_control | macro_control_escaped | macro_interpolation | macro_interpolation_escaped | lib_field | <<recoverClassMember>>
  static boolean lib_struct_member(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_struct_member")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    if (!result_) result_ = include_statement(builder_, level_ + 1);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    if (!result_) result_ = macro_control_escaped(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_escaped(builder_, level_ + 1);
    if (!result_) result_ = lib_field(builder_, level_ + 1);
    if (!result_) result_ = recoverClassMember(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // IDENTIFIER CONSTANT ASSIGN type_reference
  public static boolean lib_type_alias(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_type_alias")) return false;
    if (!nextTokenIs(builder_, IDENTIFIER)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, IDENTIFIER, CONSTANT, ASSIGN);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, LIB_TYPE_ALIAS, result_);
    return result_;
  }

  /* ********************************************************** */
  // lib_union_member*
  public static boolean lib_union_body(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_union_body")) return false;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, LIB_BODY, "<lib union body>");
    while (true) {
      int pos_ = current_position_(builder_);
      if (!lib_union_member(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "lib_union_body", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, true, false, null);
    return true;
  }

  /* ********************************************************** */
  // UNION CONSTANT lib_union_body END
  public static boolean lib_union_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_union_definition")) return false;
    if (!nextTokenIs(builder_, UNION)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, UNION, CONSTANT);
    result_ = result_ && lib_union_body(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, END);
    exit_section_(builder_, marker_, LIB_UNION_DEFINITION, result_);
    return result_;
  }

  /* ********************************************************** */
  // NEWLINE | SEMICOLON | macro_control | macro_control_escaped | macro_interpolation | macro_interpolation_escaped | lib_field | <<recoverClassMember>>
  static boolean lib_union_member(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lib_union_member")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    if (!result_) result_ = macro_control_escaped(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_escaped(builder_, level_ + 1);
    if (!result_) result_ = lib_field(builder_, level_ + 1);
    if (!result_) result_ = recoverClassMember(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // macro_spliced_literal
  //                   | INTEGER_LITERAL
  //                   | FLOAT_LITERAL
  //                   | CHAR_LITERAL
  //                   | string_expression
  //                   | symbol_string_expression
  //                   | SYMBOL_LITERAL
  //                   | operator_symbol
  //                   | regex_expression
  //                   | command_expression
  //                   | NIL
  //                   | NIL_QUESTION
  //                   | TRUE
  //                   | FALSE
  //                   | SELF
  //                   | SUPER
  //                   | PREVIOUS_DEF
  //                   | heredoc_marker
  //                   | percent_literal+
  static boolean literal(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "literal")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_spliced_literal(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, INTEGER_LITERAL);
    if (!result_) result_ = consumeToken(builder_, FLOAT_LITERAL);
    if (!result_) result_ = consumeToken(builder_, CHAR_LITERAL);
    if (!result_) result_ = string_expression(builder_, level_ + 1);
    if (!result_) result_ = symbol_string_expression(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, SYMBOL_LITERAL);
    if (!result_) result_ = operator_symbol(builder_, level_ + 1);
    if (!result_) result_ = regex_expression(builder_, level_ + 1);
    if (!result_) result_ = command_expression(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, NIL);
    if (!result_) result_ = consumeToken(builder_, NIL_QUESTION);
    if (!result_) result_ = consumeToken(builder_, TRUE);
    if (!result_) result_ = consumeToken(builder_, FALSE);
    if (!result_) result_ = consumeToken(builder_, SELF);
    if (!result_) result_ = consumeToken(builder_, SUPER);
    if (!result_) result_ = consumeToken(builder_, PREVIOUS_DEF);
    if (!result_) result_ = heredoc_marker(builder_, level_ + 1);
    if (!result_) result_ = literal_18(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // percent_literal+
  private static boolean literal_18(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "literal_18")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = percent_literal(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!percent_literal(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "literal_18", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // grouped_expression bare_postfix_op+
  public static boolean loose_grouped_postfix_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "loose_grouped_postfix_argument")) return false;
    if (!nextTokenIs(builder_, LPAREN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = grouped_expression(builder_, level_ + 1);
    result_ = result_ && loose_grouped_postfix_argument_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, BARE_ARGUMENT, result_);
    return result_;
  }

  // bare_postfix_op+
  private static boolean loose_grouped_postfix_argument_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "loose_grouped_postfix_argument_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_postfix_op(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!bare_postfix_op(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "loose_grouped_postfix_argument_1", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // loose_grouped_postfix_argument (macro_argument_trivia COMMA macro_argument_trivia bare_argument)+ [COMMA macro_argument_trivia]
  public static boolean loose_grouped_postfix_argument_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "loose_grouped_postfix_argument_list")) return false;
    if (!nextTokenIs(builder_, LPAREN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = loose_grouped_postfix_argument(builder_, level_ + 1);
    result_ = result_ && loose_grouped_postfix_argument_list_1(builder_, level_ + 1);
    result_ = result_ && loose_grouped_postfix_argument_list_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, BARE_ARGUMENT_LIST, result_);
    return result_;
  }

  // (macro_argument_trivia COMMA macro_argument_trivia bare_argument)+
  private static boolean loose_grouped_postfix_argument_list_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "loose_grouped_postfix_argument_list_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = loose_grouped_postfix_argument_list_1_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!loose_grouped_postfix_argument_list_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "loose_grouped_postfix_argument_list_1", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_argument_trivia COMMA macro_argument_trivia bare_argument
  private static boolean loose_grouped_postfix_argument_list_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "loose_grouped_postfix_argument_list_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && bare_argument(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COMMA macro_argument_trivia]
  private static boolean loose_grouped_postfix_argument_list_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "loose_grouped_postfix_argument_list_2")) return false;
    loose_grouped_postfix_argument_list_2_0(builder_, level_ + 1);
    return true;
  }

  // COMMA macro_argument_trivia
  private static boolean loose_grouped_postfix_argument_list_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "loose_grouped_postfix_argument_list_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // (NEWLINE | macro_control)*
  static boolean macro_argument_trivia(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_argument_trivia")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_argument_trivia_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_argument_trivia", pos_)) break;
    }
    return true;
  }

  // NEWLINE | macro_control
  private static boolean macro_argument_trivia_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_argument_trivia_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // MACRO_CONTROL_BEGIN BEGIN MACRO_CONTROL_END
  static boolean macro_begin_open(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_begin_open")) return false;
    if (!nextTokenIs(builder_, MACRO_CONTROL_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, MACRO_CONTROL_BEGIN, BEGIN, MACRO_CONTROL_END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // macro_body_element*
  public static boolean macro_body(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_body")) return false;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, MACRO_BODY, "<macro body>");
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_body_element(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_body", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, true, false, null);
    return true;
  }

  /* ********************************************************** */
  // MACRO_BODY_CONTENT
  //                              | MACRO_FRESH_VAR
  //                              | macro_interpolation
  //                              | macro_control
  //                              | NEWLINE
  static boolean macro_body_element(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_body_element")) return false;
    boolean result_;
    result_ = consumeToken(builder_, MACRO_BODY_CONTENT);
    if (!result_) result_ = consumeToken(builder_, MACRO_FRESH_VAR);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, NEWLINE);
    return result_;
  }

  /* ********************************************************** */
  // macro_branch_tag NLS method_definition_header
  public static boolean macro_branch_method_header(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_branch_method_header")) return false;
    if (!nextTokenIs(builder_, MACRO_CONTROL_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_branch_tag(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && method_definition_header(builder_, level_ + 1);
    exit_section_(builder_, marker_, MACRO_BRANCH_METHOD_HEADER, result_);
    return result_;
  }

  /* ********************************************************** */
  // MACRO_CONTROL_BEGIN (ELSE | ELSIF) macro_control_token* MACRO_CONTROL_END
  static boolean macro_branch_tag(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_branch_tag")) return false;
    if (!nextTokenIs(builder_, MACRO_CONTROL_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, MACRO_CONTROL_BEGIN);
    result_ = result_ && macro_branch_tag_1(builder_, level_ + 1);
    result_ = result_ && macro_branch_tag_2(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, MACRO_CONTROL_END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ELSE | ELSIF
  private static boolean macro_branch_tag_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_branch_tag_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, ELSE);
    if (!result_) result_ = consumeToken(builder_, ELSIF);
    return result_;
  }

  // macro_control_token*
  private static boolean macro_branch_tag_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_branch_tag_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_control_token(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_branch_tag_2", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // &(method_definition_header NLS macro_branch_method_header) DEF method_name [LPAREN NLS parameter_list NLS RPAREN] [COLON type_reference] [FORALL CONSTANT (COMMA CONSTANT)*] NLS macro_branch_method_header+ NLS macro_end_tag method_body END
  public static boolean macro_conditional_method_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition")) return false;
    if (!nextTokenIs(builder_, DEF)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, METHOD_DEFINITION, null);
    result_ = macro_conditional_method_definition_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DEF);
    result_ = result_ && method_name(builder_, level_ + 1);
    pinned_ = result_; // pin = 3
    result_ = result_ && report_error_(builder_, macro_conditional_method_definition_3(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, macro_conditional_method_definition_4(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, macro_conditional_method_definition_5(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, macro_conditional_method_definition_7(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, macro_end_tag(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, method_body(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // &(method_definition_header NLS macro_branch_method_header)
  private static boolean macro_conditional_method_definition_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = macro_conditional_method_definition_0_0(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // method_definition_header NLS macro_branch_method_header
  private static boolean macro_conditional_method_definition_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_definition_header(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && macro_branch_method_header(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [LPAREN NLS parameter_list NLS RPAREN]
  private static boolean macro_conditional_method_definition_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition_3")) return false;
    macro_conditional_method_definition_3_0(builder_, level_ + 1);
    return true;
  }

  // LPAREN NLS parameter_list NLS RPAREN
  private static boolean macro_conditional_method_definition_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && parameter_list(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COLON type_reference]
  private static boolean macro_conditional_method_definition_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition_4")) return false;
    macro_conditional_method_definition_4_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean macro_conditional_method_definition_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [FORALL CONSTANT (COMMA CONSTANT)*]
  private static boolean macro_conditional_method_definition_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition_5")) return false;
    macro_conditional_method_definition_5_0(builder_, level_ + 1);
    return true;
  }

  // FORALL CONSTANT (COMMA CONSTANT)*
  private static boolean macro_conditional_method_definition_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition_5_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, FORALL, CONSTANT);
    result_ = result_ && macro_conditional_method_definition_5_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA CONSTANT)*
  private static boolean macro_conditional_method_definition_5_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition_5_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_conditional_method_definition_5_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_conditional_method_definition_5_0_2", pos_)) break;
    }
    return true;
  }

  // COMMA CONSTANT
  private static boolean macro_conditional_method_definition_5_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition_5_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, COMMA, CONSTANT);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_branch_method_header+
  private static boolean macro_conditional_method_definition_7(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_conditional_method_definition_7")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_branch_method_header(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!macro_branch_method_header(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_conditional_method_definition_7", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // macro_if_envelope | macro_open_control | macro_control_escaped | macro_interpolation | macro_interpolation_escaped
  static boolean macro_content_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_content_expression")) return false;
    boolean result_;
    result_ = macro_if_envelope(builder_, level_ + 1);
    if (!result_) result_ = macro_open_control(builder_, level_ + 1);
    if (!result_) result_ = macro_control_escaped(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_escaped(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // MACRO_CONTROL_BEGIN macro_control_token* MACRO_CONTROL_END
  public static boolean macro_control(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_control")) return false;
    if (!nextTokenIs(builder_, MACRO_CONTROL_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, MACRO_CONTROL_BEGIN);
    result_ = result_ && macro_control_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, MACRO_CONTROL_END);
    exit_section_(builder_, marker_, MACRO_CONTROL, result_);
    return result_;
  }

  // macro_control_token*
  private static boolean macro_control_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_control_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_control_token(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_control_1", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // MACRO_CONTROL_ESCAPED_BEGIN macro_control_token* MACRO_CONTROL_END
  public static boolean macro_control_escaped(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_control_escaped")) return false;
    if (!nextTokenIs(builder_, MACRO_CONTROL_ESCAPED_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, MACRO_CONTROL_ESCAPED_BEGIN);
    result_ = result_ && macro_control_escaped_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, MACRO_CONTROL_END);
    exit_section_(builder_, marker_, MACRO_CONTROL_ESCAPED, result_);
    return result_;
  }

  // macro_control_token*
  private static boolean macro_control_escaped_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_control_escaped_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_control_token(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_control_escaped_1", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // IDENTIFIER | CONSTANT | INSTANCE_VAR | CLASS_VAR | GLOBAL_VAR | MACRO_FRESH_VAR
  //     // Floats appear in macro conditions and for-collections, e.g.
  //     // `{% for pair in [[Float32, 1.0_f32]] %}` and `{% if x == 0.5 %}`
  //     // (json/pull_parser_spec.cr); INTEGER_LITERAL below already covers ints.
  //     | INTEGER_LITERAL | FLOAT_LITERAL | CHAR_LITERAL | STRING_LITERAL | STRING_ESCAPE | STRING_INTERPOLATION_BEGIN | STRING_INTERPOLATION_END
  //     | SYMBOL_LITERAL | SYMBOL_COLON
  //     // Backtick commands and regex literals appear inside macro control blocks:
  //     // `VERSION = {{ `shards version ...`.stringify }}` (kemal) and
  //     // `{% elsif prop_stringified =~ /^(Int|Float)\d+$/ %}` (ameba rule_config).
  //     | COMMAND_BEGIN | COMMAND_LITERAL | COMMAND_END | BACKTICK
  //     | REGEX_BEGIN | REGEX_LITERAL | REGEX_END
  //     // Percent literals appear inside macro control tags (`{% for op in
  //     // %w(+ - * /) %}` in raytracer.cr): the lexer opens them as one literal,
  //     // so the soup admits their delimiters; content arrives as ordinary
  //     // literal tokens already listed above. macro_control only consumes tokens
  //     // without reconstructing PSI, so widening the token set cannot change
  //     // existing successful parses.
  //     | PERCENT_LITERAL_BEGIN | PERCENT_LITERAL_END
  //     | PERCENT_WORD_ARRAY_BEGIN | PERCENT_WORD_ARRAY_END
  //     | PERCENT_SYMBOL_BEGIN | PERCENT_SYMBOL_END
  //     | TRUE | FALSE | NIL
  //     | IF | ELSE | ELSIF | END | FOR | IN | UNLESS | WHILE | UNTIL | RESCUE | BEGIN | YIELD | REQUIRE | VERBATIM
  //     // Declaration keywords appear inside macro control blocks: single-line
  //     // `{% if %} fun ... {% end %}` (lib_llvm initialization.cr) and generated
  //     // members. macro_control only consumes tokens without reconstructing PSI,
  //     // so widening the token set cannot change existing successful parses.
  //     | DEF | MACRO | FUN | ALIAS | STRUCT | UNION | ENUM | LIB | MODULE | CLASS
  //     | INCLUDE | EXTEND | ABSTRACT | PRIVATE | PROTECTED
  //     | LPAREN | RPAREN | LBRACKET | RBRACKET | LBRACE | RBRACE | COMMA | DOT | COLON
  //     | EQ | NEQ | LT | GT | LTE | GTE | SPACESHIP | MATCH_OP | BANG_TILDE | OR_OR | AND_AND | PIPE | AMPERSAND | CARET | TILDE
  //     | ASSIGN | PLUS_ASSIGN | MINUS_ASSIGN | STAR_ASSIGN | SLASH_ASSIGN | PERCENT_ASSIGN
  //     | OR_OR_ASSIGN | AND_AND_ASSIGN | AMPERSAND_ASSIGN | PIPE_ASSIGN | CARET_ASSIGN
  //     | LSHIFT_ASSIGN | RSHIFT_ASSIGN | DOUBLE_STAR_ASSIGN
  //     | PLUS | MINUS | STAR | DOUBLE_STAR | SLASH | DOUBLE_SLASH | DOUBLE_SLASH_ASSIGN | LSHIFT | RSHIFT | QUESTION | BANG | DOTDOT | DOTDOTDOT
  //     | DOUBLE_COLON | PERCENT | OF | CASE | WHEN | THEN | ENSURE | NEXT | BREAK | RETURN | DO | SELF | SUPER
  //     | IS_A | RESPONDS_TO | NIL_QUESTION | AS | AS_QUESTION | TYPEOF | SIZEOF | INSTANCE_SIZEOF | ALIGNOF | INSTANCE_ALIGNOF | POINTEROF | OFFSETOF | UNINITIALIZED | OUT | WITH | FORALL | PREVIOUS_DEF | SELECT | UNDERSCORE
  //     | NEWLINE | SEMICOLON | HASH | AT | ARROW | DOUBLE_ARROW | ANNOTATION
  //     // Interpolations inside strings under macro depth (`\{% raise "…{{x}}…" %}`
  //     // lex as real macro nodes, so the soup accepts the composite last — plain
  //     // tokens still match first, and the alternative only engages where the
  //     // lexer actually emitted the delimiters.
  //     | macro_interpolation
  //     // Heredocs inside `{% raise <<-ERROR ... ERROR %}` macro control blocks (lucky).
  //     | heredoc_literal | HEREDOC_START
  static boolean macro_control_token(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_control_token")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = consumeToken(builder_, INSTANCE_VAR);
    if (!result_) result_ = consumeToken(builder_, CLASS_VAR);
    if (!result_) result_ = consumeToken(builder_, GLOBAL_VAR);
    if (!result_) result_ = consumeToken(builder_, MACRO_FRESH_VAR);
    if (!result_) result_ = consumeToken(builder_, INTEGER_LITERAL);
    if (!result_) result_ = consumeToken(builder_, FLOAT_LITERAL);
    if (!result_) result_ = consumeToken(builder_, CHAR_LITERAL);
    if (!result_) result_ = consumeToken(builder_, STRING_LITERAL);
    if (!result_) result_ = consumeToken(builder_, STRING_ESCAPE);
    if (!result_) result_ = consumeToken(builder_, STRING_INTERPOLATION_BEGIN);
    if (!result_) result_ = consumeToken(builder_, STRING_INTERPOLATION_END);
    if (!result_) result_ = consumeToken(builder_, SYMBOL_LITERAL);
    if (!result_) result_ = consumeToken(builder_, SYMBOL_COLON);
    if (!result_) result_ = consumeToken(builder_, COMMAND_BEGIN);
    if (!result_) result_ = consumeToken(builder_, COMMAND_LITERAL);
    if (!result_) result_ = consumeToken(builder_, COMMAND_END);
    if (!result_) result_ = consumeToken(builder_, BACKTICK);
    if (!result_) result_ = consumeToken(builder_, REGEX_BEGIN);
    if (!result_) result_ = consumeToken(builder_, REGEX_LITERAL);
    if (!result_) result_ = consumeToken(builder_, REGEX_END);
    if (!result_) result_ = consumeToken(builder_, PERCENT_LITERAL_BEGIN);
    if (!result_) result_ = consumeToken(builder_, PERCENT_LITERAL_END);
    if (!result_) result_ = consumeToken(builder_, PERCENT_WORD_ARRAY_BEGIN);
    if (!result_) result_ = consumeToken(builder_, PERCENT_WORD_ARRAY_END);
    if (!result_) result_ = consumeToken(builder_, PERCENT_SYMBOL_BEGIN);
    if (!result_) result_ = consumeToken(builder_, PERCENT_SYMBOL_END);
    if (!result_) result_ = consumeToken(builder_, TRUE);
    if (!result_) result_ = consumeToken(builder_, FALSE);
    if (!result_) result_ = consumeToken(builder_, NIL);
    if (!result_) result_ = consumeToken(builder_, IF);
    if (!result_) result_ = consumeToken(builder_, ELSE);
    if (!result_) result_ = consumeToken(builder_, ELSIF);
    if (!result_) result_ = consumeToken(builder_, END);
    if (!result_) result_ = consumeToken(builder_, FOR);
    if (!result_) result_ = consumeToken(builder_, IN);
    if (!result_) result_ = consumeToken(builder_, UNLESS);
    if (!result_) result_ = consumeToken(builder_, WHILE);
    if (!result_) result_ = consumeToken(builder_, UNTIL);
    if (!result_) result_ = consumeToken(builder_, RESCUE);
    if (!result_) result_ = consumeToken(builder_, BEGIN);
    if (!result_) result_ = consumeToken(builder_, YIELD);
    if (!result_) result_ = consumeToken(builder_, REQUIRE);
    if (!result_) result_ = consumeToken(builder_, VERBATIM);
    if (!result_) result_ = consumeToken(builder_, DEF);
    if (!result_) result_ = consumeToken(builder_, MACRO);
    if (!result_) result_ = consumeToken(builder_, FUN);
    if (!result_) result_ = consumeToken(builder_, ALIAS);
    if (!result_) result_ = consumeToken(builder_, STRUCT);
    if (!result_) result_ = consumeToken(builder_, UNION);
    if (!result_) result_ = consumeToken(builder_, ENUM);
    if (!result_) result_ = consumeToken(builder_, LIB);
    if (!result_) result_ = consumeToken(builder_, MODULE);
    if (!result_) result_ = consumeToken(builder_, CLASS);
    if (!result_) result_ = consumeToken(builder_, INCLUDE);
    if (!result_) result_ = consumeToken(builder_, EXTEND);
    if (!result_) result_ = consumeToken(builder_, ABSTRACT);
    if (!result_) result_ = consumeToken(builder_, PRIVATE);
    if (!result_) result_ = consumeToken(builder_, PROTECTED);
    if (!result_) result_ = consumeToken(builder_, LPAREN);
    if (!result_) result_ = consumeToken(builder_, RPAREN);
    if (!result_) result_ = consumeToken(builder_, LBRACKET);
    if (!result_) result_ = consumeToken(builder_, RBRACKET);
    if (!result_) result_ = consumeToken(builder_, LBRACE);
    if (!result_) result_ = consumeToken(builder_, RBRACE);
    if (!result_) result_ = consumeToken(builder_, COMMA);
    if (!result_) result_ = consumeToken(builder_, DOT);
    if (!result_) result_ = consumeToken(builder_, COLON);
    if (!result_) result_ = consumeToken(builder_, EQ);
    if (!result_) result_ = consumeToken(builder_, NEQ);
    if (!result_) result_ = consumeToken(builder_, LT);
    if (!result_) result_ = consumeToken(builder_, GT);
    if (!result_) result_ = consumeToken(builder_, LTE);
    if (!result_) result_ = consumeToken(builder_, GTE);
    if (!result_) result_ = consumeToken(builder_, SPACESHIP);
    if (!result_) result_ = consumeToken(builder_, MATCH_OP);
    if (!result_) result_ = consumeToken(builder_, BANG_TILDE);
    if (!result_) result_ = consumeToken(builder_, OR_OR);
    if (!result_) result_ = consumeToken(builder_, AND_AND);
    if (!result_) result_ = consumeToken(builder_, PIPE);
    if (!result_) result_ = consumeToken(builder_, AMPERSAND);
    if (!result_) result_ = consumeToken(builder_, CARET);
    if (!result_) result_ = consumeToken(builder_, TILDE);
    if (!result_) result_ = consumeToken(builder_, ASSIGN);
    if (!result_) result_ = consumeToken(builder_, PLUS_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, MINUS_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, STAR_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, SLASH_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, PERCENT_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, OR_OR_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, AND_AND_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, AMPERSAND_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, PIPE_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, CARET_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, LSHIFT_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, RSHIFT_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_STAR_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, PLUS);
    if (!result_) result_ = consumeToken(builder_, MINUS);
    if (!result_) result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_STAR);
    if (!result_) result_ = consumeToken(builder_, SLASH);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_SLASH);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_SLASH_ASSIGN);
    if (!result_) result_ = consumeToken(builder_, LSHIFT);
    if (!result_) result_ = consumeToken(builder_, RSHIFT);
    if (!result_) result_ = consumeToken(builder_, QUESTION);
    if (!result_) result_ = consumeToken(builder_, BANG);
    if (!result_) result_ = consumeToken(builder_, DOTDOT);
    if (!result_) result_ = consumeToken(builder_, DOTDOTDOT);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_COLON);
    if (!result_) result_ = consumeToken(builder_, PERCENT);
    if (!result_) result_ = consumeToken(builder_, OF);
    if (!result_) result_ = consumeToken(builder_, CASE);
    if (!result_) result_ = consumeToken(builder_, WHEN);
    if (!result_) result_ = consumeToken(builder_, THEN);
    if (!result_) result_ = consumeToken(builder_, ENSURE);
    if (!result_) result_ = consumeToken(builder_, NEXT);
    if (!result_) result_ = consumeToken(builder_, BREAK);
    if (!result_) result_ = consumeToken(builder_, RETURN);
    if (!result_) result_ = consumeToken(builder_, DO);
    if (!result_) result_ = consumeToken(builder_, SELF);
    if (!result_) result_ = consumeToken(builder_, SUPER);
    if (!result_) result_ = consumeToken(builder_, IS_A);
    if (!result_) result_ = consumeToken(builder_, RESPONDS_TO);
    if (!result_) result_ = consumeToken(builder_, NIL_QUESTION);
    if (!result_) result_ = consumeToken(builder_, AS);
    if (!result_) result_ = consumeToken(builder_, AS_QUESTION);
    if (!result_) result_ = consumeToken(builder_, TYPEOF);
    if (!result_) result_ = consumeToken(builder_, SIZEOF);
    if (!result_) result_ = consumeToken(builder_, INSTANCE_SIZEOF);
    if (!result_) result_ = consumeToken(builder_, ALIGNOF);
    if (!result_) result_ = consumeToken(builder_, INSTANCE_ALIGNOF);
    if (!result_) result_ = consumeToken(builder_, POINTEROF);
    if (!result_) result_ = consumeToken(builder_, OFFSETOF);
    if (!result_) result_ = consumeToken(builder_, UNINITIALIZED);
    if (!result_) result_ = consumeToken(builder_, OUT);
    if (!result_) result_ = consumeToken(builder_, WITH);
    if (!result_) result_ = consumeToken(builder_, FORALL);
    if (!result_) result_ = consumeToken(builder_, PREVIOUS_DEF);
    if (!result_) result_ = consumeToken(builder_, SELECT);
    if (!result_) result_ = consumeToken(builder_, UNDERSCORE);
    if (!result_) result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    if (!result_) result_ = consumeToken(builder_, HASH);
    if (!result_) result_ = consumeToken(builder_, AT);
    if (!result_) result_ = consumeToken(builder_, ARROW);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_ARROW);
    if (!result_) result_ = consumeToken(builder_, ANNOTATION);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    if (!result_) result_ = heredoc_literal(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, HEREDOC_START);
    return result_;
  }

  /* ********************************************************** */
  // MACRO method_name [LPAREN NLS parameter_list NLS RPAREN] macro_body END
  public static boolean macro_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_definition")) return false;
    if (!nextTokenIs(builder_, MACRO)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, MACRO_DEFINITION, null);
    result_ = consumeToken(builder_, MACRO);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, method_name(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, macro_definition_2(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, macro_body(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [LPAREN NLS parameter_list NLS RPAREN]
  private static boolean macro_definition_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_definition_2")) return false;
    macro_definition_2_0(builder_, level_ + 1);
    return true;
  }

  // LPAREN NLS parameter_list NLS RPAREN
  private static boolean macro_definition_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_definition_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && parameter_list(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // MACRO_CONTROL_BEGIN END MACRO_CONTROL_END
  static boolean macro_end_tag(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_end_tag")) return false;
    if (!nextTokenIs(builder_, MACRO_CONTROL_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, MACRO_CONTROL_BEGIN, END, MACRO_CONTROL_END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // &<<isTokenTightAfterPreviousToken>> (IDENTIFIER | CONSTANT | macro_interpolation)
  static boolean macro_fragment_suffix(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_fragment_suffix")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_fragment_suffix_0(builder_, level_ + 1);
    result_ = result_ && macro_fragment_suffix_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean macro_fragment_suffix_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_fragment_suffix_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // IDENTIFIER | CONSTANT | macro_interpolation
  private static boolean macro_fragment_suffix_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_fragment_suffix_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // MACRO_FRESH_VAR [LBRACE expression RBRACE]
  public static boolean macro_fresh_variable(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_fresh_variable")) return false;
    if (!nextTokenIs(builder_, MACRO_FRESH_VAR)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, MACRO_FRESH_VAR);
    result_ = result_ && macro_fresh_variable_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, MACRO_FRESH_VARIABLE, result_);
    return result_;
  }

  // [LBRACE expression RBRACE]
  private static boolean macro_fresh_variable_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_fresh_variable_1")) return false;
    macro_fresh_variable_1_0(builder_, level_ + 1);
    return true;
  }

  // LBRACE expression RBRACE
  private static boolean macro_fresh_variable_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_fresh_variable_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACE);
    result_ = result_ && expression(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACE);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // expression (COMMA NLS expression)*
  static boolean macro_if_branch(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_if_branch")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = expression(builder_, level_ + 1);
    result_ = result_ && macro_if_branch_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA NLS expression)*
  private static boolean macro_if_branch_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_if_branch_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_if_branch_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_if_branch_1", pos_)) break;
    }
    return true;
  }

  // COMMA NLS expression
  private static boolean macro_if_branch_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_if_branch_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // macro_if_open NLS macro_if_branch (NLS macro_branch_tag NLS macro_if_branch)+ NLS macro_end_tag
  //                     | macro_begin_open NLS expression NLS macro_end_tag
  public static boolean macro_if_envelope(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_if_envelope")) return false;
    if (!nextTokenIs(builder_, MACRO_CONTROL_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_if_envelope_0(builder_, level_ + 1);
    if (!result_) result_ = macro_if_envelope_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, MACRO_IF_ENVELOPE, result_);
    return result_;
  }

  // macro_if_open NLS macro_if_branch (NLS macro_branch_tag NLS macro_if_branch)+ NLS macro_end_tag
  private static boolean macro_if_envelope_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_if_envelope_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_if_open(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && macro_if_branch(builder_, level_ + 1);
    result_ = result_ && macro_if_envelope_0_3(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && macro_end_tag(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (NLS macro_branch_tag NLS macro_if_branch)+
  private static boolean macro_if_envelope_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_if_envelope_0_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_if_envelope_0_3_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!macro_if_envelope_0_3_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_if_envelope_0_3", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NLS macro_branch_tag NLS macro_if_branch
  private static boolean macro_if_envelope_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_if_envelope_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && macro_branch_tag(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && macro_if_branch(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_begin_open NLS expression NLS macro_end_tag
  private static boolean macro_if_envelope_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_if_envelope_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_begin_open(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && macro_end_tag(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // MACRO_CONTROL_BEGIN (IF | UNLESS) macro_control_token* MACRO_CONTROL_END
  static boolean macro_if_open(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_if_open")) return false;
    if (!nextTokenIs(builder_, MACRO_CONTROL_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, MACRO_CONTROL_BEGIN);
    result_ = result_ && macro_if_open_1(builder_, level_ + 1);
    result_ = result_ && macro_if_open_2(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, MACRO_CONTROL_END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IF | UNLESS
  private static boolean macro_if_open_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_if_open_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IF);
    if (!result_) result_ = consumeToken(builder_, UNLESS);
    return result_;
  }

  // macro_control_token*
  private static boolean macro_if_open_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_if_open_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_control_token(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_if_open_2", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // MACRO_INTERPOLATION_BEGIN NLS (assignment | expression [postfix_modifier]) NLS MACRO_INTERPOLATION_END
  public static boolean macro_interpolation(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation")) return false;
    if (!nextTokenIs(builder_, MACRO_INTERPOLATION_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, MACRO_INTERPOLATION_BEGIN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && macro_interpolation_2(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, MACRO_INTERPOLATION_END);
    exit_section_(builder_, marker_, MACRO_INTERPOLATION, result_);
    return result_;
  }

  // assignment | expression [postfix_modifier]
  private static boolean macro_interpolation_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_2_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // expression [postfix_modifier]
  private static boolean macro_interpolation_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_2_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = expression(builder_, level_ + 1);
    result_ = result_ && macro_interpolation_2_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [postfix_modifier]
  private static boolean macro_interpolation_2_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_2_1_1")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // macro_interpolation macro_fragment_suffix* [call_args | !DOT !LBRACKET !LBRACE !binary_op_lookahead !<<isHeredocBodyOpener>> bare_argument_list] [block]
  static boolean macro_interpolation_call(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_call")) return false;
    if (!nextTokenIs(builder_, MACRO_INTERPOLATION_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_interpolation(builder_, level_ + 1);
    result_ = result_ && macro_interpolation_call_1(builder_, level_ + 1);
    result_ = result_ && macro_interpolation_call_2(builder_, level_ + 1);
    result_ = result_ && macro_interpolation_call_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_fragment_suffix*
  private static boolean macro_interpolation_call_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_call_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_fragment_suffix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_interpolation_call_1", pos_)) break;
    }
    return true;
  }

  // [call_args | !DOT !LBRACKET !LBRACE !binary_op_lookahead !<<isHeredocBodyOpener>> bare_argument_list]
  private static boolean macro_interpolation_call_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_call_2")) return false;
    macro_interpolation_call_2_0(builder_, level_ + 1);
    return true;
  }

  // call_args | !DOT !LBRACKET !LBRACE !binary_op_lookahead !<<isHeredocBodyOpener>> bare_argument_list
  private static boolean macro_interpolation_call_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_call_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = call_args(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_call_2_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !DOT !LBRACKET !LBRACE !binary_op_lookahead !<<isHeredocBodyOpener>> bare_argument_list
  private static boolean macro_interpolation_call_2_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_call_2_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_interpolation_call_2_0_1_0(builder_, level_ + 1);
    result_ = result_ && macro_interpolation_call_2_0_1_1(builder_, level_ + 1);
    result_ = result_ && macro_interpolation_call_2_0_1_2(builder_, level_ + 1);
    result_ = result_ && macro_interpolation_call_2_0_1_3(builder_, level_ + 1);
    result_ = result_ && macro_interpolation_call_2_0_1_4(builder_, level_ + 1);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !DOT
  private static boolean macro_interpolation_call_2_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_call_2_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACKET
  private static boolean macro_interpolation_call_2_0_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_call_2_0_1_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACKET);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACE
  private static boolean macro_interpolation_call_2_0_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_call_2_0_1_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !binary_op_lookahead
  private static boolean macro_interpolation_call_2_0_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_call_2_0_1_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !binary_op_lookahead(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isHeredocBodyOpener>>
  private static boolean macro_interpolation_call_2_0_1_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_call_2_0_1_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isHeredocBodyOpener(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [block]
  private static boolean macro_interpolation_call_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_call_3")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // MACRO_INTERPOLATION_ESCAPED_BEGIN NLS expression [postfix_modifier] NLS MACRO_INTERPOLATION_END
  public static boolean macro_interpolation_escaped(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_escaped")) return false;
    if (!nextTokenIs(builder_, MACRO_INTERPOLATION_ESCAPED_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, MACRO_INTERPOLATION_ESCAPED_BEGIN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    result_ = result_ && macro_interpolation_escaped_3(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, MACRO_INTERPOLATION_END);
    exit_section_(builder_, marker_, MACRO_INTERPOLATION_ESCAPED, result_);
    return result_;
  }

  // [postfix_modifier]
  private static boolean macro_interpolation_escaped_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_interpolation_escaped_3")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // NEWLINE* macro_control (NEWLINE | macro_control)*
  static boolean macro_only_argument_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_only_argument_list")) return false;
    if (!nextTokenIs(builder_, "", MACRO_CONTROL_BEGIN, NEWLINE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_only_argument_list_0(builder_, level_ + 1);
    result_ = result_ && macro_control(builder_, level_ + 1);
    result_ = result_ && macro_only_argument_list_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NEWLINE*
  private static boolean macro_only_argument_list_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_only_argument_list_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!consumeToken(builder_, NEWLINE)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_only_argument_list_0", pos_)) break;
    }
    return true;
  }

  // (NEWLINE | macro_control)*
  private static boolean macro_only_argument_list_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_only_argument_list_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_only_argument_list_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_only_argument_list_2", pos_)) break;
    }
    return true;
  }

  // NEWLINE | macro_control
  private static boolean macro_only_argument_list_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_only_argument_list_2_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // NEWLINE* macro_control (NEWLINE | macro_control)*
  static boolean macro_only_hash_entry_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_only_hash_entry_list")) return false;
    if (!nextTokenIs(builder_, "", MACRO_CONTROL_BEGIN, NEWLINE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_only_hash_entry_list_0(builder_, level_ + 1);
    result_ = result_ && macro_control(builder_, level_ + 1);
    result_ = result_ && macro_only_hash_entry_list_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NEWLINE*
  private static boolean macro_only_hash_entry_list_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_only_hash_entry_list_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!consumeToken(builder_, NEWLINE)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_only_hash_entry_list_0", pos_)) break;
    }
    return true;
  }

  // (NEWLINE | macro_control)*
  private static boolean macro_only_hash_entry_list_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_only_hash_entry_list_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_only_hash_entry_list_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_only_hash_entry_list_2", pos_)) break;
    }
    return true;
  }

  // NEWLINE | macro_control
  private static boolean macro_only_hash_entry_list_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_only_hash_entry_list_2_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // MACRO_CONTROL_BEGIN !(ELSE | ELSIF | END) macro_control_token* MACRO_CONTROL_END
  public static boolean macro_open_control(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_open_control")) return false;
    if (!nextTokenIs(builder_, MACRO_CONTROL_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, MACRO_CONTROL_BEGIN);
    result_ = result_ && macro_open_control_1(builder_, level_ + 1);
    result_ = result_ && macro_open_control_2(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, MACRO_CONTROL_END);
    exit_section_(builder_, marker_, MACRO_CONTROL, result_);
    return result_;
  }

  // !(ELSE | ELSIF | END)
  private static boolean macro_open_control_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_open_control_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !macro_open_control_1_0(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // ELSE | ELSIF | END
  private static boolean macro_open_control_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_open_control_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, ELSE);
    if (!result_) result_ = consumeToken(builder_, ELSIF);
    if (!result_) result_ = consumeToken(builder_, END);
    return result_;
  }

  // macro_control_token*
  private static boolean macro_open_control_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_open_control_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_control_token(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_open_control_2", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // (INTEGER_LITERAL | FLOAT_LITERAL) &<<isTokenTightAfterPreviousToken>> macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)*
  static boolean macro_spliced_literal(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_literal")) return false;
    if (!nextTokenIs(builder_, "", FLOAT_LITERAL, INTEGER_LITERAL)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_spliced_literal_0(builder_, level_ + 1);
    result_ = result_ && macro_spliced_literal_1(builder_, level_ + 1);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    result_ = result_ && macro_spliced_literal_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // INTEGER_LITERAL | FLOAT_LITERAL
  private static boolean macro_spliced_literal_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_literal_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, INTEGER_LITERAL);
    if (!result_) result_ = consumeToken(builder_, FLOAT_LITERAL);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean macro_spliced_literal_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_literal_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (IDENTIFIER | CONSTANT | macro_interpolation)*
  private static boolean macro_spliced_literal_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_literal_3")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_spliced_literal_3_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_spliced_literal_3", pos_)) break;
    }
    return true;
  }

  // IDENTIFIER | CONSTANT | macro_interpolation
  private static boolean macro_spliced_literal_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_literal_3_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // (IDENTIFIER | CONSTANT) macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)*
  //                              | macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)*
  static boolean macro_spliced_name(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_name")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_spliced_name_0(builder_, level_ + 1);
    if (!result_) result_ = macro_spliced_name_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (IDENTIFIER | CONSTANT) macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)*
  private static boolean macro_spliced_name_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_name_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_spliced_name_0_0(builder_, level_ + 1);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    result_ = result_ && macro_spliced_name_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | CONSTANT
  private static boolean macro_spliced_name_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_name_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    return result_;
  }

  // (IDENTIFIER | CONSTANT | macro_interpolation)*
  private static boolean macro_spliced_name_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_name_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_spliced_name_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_spliced_name_0_2", pos_)) break;
    }
    return true;
  }

  // IDENTIFIER | CONSTANT | macro_interpolation
  private static boolean macro_spliced_name_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_name_0_2_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  // macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)*
  private static boolean macro_spliced_name_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_name_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_interpolation(builder_, level_ + 1);
    result_ = result_ && macro_spliced_name_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (IDENTIFIER | CONSTANT | macro_interpolation)*
  private static boolean macro_spliced_name_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_name_1_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_spliced_name_1_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_spliced_name_1_1", pos_)) break;
    }
    return true;
  }

  // IDENTIFIER | CONSTANT | macro_interpolation
  private static boolean macro_spliced_name_1_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_name_1_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // IDENTIFIER macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)*
  static boolean macro_spliced_parameter_name(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_parameter_name")) return false;
    if (!nextTokenIs(builder_, IDENTIFIER)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, IDENTIFIER);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    result_ = result_ && macro_spliced_parameter_name_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (IDENTIFIER | CONSTANT | macro_interpolation)*
  private static boolean macro_spliced_parameter_name_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_parameter_name_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_spliced_parameter_name_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_spliced_parameter_name_2", pos_)) break;
    }
    return true;
  }

  // IDENTIFIER | CONSTANT | macro_interpolation
  private static boolean macro_spliced_parameter_name_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_spliced_parameter_name_2_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // (NEWLINE | macro_control)*
  static boolean macro_trivia(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_trivia")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_trivia_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "macro_trivia", pos_)) break;
    }
    return true;
  }

  // NEWLINE | macro_control
  private static boolean macro_trivia_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "macro_trivia_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // statement_list rescue_clause* [else_clause] [ensure_clause]
  public static boolean method_body(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_body")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, METHOD_BODY, "<method body>");
    result_ = statement_list(builder_, level_ + 1);
    result_ = result_ && method_body_1(builder_, level_ + 1);
    result_ = result_ && method_body_2(builder_, level_ + 1);
    result_ = result_ && method_body_3(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // rescue_clause*
  private static boolean method_body_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_body_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!rescue_clause(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "method_body_1", pos_)) break;
    }
    return true;
  }

  // [else_clause]
  private static boolean method_body_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_body_2")) return false;
    else_clause(builder_, level_ + 1);
    return true;
  }

  // [ensure_clause]
  private static boolean method_body_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_body_3")) return false;
    ensure_clause(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // &<<isRecordDeclaration>> IDENTIFIER (call_args | bare_argument_list) DO !PIPE class_body END
  //                           // A loose parenthesized first bare argument may carry
  //                           // postfix access before later comma arguments:
  //                           // `write_extra_newlines (a || b).end_location, b.location`
  //                           // (compiler syntax/to_s.cr). This must precede call_args,
  //                           // which would commit `(a || b)` as the call's complete
  //                           // parenthesized argument list and strand the postfix/comma.
  //                            | [DOUBLE_COLON] call_callee !<<isTokenTightAfterPreviousToken>> loose_grouped_postfix_argument_list [block]
  //                            | [DOUBLE_COLON] call_callee !<<isTokenTightAfterPreviousToken>> call_args COMMA bare_argument_list [block]
  //                           | [DOUBLE_COLON] call_callee call_args [block]
  //                          // The lookahead uses Crystal's unary-operator whitespace rule:
  //                          // `shift -span.to_i, -span.nanoseconds` (time.cr) negates its
  //                          // first bare argument; a spaced binary operator still blocks the
  //                          // bare-argument alternative so `width + height` stays binary.
  //                          // A queued heredoc body opener never starts a bare argument
  //                          // list either: `other = <<-OTHER if enabled` must leave the
  //                          // opener for the assignment's [heredoc_bodies] instead of
  //                          // binding it as an empty argument of `enabled` (which
  //                          // strands the body content). Header markers carry
  //                          // delimiter text, so `fail <<-MSG, file, line` keeps
  //                          // working through the same alternative.
  //                           | [DOUBLE_COLON] call_callee !DOT !LBRACKET !LBRACE !<<isDotBareArgsBinaryOp>> !<<isHeredocBodyOpener>> bare_argument_list [block]
  //                           // Tight-`[` is the index postfix (see dot_call_access), never
  //                           // the receiver's own array argument.
  //                           | [DOUBLE_COLON] call_callee !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list [block]
  //                           // Loose (whitespace-separated) bare array argument with no
  //                          // comma: `parse_args [\n ... \n]` is a call with the array as
  //                          // its only argument; the looseness predicate keeps a tight
  //                          // `[` (`foo["key"]`) on the index postfix path.
  //                           | [DOUBLE_COLON] call_callee !DOT !LBRACE !<<isDotBareArgsBinaryOp>> !<<isTokenTightAfterPreviousToken>> !<<isHeredocBodyOpener>> bare_argument_list [block]
  //                            | [DOUBLE_COLON] bare_call_callee block
  //                            | bare_call_callee block
  //                           // Block-only super/previous_def (`super { |i| yield i }`
  //                           // in range.cr, slice.cr): the compiler routes super
  //                           // through the normal call path and always parses a
  //                           // block afterwards (parser.cr parse_var_or_call plus
  //                           // parse_block), so no arguments are required. Token
  //                           // starts are disjoint from the call_args branch.
  //                           | (SUPER | PREVIOUS_DEF) block
  //                           | (SUPER | PREVIOUS_DEF) call_args [block]
  //                          // !DOT: `super.tap do` chains through the postfix rules — a
  //                          // bare argument must not swallow the chained member access,
  //                          // otherwise the trailing block strands. The remaining guards
  //                          // mirror method_call_expression's bare alternative.
  //                          | (SUPER | PREVIOUS_DEF) !DOT !LBRACKET !LBRACE !binary_op_lookahead bare_argument_list [block]
  public static boolean method_call_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, METHOD_CALL_EXPRESSION, "<method call expression>");
    result_ = method_call_expression_0(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression_1(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression_2(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression_3(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression_4(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression_5(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression_6(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression_7(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression_8(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression_9(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression_10(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression_11(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // &<<isRecordDeclaration>> IDENTIFIER (call_args | bare_argument_list) DO !PIPE class_body END
  private static boolean method_call_expression_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_call_expression_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, IDENTIFIER);
    result_ = result_ && method_call_expression_0_2(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DO);
    result_ = result_ && method_call_expression_0_4(builder_, level_ + 1);
    result_ = result_ && class_body(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isRecordDeclaration>>
  private static boolean method_call_expression_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isRecordDeclaration(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // call_args | bare_argument_list
  private static boolean method_call_expression_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_0_2")) return false;
    boolean result_;
    result_ = call_args(builder_, level_ + 1);
    if (!result_) result_ = bare_argument_list(builder_, level_ + 1);
    return result_;
  }

  // !PIPE
  private static boolean method_call_expression_0_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_0_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, PIPE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [DOUBLE_COLON] call_callee !<<isTokenTightAfterPreviousToken>> loose_grouped_postfix_argument_list [block]
  private static boolean method_call_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_call_expression_1_0(builder_, level_ + 1);
    result_ = result_ && call_callee(builder_, level_ + 1);
    result_ = result_ && method_call_expression_1_2(builder_, level_ + 1);
    result_ = result_ && loose_grouped_postfix_argument_list(builder_, level_ + 1);
    result_ = result_ && method_call_expression_1_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean method_call_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_1_0")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean method_call_expression_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_1_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [block]
  private static boolean method_call_expression_1_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_1_4")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // [DOUBLE_COLON] call_callee !<<isTokenTightAfterPreviousToken>> call_args COMMA bare_argument_list [block]
  private static boolean method_call_expression_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_call_expression_2_0(builder_, level_ + 1);
    result_ = result_ && call_callee(builder_, level_ + 1);
    result_ = result_ && method_call_expression_2_2(builder_, level_ + 1);
    result_ = result_ && call_args(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    result_ = result_ && method_call_expression_2_6(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean method_call_expression_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_2_0")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean method_call_expression_2_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_2_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [block]
  private static boolean method_call_expression_2_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_2_6")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // [DOUBLE_COLON] call_callee call_args [block]
  private static boolean method_call_expression_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_call_expression_3_0(builder_, level_ + 1);
    result_ = result_ && call_callee(builder_, level_ + 1);
    result_ = result_ && call_args(builder_, level_ + 1);
    result_ = result_ && method_call_expression_3_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean method_call_expression_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_3_0")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  // [block]
  private static boolean method_call_expression_3_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_3_3")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // [DOUBLE_COLON] call_callee !DOT !LBRACKET !LBRACE !<<isDotBareArgsBinaryOp>> !<<isHeredocBodyOpener>> bare_argument_list [block]
  private static boolean method_call_expression_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_call_expression_4_0(builder_, level_ + 1);
    result_ = result_ && call_callee(builder_, level_ + 1);
    result_ = result_ && method_call_expression_4_2(builder_, level_ + 1);
    result_ = result_ && method_call_expression_4_3(builder_, level_ + 1);
    result_ = result_ && method_call_expression_4_4(builder_, level_ + 1);
    result_ = result_ && method_call_expression_4_5(builder_, level_ + 1);
    result_ = result_ && method_call_expression_4_6(builder_, level_ + 1);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    result_ = result_ && method_call_expression_4_8(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean method_call_expression_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_4_0")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  // !DOT
  private static boolean method_call_expression_4_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_4_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACKET
  private static boolean method_call_expression_4_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_4_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACKET);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACE
  private static boolean method_call_expression_4_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_4_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isDotBareArgsBinaryOp>>
  private static boolean method_call_expression_4_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_4_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isDotBareArgsBinaryOp(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isHeredocBodyOpener>>
  private static boolean method_call_expression_4_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_4_6")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isHeredocBodyOpener(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [block]
  private static boolean method_call_expression_4_8(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_4_8")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // [DOUBLE_COLON] call_callee !<<isTokenTightAfterPreviousToken>> array_literal COMMA bare_argument_list [block]
  private static boolean method_call_expression_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_call_expression_5_0(builder_, level_ + 1);
    result_ = result_ && call_callee(builder_, level_ + 1);
    result_ = result_ && method_call_expression_5_2(builder_, level_ + 1);
    result_ = result_ && array_literal(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    result_ = result_ && method_call_expression_5_6(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean method_call_expression_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_5_0")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean method_call_expression_5_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_5_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [block]
  private static boolean method_call_expression_5_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_5_6")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // [DOUBLE_COLON] call_callee !DOT !LBRACE !<<isDotBareArgsBinaryOp>> !<<isTokenTightAfterPreviousToken>> !<<isHeredocBodyOpener>> bare_argument_list [block]
  private static boolean method_call_expression_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_6")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_call_expression_6_0(builder_, level_ + 1);
    result_ = result_ && call_callee(builder_, level_ + 1);
    result_ = result_ && method_call_expression_6_2(builder_, level_ + 1);
    result_ = result_ && method_call_expression_6_3(builder_, level_ + 1);
    result_ = result_ && method_call_expression_6_4(builder_, level_ + 1);
    result_ = result_ && method_call_expression_6_5(builder_, level_ + 1);
    result_ = result_ && method_call_expression_6_6(builder_, level_ + 1);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    result_ = result_ && method_call_expression_6_8(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean method_call_expression_6_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_6_0")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  // !DOT
  private static boolean method_call_expression_6_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_6_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACE
  private static boolean method_call_expression_6_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_6_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isDotBareArgsBinaryOp>>
  private static boolean method_call_expression_6_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_6_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isDotBareArgsBinaryOp(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isTokenTightAfterPreviousToken>>
  private static boolean method_call_expression_6_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_6_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !<<isHeredocBodyOpener>>
  private static boolean method_call_expression_6_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_6_6")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !isHeredocBodyOpener(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [block]
  private static boolean method_call_expression_6_8(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_6_8")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // [DOUBLE_COLON] bare_call_callee block
  private static boolean method_call_expression_7(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_7")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_call_expression_7_0(builder_, level_ + 1);
    result_ = result_ && bare_call_callee(builder_, level_ + 1);
    result_ = result_ && block(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean method_call_expression_7_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_7_0")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  // bare_call_callee block
  private static boolean method_call_expression_8(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_8")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_call_callee(builder_, level_ + 1);
    result_ = result_ && block(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (SUPER | PREVIOUS_DEF) block
  private static boolean method_call_expression_9(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_9")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_call_expression_9_0(builder_, level_ + 1);
    result_ = result_ && block(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // SUPER | PREVIOUS_DEF
  private static boolean method_call_expression_9_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_9_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, SUPER);
    if (!result_) result_ = consumeToken(builder_, PREVIOUS_DEF);
    return result_;
  }

  // (SUPER | PREVIOUS_DEF) call_args [block]
  private static boolean method_call_expression_10(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_10")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_call_expression_10_0(builder_, level_ + 1);
    result_ = result_ && call_args(builder_, level_ + 1);
    result_ = result_ && method_call_expression_10_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // SUPER | PREVIOUS_DEF
  private static boolean method_call_expression_10_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_10_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, SUPER);
    if (!result_) result_ = consumeToken(builder_, PREVIOUS_DEF);
    return result_;
  }

  // [block]
  private static boolean method_call_expression_10_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_10_2")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // (SUPER | PREVIOUS_DEF) !DOT !LBRACKET !LBRACE !binary_op_lookahead bare_argument_list [block]
  private static boolean method_call_expression_11(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_11")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = method_call_expression_11_0(builder_, level_ + 1);
    result_ = result_ && method_call_expression_11_1(builder_, level_ + 1);
    result_ = result_ && method_call_expression_11_2(builder_, level_ + 1);
    result_ = result_ && method_call_expression_11_3(builder_, level_ + 1);
    result_ = result_ && method_call_expression_11_4(builder_, level_ + 1);
    result_ = result_ && bare_argument_list(builder_, level_ + 1);
    result_ = result_ && method_call_expression_11_6(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // SUPER | PREVIOUS_DEF
  private static boolean method_call_expression_11_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_11_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, SUPER);
    if (!result_) result_ = consumeToken(builder_, PREVIOUS_DEF);
    return result_;
  }

  // !DOT
  private static boolean method_call_expression_11_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_11_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, DOT);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACKET
  private static boolean method_call_expression_11_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_11_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACKET);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !LBRACE
  private static boolean method_call_expression_11_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_11_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LBRACE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !binary_op_lookahead
  private static boolean method_call_expression_11_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_11_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !binary_op_lookahead(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [block]
  private static boolean method_call_expression_11_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_call_expression_11_6")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // ABSTRACT DEF method_name [LPAREN NLS parameter_list NLS RPAREN] [COLON type_reference] [FORALL CONSTANT (COMMA CONSTANT)*]
  //                     | DEF method_name [LPAREN NLS parameter_list NLS RPAREN] [COLON type_reference] [FORALL CONSTANT (COMMA CONSTANT)*] method_body END
  public static boolean method_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition")) return false;
    if (!nextTokenIs(builder_, "<method definition>", ABSTRACT, DEF)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, METHOD_DEFINITION, "<method definition>");
    result_ = method_definition_0(builder_, level_ + 1);
    if (!result_) result_ = method_definition_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // ABSTRACT DEF method_name [LPAREN NLS parameter_list NLS RPAREN] [COLON type_reference] [FORALL CONSTANT (COMMA CONSTANT)*]
  private static boolean method_definition_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_0")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_);
    result_ = consumeTokens(builder_, 2, ABSTRACT, DEF);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, method_name(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, method_definition_0_3(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, method_definition_0_4(builder_, level_ + 1)) && result_;
    result_ = pinned_ && method_definition_0_5(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [LPAREN NLS parameter_list NLS RPAREN]
  private static boolean method_definition_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_0_3")) return false;
    method_definition_0_3_0(builder_, level_ + 1);
    return true;
  }

  // LPAREN NLS parameter_list NLS RPAREN
  private static boolean method_definition_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_0_3_0")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, parameter_list(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, RPAREN) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [COLON type_reference]
  private static boolean method_definition_0_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_0_4")) return false;
    method_definition_0_4_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean method_definition_0_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_0_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [FORALL CONSTANT (COMMA CONSTANT)*]
  private static boolean method_definition_0_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_0_5")) return false;
    method_definition_0_5_0(builder_, level_ + 1);
    return true;
  }

  // FORALL CONSTANT (COMMA CONSTANT)*
  private static boolean method_definition_0_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_0_5_0")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_);
    result_ = consumeTokens(builder_, 2, FORALL, CONSTANT);
    pinned_ = result_; // pin = 2
    result_ = result_ && method_definition_0_5_0_2(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // (COMMA CONSTANT)*
  private static boolean method_definition_0_5_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_0_5_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!method_definition_0_5_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "method_definition_0_5_0_2", pos_)) break;
    }
    return true;
  }

  // COMMA CONSTANT
  private static boolean method_definition_0_5_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_0_5_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 2, COMMA, CONSTANT);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DEF method_name [LPAREN NLS parameter_list NLS RPAREN] [COLON type_reference] [FORALL CONSTANT (COMMA CONSTANT)*] method_body END
  private static boolean method_definition_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_1")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_);
    result_ = consumeToken(builder_, DEF);
    result_ = result_ && method_name(builder_, level_ + 1);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, method_definition_1_2(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, method_definition_1_3(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, method_definition_1_4(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, method_body(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [LPAREN NLS parameter_list NLS RPAREN]
  private static boolean method_definition_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_1_2")) return false;
    method_definition_1_2_0(builder_, level_ + 1);
    return true;
  }

  // LPAREN NLS parameter_list NLS RPAREN
  private static boolean method_definition_1_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_1_2_0")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, parameter_list(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, RPAREN) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [COLON type_reference]
  private static boolean method_definition_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_1_3")) return false;
    method_definition_1_3_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean method_definition_1_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_1_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [FORALL CONSTANT (COMMA CONSTANT)*]
  private static boolean method_definition_1_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_1_4")) return false;
    method_definition_1_4_0(builder_, level_ + 1);
    return true;
  }

  // FORALL CONSTANT (COMMA CONSTANT)*
  private static boolean method_definition_1_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_1_4_0")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_);
    result_ = consumeTokens(builder_, 2, FORALL, CONSTANT);
    pinned_ = result_; // pin = 2
    result_ = result_ && method_definition_1_4_0_2(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // (COMMA CONSTANT)*
  private static boolean method_definition_1_4_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_1_4_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!method_definition_1_4_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "method_definition_1_4_0_2", pos_)) break;
    }
    return true;
  }

  // COMMA CONSTANT
  private static boolean method_definition_1_4_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_1_4_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 2, COMMA, CONSTANT);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // DEF method_name [LPAREN NLS parameter_list NLS RPAREN] [COLON type_reference] [FORALL CONSTANT (COMMA CONSTANT)*]
  static boolean method_definition_header(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_header")) return false;
    if (!nextTokenIs(builder_, DEF)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DEF);
    result_ = result_ && method_name(builder_, level_ + 1);
    result_ = result_ && method_definition_header_2(builder_, level_ + 1);
    result_ = result_ && method_definition_header_3(builder_, level_ + 1);
    result_ = result_ && method_definition_header_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [LPAREN NLS parameter_list NLS RPAREN]
  private static boolean method_definition_header_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_header_2")) return false;
    method_definition_header_2_0(builder_, level_ + 1);
    return true;
  }

  // LPAREN NLS parameter_list NLS RPAREN
  private static boolean method_definition_header_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_header_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && parameter_list(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COLON type_reference]
  private static boolean method_definition_header_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_header_3")) return false;
    method_definition_header_3_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean method_definition_header_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_header_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [FORALL CONSTANT (COMMA CONSTANT)*]
  private static boolean method_definition_header_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_header_4")) return false;
    method_definition_header_4_0(builder_, level_ + 1);
    return true;
  }

  // FORALL CONSTANT (COMMA CONSTANT)*
  private static boolean method_definition_header_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_header_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, FORALL, CONSTANT);
    result_ = result_ && method_definition_header_4_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA CONSTANT)*
  private static boolean method_definition_header_4_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_header_4_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!method_definition_header_4_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "method_definition_header_4_0_2", pos_)) break;
    }
    return true;
  }

  // COMMA CONSTANT
  private static boolean method_definition_header_4_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_definition_header_4_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, COMMA, CONSTANT);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // BACKTICK
  //               |  IDENTIFIER ASSIGN
  //               // Keyword setters (`def private=(value)` in types.cr): the
  //               // compiler accepts any keyword plus `=` as a setter name, while
  //               // operators stay invalid — hence keyword_identifier, not the
  //               // wider keyword_as_method. Setter forms precede plain names.
  //               |  keyword_identifier ASSIGN
  //               | SELF DOT IDENTIFIER ASSIGN
  //               | SELF DOT keyword_identifier ASSIGN
  //               // `def {{type.id}}.from_digits(...)` — macro-interpolated receiver
  //               // (int.cr inside `macro expand_...` for-loops). Must precede the
  //               // fragment compounds: a committed plain compound would strand the
  //               // receiver's DOT and fail the whole definition (PEG).
  //               | macro_interpolation DOT (IDENTIFIER ASSIGN | IDENTIFIER | keyword_as_method | operator_method_name)
  //                // Compound generated names mix interpolations with literal
  //                // fragments: `def {{ type.id }}_{{ method.id }}(path)` (kemal
  //                // filter DSL) and `def to_i{{ n }} : Int{{ n }}` (stdlib big_int,
  //                // identifier-first). Both directions require at least one
  //                // interpolation so plain `def foo bar` stays invalid, and both
  //                // precede the plain forms (PEG longest-match-first). The
  //                // trailing ASSIGN covers `def {{mapping[0].id}}=(value)`
  //                // (io_uring.cr), mirroring IDENTIFIER ASSIGN leniency.
  //                | macro_spliced_name [ASSIGN]
  //                | IDENTIFIER
  //                | SELF DOT macro_spliced_name [ASSIGN]
  //                | SELF DOT (IDENTIFIER | CONSTANT | keyword_as_method | operator_method_name | macro_interpolation)
  //                // Explicitly qualified receivers (`def Time::Location.new(...)` in
  //                // json/from_json.cr and yaml/from_yaml.cr): a constant path of one
  //                // or more segments followed by the method target. Starts with
  //                // CONSTANT (no leading `::`, which the compiler rejects) and
  //                // admits no generic arguments. Positioned exactly where the old
  //                // single-segment `CONSTANT DOT` alternative was, after the
  //                // CONSTANT-leading macro-spliced forms (PEG longest-match-first).
  //                | CONSTANT (DOUBLE_COLON CONSTANT)* DOT qualified_method_target
  //                // `def &{{op.id}}(other : {{int2.id}}) : self` — operator-headed
  //                // generated names inside {% for %} bodies (primitives.cr bitwise
  //                // ops). Must PRECEDE the bare operator alternative: PEG commits
  //                // `operator_method_name` alone and strands the interpolation.
  //                | operator_method_name macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)*
  //                 | keyword_as_method
  //                 | operator_method_name
  static boolean method_name(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, BACKTICK);
    if (!result_) result_ = parseTokens(builder_, 0, IDENTIFIER, ASSIGN);
    if (!result_) result_ = method_name_2(builder_, level_ + 1);
    if (!result_) result_ = parseTokens(builder_, 0, SELF, DOT, IDENTIFIER, ASSIGN);
    if (!result_) result_ = method_name_4(builder_, level_ + 1);
    if (!result_) result_ = method_name_5(builder_, level_ + 1);
    if (!result_) result_ = method_name_6(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = method_name_8(builder_, level_ + 1);
    if (!result_) result_ = method_name_9(builder_, level_ + 1);
    if (!result_) result_ = method_name_10(builder_, level_ + 1);
    if (!result_) result_ = method_name_11(builder_, level_ + 1);
    if (!result_) result_ = keyword_as_method(builder_, level_ + 1);
    if (!result_) result_ = operator_method_name(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // keyword_identifier ASSIGN
  private static boolean method_name_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = keyword_identifier(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, ASSIGN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // SELF DOT keyword_identifier ASSIGN
  private static boolean method_name_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, SELF, DOT);
    result_ = result_ && keyword_identifier(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, ASSIGN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_interpolation DOT (IDENTIFIER ASSIGN | IDENTIFIER | keyword_as_method | operator_method_name)
  private static boolean method_name_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_interpolation(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOT);
    result_ = result_ && method_name_5_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER ASSIGN | IDENTIFIER | keyword_as_method | operator_method_name
  private static boolean method_name_5_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_5_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parseTokens(builder_, 0, IDENTIFIER, ASSIGN);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_as_method(builder_, level_ + 1);
    if (!result_) result_ = operator_method_name(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // macro_spliced_name [ASSIGN]
  private static boolean method_name_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_6")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_spliced_name(builder_, level_ + 1);
    result_ = result_ && method_name_6_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [ASSIGN]
  private static boolean method_name_6_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_6_1")) return false;
    consumeToken(builder_, ASSIGN);
    return true;
  }

  // SELF DOT macro_spliced_name [ASSIGN]
  private static boolean method_name_8(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_8")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, SELF, DOT);
    result_ = result_ && macro_spliced_name(builder_, level_ + 1);
    result_ = result_ && method_name_8_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [ASSIGN]
  private static boolean method_name_8_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_8_3")) return false;
    consumeToken(builder_, ASSIGN);
    return true;
  }

  // SELF DOT (IDENTIFIER | CONSTANT | keyword_as_method | operator_method_name | macro_interpolation)
  private static boolean method_name_9(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_9")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, SELF, DOT);
    result_ = result_ && method_name_9_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | CONSTANT | keyword_as_method | operator_method_name | macro_interpolation
  private static boolean method_name_9_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_9_2")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = keyword_as_method(builder_, level_ + 1);
    if (!result_) result_ = operator_method_name(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  // CONSTANT (DOUBLE_COLON CONSTANT)* DOT qualified_method_target
  private static boolean method_name_10(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_10")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, CONSTANT);
    result_ = result_ && method_name_10_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOT);
    result_ = result_ && qualified_method_target(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (DOUBLE_COLON CONSTANT)*
  private static boolean method_name_10_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_10_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!method_name_10_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "method_name_10_1", pos_)) break;
    }
    return true;
  }

  // DOUBLE_COLON CONSTANT
  private static boolean method_name_10_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_10_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, DOUBLE_COLON, CONSTANT);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // operator_method_name macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)*
  private static boolean method_name_11(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_11")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = operator_method_name(builder_, level_ + 1);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    result_ = result_ && method_name_11_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (IDENTIFIER | CONSTANT | macro_interpolation)*
  private static boolean method_name_11_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_11_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!method_name_11_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "method_name_11_2", pos_)) break;
    }
    return true;
  }

  // IDENTIFIER | CONSTANT | macro_interpolation
  private static boolean method_name_11_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "method_name_11_2_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // MODULE type_name [type_parameters] class_body END
  public static boolean module_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "module_definition")) return false;
    if (!nextTokenIs(builder_, MODULE)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, MODULE_DEFINITION, null);
    result_ = consumeToken(builder_, MODULE);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, type_name(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, module_definition_2(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, class_body(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [type_parameters]
  private static boolean module_definition_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "module_definition_2")) return false;
    type_parameters(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // indexed_assignment_target (LBRACKET indexed_assignment_index RBRACKET)+
  static boolean multi_assign_indexed_target(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_indexed_target")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = indexed_assignment_target(builder_, level_ + 1);
    result_ = result_ && multi_assign_indexed_target_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (LBRACKET indexed_assignment_index RBRACKET)+
  private static boolean multi_assign_indexed_target_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_indexed_target_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = multi_assign_indexed_target_1_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!multi_assign_indexed_target_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "multi_assign_indexed_target_1", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LBRACKET indexed_assignment_index RBRACKET
  private static boolean multi_assign_indexed_target_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_indexed_target_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACKET);
    result_ = result_ && indexed_assignment_index(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // IDENTIFIER | CONSTANT | keyword_as_method | macro_interpolation
  static boolean multi_assign_member_name(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_member_name")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = keyword_as_method(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // SELF | variable | CONSTANT
  static boolean multi_assign_member_root(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_member_root")) return false;
    boolean result_;
    result_ = consumeToken(builder_, SELF);
    if (!result_) result_ = variable(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    return result_;
  }

  /* ********************************************************** */
  // multi_assign_member_root (DOT multi_assign_member_name)+
  static boolean multi_assign_member_target(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_member_target")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = multi_assign_member_root(builder_, level_ + 1);
    result_ = result_ && multi_assign_member_target_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (DOT multi_assign_member_name)+
  private static boolean multi_assign_member_target_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_member_target_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = multi_assign_member_target_1_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!multi_assign_member_target_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "multi_assign_member_target_1", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOT multi_assign_member_name
  private static boolean multi_assign_member_target_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_member_target_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOT);
    result_ = result_ && multi_assign_member_name(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // STAR (multi_assign_indexed_target | multi_assign_member_target | variable | UNDERSCORE)
  //                        | multi_assign_indexed_target
  //                        | multi_assign_member_target
  //                        | variable [COLON type_reference]
  //                        // Bare macro-generated targets (`{{operand.var}}, ip = ...`
  //                        // in disassembler.cr — verified against the real compiler:
  //                        // `{{a}}, b = 1, 2` assigns the generated variable).
  //                        // `{{` starts no other target alternative.
  //                        | macro_interpolation
  //                        | UNDERSCORE
  //                        | LPAREN multi_assign_target COMMA multi_assign_target_list RPAREN
  public static boolean multi_assign_target(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_target")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, MULTI_ASSIGN_TARGET, "<multi assign target>");
    result_ = multi_assign_target_0(builder_, level_ + 1);
    if (!result_) result_ = multi_assign_indexed_target(builder_, level_ + 1);
    if (!result_) result_ = multi_assign_member_target(builder_, level_ + 1);
    if (!result_) result_ = multi_assign_target_3(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, UNDERSCORE);
    if (!result_) result_ = multi_assign_target_6(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // STAR (multi_assign_indexed_target | multi_assign_member_target | variable | UNDERSCORE)
  private static boolean multi_assign_target_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_target_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, STAR);
    result_ = result_ && multi_assign_target_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // multi_assign_indexed_target | multi_assign_member_target | variable | UNDERSCORE
  private static boolean multi_assign_target_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_target_0_1")) return false;
    boolean result_;
    result_ = multi_assign_indexed_target(builder_, level_ + 1);
    if (!result_) result_ = multi_assign_member_target(builder_, level_ + 1);
    if (!result_) result_ = variable(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, UNDERSCORE);
    return result_;
  }

  // variable [COLON type_reference]
  private static boolean multi_assign_target_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_target_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = variable(builder_, level_ + 1);
    result_ = result_ && multi_assign_target_3_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COLON type_reference]
  private static boolean multi_assign_target_3_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_target_3_1")) return false;
    multi_assign_target_3_1_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean multi_assign_target_3_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_target_3_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LPAREN multi_assign_target COMMA multi_assign_target_list RPAREN
  private static boolean multi_assign_target_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_target_6")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && multi_assign_target(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && multi_assign_target_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // multi_assign_target (COMMA NLS multi_assign_target)*
  static boolean multi_assign_target_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_target_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = multi_assign_target(builder_, level_ + 1);
    result_ = result_ && multi_assign_target_list_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA NLS multi_assign_target)*
  private static boolean multi_assign_target_list_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_target_list_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!multi_assign_target_list_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "multi_assign_target_list_1", pos_)) break;
    }
    return true;
  }

  // COMMA NLS multi_assign_target
  private static boolean multi_assign_target_list_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_target_list_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && multi_assign_target(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // (nested_indexed_assignment | nested_assignment | expression) (COMMA (nested_indexed_assignment | nested_assignment | expression))*
  static boolean multi_assign_values(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_values")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = multi_assign_values_0(builder_, level_ + 1);
    result_ = result_ && multi_assign_values_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // nested_indexed_assignment | nested_assignment | expression
  private static boolean multi_assign_values_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_values_0")) return false;
    boolean result_;
    result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  // (COMMA (nested_indexed_assignment | nested_assignment | expression))*
  private static boolean multi_assign_values_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_values_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!multi_assign_values_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "multi_assign_values_1", pos_)) break;
    }
    return true;
  }

  // COMMA (nested_indexed_assignment | nested_assignment | expression)
  private static boolean multi_assign_values_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_values_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && multi_assign_values_1_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // nested_indexed_assignment | nested_assignment | expression
  private static boolean multi_assign_values_1_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assign_values_1_0_1")) return false;
    boolean result_;
    result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // multi_assign_target COMMA NLS multi_assign_target_list ASSIGN NLS multi_assign_values [postfix_modifier] [heredoc_bodies]
  public static boolean multi_assignment(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assignment")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, MULTI_ASSIGNMENT, "<multi assignment>");
    result_ = multi_assign_target(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && multi_assign_target_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, ASSIGN);
    pinned_ = result_; // pin = 5
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, multi_assign_values(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, multi_assignment_7(builder_, level_ + 1)) && result_;
    result_ = pinned_ && multi_assignment_8(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [postfix_modifier]
  private static boolean multi_assignment_7(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assignment_7")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  // [heredoc_bodies]
  private static boolean multi_assignment_8(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multi_assignment_8")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // power_expression ((STAR | SLASH | DOUBLE_SLASH | PERCENT | WRAP_STAR) NLS power_expression)*
  static boolean multiplicative_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multiplicative_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = power_expression(builder_, level_ + 1);
    result_ = result_ && multiplicative_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ((STAR | SLASH | DOUBLE_SLASH | PERCENT | WRAP_STAR) NLS power_expression)*
  private static boolean multiplicative_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multiplicative_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!multiplicative_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "multiplicative_expression_1", pos_)) break;
    }
    return true;
  }

  // (STAR | SLASH | DOUBLE_SLASH | PERCENT | WRAP_STAR) NLS power_expression
  private static boolean multiplicative_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multiplicative_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = multiplicative_expression_1_0_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && power_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // STAR | SLASH | DOUBLE_SLASH | PERCENT | WRAP_STAR
  private static boolean multiplicative_expression_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "multiplicative_expression_1_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, SLASH);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_SLASH);
    if (!result_) result_ = consumeToken(builder_, PERCENT);
    if (!result_) result_ = consumeToken(builder_, WRAP_STAR);
    return result_;
  }

  /* ********************************************************** */
  // (IDENTIFIER | keyword_identifier | string_label | macro_interpolation) macro_fragment_suffix* compact_colon NLS (control_value | expression)
  static boolean named_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_argument")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_);
    result_ = named_argument_0(builder_, level_ + 1);
    result_ = result_ && named_argument_1(builder_, level_ + 1);
    result_ = result_ && compact_colon(builder_, level_ + 1);
    pinned_ = result_; // pin = 3
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && named_argument_4(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // IDENTIFIER | keyword_identifier | string_label | macro_interpolation
  private static boolean named_argument_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_argument_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    if (!result_) result_ = string_label(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  // macro_fragment_suffix*
  private static boolean named_argument_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_argument_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_fragment_suffix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "named_argument_1", pos_)) break;
    }
    return true;
  }

  // control_value | expression
  private static boolean named_argument_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_argument_4")) return false;
    boolean result_;
    result_ = control_value(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // (IDENTIFIER | keyword_identifier | string_label | macro_interpolation) compact_colon NLS
  //     (control_value | absolute_namespace_bare_expression [ASSIGN bare_expression] | bare_expression [ASSIGN bare_expression])
  static boolean named_bare_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_bare_argument")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_);
    result_ = named_bare_argument_0(builder_, level_ + 1);
    result_ = result_ && compact_colon(builder_, level_ + 1);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && named_bare_argument_3(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // IDENTIFIER | keyword_identifier | string_label | macro_interpolation
  private static boolean named_bare_argument_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_bare_argument_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    if (!result_) result_ = string_label(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  // control_value | absolute_namespace_bare_expression [ASSIGN bare_expression] | bare_expression [ASSIGN bare_expression]
  private static boolean named_bare_argument_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_bare_argument_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = control_value(builder_, level_ + 1);
    if (!result_) result_ = named_bare_argument_3_1(builder_, level_ + 1);
    if (!result_) result_ = named_bare_argument_3_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // absolute_namespace_bare_expression [ASSIGN bare_expression]
  private static boolean named_bare_argument_3_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_bare_argument_3_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = absolute_namespace_bare_expression(builder_, level_ + 1);
    result_ = result_ && named_bare_argument_3_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [ASSIGN bare_expression]
  private static boolean named_bare_argument_3_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_bare_argument_3_1_1")) return false;
    named_bare_argument_3_1_1_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN bare_expression
  private static boolean named_bare_argument_3_1_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_bare_argument_3_1_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && bare_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // bare_expression [ASSIGN bare_expression]
  private static boolean named_bare_argument_3_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_bare_argument_3_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = bare_expression(builder_, level_ + 1);
    result_ = result_ && named_bare_argument_3_2_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [ASSIGN bare_expression]
  private static boolean named_bare_argument_3_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_bare_argument_3_2_1")) return false;
    named_bare_argument_3_2_1_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN bare_expression
  private static boolean named_bare_argument_3_2_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_bare_argument_3_2_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && bare_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // (IDENTIFIER | keyword_identifier | macro_interpolation) spaced_colon NLS type_reference [named_type_default]
  static boolean named_type_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_type_argument")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_);
    result_ = named_type_argument_0(builder_, level_ + 1);
    result_ = result_ && spaced_colon(builder_, level_ + 1);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, type_reference(builder_, level_ + 1)) && result_;
    result_ = pinned_ && named_type_argument_4(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // IDENTIFIER | keyword_identifier | macro_interpolation
  private static boolean named_type_argument_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_type_argument_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  // [named_type_default]
  private static boolean named_type_argument_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_type_argument_4")) return false;
    named_type_default(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // (IDENTIFIER | keyword_identifier | instance_var_access | class_var_access | macro_interpolation) spaced_colon type_reference [named_type_default]
  static boolean named_type_bare_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_type_bare_argument")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = named_type_bare_argument_0(builder_, level_ + 1);
    result_ = result_ && spaced_colon(builder_, level_ + 1);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && named_type_bare_argument_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | keyword_identifier | instance_var_access | class_var_access | macro_interpolation
  private static boolean named_type_bare_argument_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_type_bare_argument_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    if (!result_) result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  // [named_type_default]
  private static boolean named_type_bare_argument_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_type_bare_argument_3")) return false;
    named_type_default(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // ASSIGN (assignment | expression)
  static boolean named_type_default(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_type_default")) return false;
    if (!nextTokenIs(builder_, ASSIGN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && named_type_default_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // assignment | expression
  private static boolean named_type_default_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "named_type_default_1")) return false;
    boolean result_;
    result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // DOUBLE_COLON (CONSTANT | macro_interpolation) macro_fragment_suffix*
  public static boolean namespace_access(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "namespace_access")) return false;
    if (!nextTokenIs(builder_, DOUBLE_COLON)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOUBLE_COLON);
    result_ = result_ && namespace_access_1(builder_, level_ + 1);
    result_ = result_ && namespace_access_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, NAMESPACE_ACCESS, result_);
    return result_;
  }

  // CONSTANT | macro_interpolation
  private static boolean namespace_access_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "namespace_access_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  // macro_fragment_suffix*
  private static boolean namespace_access_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "namespace_access_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_fragment_suffix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "namespace_access_2", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // variable assign_op NLS (nested_assignment | nested_indexed_assignment | expression)
  public static boolean nested_assignment(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "nested_assignment")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, NESTED_ASSIGNMENT, "<nested assignment>");
    result_ = variable(builder_, level_ + 1);
    result_ = result_ && assign_op(builder_, level_ + 1);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && nested_assignment_3(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // nested_assignment | nested_indexed_assignment | expression
  private static boolean nested_assignment_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "nested_assignment_3")) return false;
    boolean result_;
    result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // binary_op_lookahead | (DOTDOT | DOTDOTDOT)
  static boolean nested_call_lookahead(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "nested_call_lookahead")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = binary_op_lookahead(builder_, level_ + 1);
    if (!result_) result_ = nested_call_lookahead_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOTDOT | DOTDOTDOT
  private static boolean nested_call_lookahead_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "nested_call_lookahead_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, DOTDOT);
    if (!result_) result_ = consumeToken(builder_, DOTDOTDOT);
    return result_;
  }

  /* ********************************************************** */
  // indexed_assignment_target (LBRACKET indexed_assignment_index RBRACKET)+ assign_op NLS (indexed_assignment | nested_assignment | expression)
  public static boolean nested_indexed_assignment(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "nested_indexed_assignment")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, NESTED_INDEXED_ASSIGNMENT, "<nested indexed assignment>");
    result_ = indexed_assignment_target(builder_, level_ + 1);
    result_ = result_ && nested_indexed_assignment_1(builder_, level_ + 1);
    result_ = result_ && assign_op(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && nested_indexed_assignment_4(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (LBRACKET indexed_assignment_index RBRACKET)+
  private static boolean nested_indexed_assignment_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "nested_indexed_assignment_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = nested_indexed_assignment_1_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!nested_indexed_assignment_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "nested_indexed_assignment_1", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LBRACKET indexed_assignment_index RBRACKET
  private static boolean nested_indexed_assignment_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "nested_indexed_assignment_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACKET);
    result_ = result_ && indexed_assignment_index(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // indexed_assignment | nested_assignment | expression
  private static boolean nested_indexed_assignment_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "nested_indexed_assignment_4")) return false;
    boolean result_;
    result_ = indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // NEXT postfix_modifier
  //                  | NEXT abrupt_value_list [postfix_modifier] [heredoc_bodies]
  //                  | NEXT
  public static boolean next_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "next_statement")) return false;
    if (!nextTokenIs(builder_, NEXT)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = next_statement_0(builder_, level_ + 1);
    if (!result_) result_ = next_statement_1(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, NEXT);
    exit_section_(builder_, marker_, NEXT_STATEMENT, result_);
    return result_;
  }

  // NEXT postfix_modifier
  private static boolean next_statement_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "next_statement_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEXT);
    result_ = result_ && postfix_modifier(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NEXT abrupt_value_list [postfix_modifier] [heredoc_bodies]
  private static boolean next_statement_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "next_statement_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEXT);
    result_ = result_ && abrupt_value_list(builder_, level_ + 1);
    result_ = result_ && next_statement_1_2(builder_, level_ + 1);
    result_ = result_ && next_statement_1_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [postfix_modifier]
  private static boolean next_statement_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "next_statement_1_2")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  // [heredoc_bodies]
  private static boolean next_statement_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "next_statement_1_3")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // OFFSETOF LPAREN NLS type_reference COMMA NLS (instance_var_access | INTEGER_LITERAL) NLS RPAREN
  public static boolean offsetof_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "offsetof_expression")) return false;
    if (!nextTokenIs(builder_, OFFSETOF)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, OFFSETOF_EXPRESSION, null);
    result_ = consumeTokens(builder_, 1, OFFSETOF, LPAREN);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, type_reference(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, consumeToken(builder_, COMMA)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, offsetof_expression_6(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, RPAREN) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // instance_var_access | INTEGER_LITERAL
  private static boolean offsetof_expression_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "offsetof_expression_6")) return false;
    boolean result_;
    result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, INTEGER_LITERAL);
    return result_;
  }

  /* ********************************************************** */
  // PLUS | MINUS | STAR | SLASH | PERCENT | AMPERSAND | PIPE | CARET | TILDE
  //                                | WRAP_PLUS | WRAP_MINUS | WRAP_STAR | WRAP_DOUBLE_STAR
  //                                 | DOUBLE_STAR | LSHIFT | RSHIFT | EQ | NEQ | LT | GT | LTE | GTE
  //                                 | SPACESHIP | CASE_EQ | MATCH_OP | BANG_TILDE
  //                                 | LBRACKET RBRACKET ASSIGN | LBRACKET RBRACKET QUESTION | LBRACKET RBRACKET
  static boolean operator_method_name(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "operator_method_name")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PLUS);
    if (!result_) result_ = consumeToken(builder_, MINUS);
    if (!result_) result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, SLASH);
    if (!result_) result_ = consumeToken(builder_, PERCENT);
    if (!result_) result_ = consumeToken(builder_, AMPERSAND);
    if (!result_) result_ = consumeToken(builder_, PIPE);
    if (!result_) result_ = consumeToken(builder_, CARET);
    if (!result_) result_ = consumeToken(builder_, TILDE);
    if (!result_) result_ = consumeToken(builder_, WRAP_PLUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_MINUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_STAR);
    if (!result_) result_ = consumeToken(builder_, WRAP_DOUBLE_STAR);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_STAR);
    if (!result_) result_ = consumeToken(builder_, LSHIFT);
    if (!result_) result_ = consumeToken(builder_, RSHIFT);
    if (!result_) result_ = consumeToken(builder_, EQ);
    if (!result_) result_ = consumeToken(builder_, NEQ);
    if (!result_) result_ = consumeToken(builder_, LT);
    if (!result_) result_ = consumeToken(builder_, GT);
    if (!result_) result_ = consumeToken(builder_, LTE);
    if (!result_) result_ = consumeToken(builder_, GTE);
    if (!result_) result_ = consumeToken(builder_, SPACESHIP);
    if (!result_) result_ = consumeToken(builder_, CASE_EQ);
    if (!result_) result_ = consumeToken(builder_, MATCH_OP);
    if (!result_) result_ = consumeToken(builder_, BANG_TILDE);
    if (!result_) result_ = parseTokens(builder_, 0, LBRACKET, RBRACKET, ASSIGN);
    if (!result_) result_ = parseTokens(builder_, 0, LBRACKET, RBRACKET, QUESTION);
    if (!result_) result_ = parseTokens(builder_, 0, LBRACKET, RBRACKET);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // COLON &<<isTokenTightAfterPreviousToken>> (PLUS | MINUS | STAR | DOUBLE_STAR | SLASH | DOUBLE_SLASH
  //                            | EQ | CASE_EQ | MATCH_OP | BANG | NEQ | BANG_TILDE
  //                            | LT | LTE | SPACESHIP | LSHIFT | GT | GTE | RSHIFT
  //                            | AMPERSAND | WRAP_PLUS | WRAP_MINUS | WRAP_STAR | WRAP_DOUBLE_STAR
  //                            | PIPE | CARET | TILDE | PERCENT
  //                            | LBRACKET RBRACKET [ASSIGN | QUESTION])
  public static boolean operator_symbol(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "operator_symbol")) return false;
    if (!nextTokenIs(builder_, COLON)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && operator_symbol_1(builder_, level_ + 1);
    result_ = result_ && operator_symbol_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, OPERATOR_SYMBOL, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean operator_symbol_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "operator_symbol_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // PLUS | MINUS | STAR | DOUBLE_STAR | SLASH | DOUBLE_SLASH
  //                            | EQ | CASE_EQ | MATCH_OP | BANG | NEQ | BANG_TILDE
  //                            | LT | LTE | SPACESHIP | LSHIFT | GT | GTE | RSHIFT
  //                            | AMPERSAND | WRAP_PLUS | WRAP_MINUS | WRAP_STAR | WRAP_DOUBLE_STAR
  //                            | PIPE | CARET | TILDE | PERCENT
  //                            | LBRACKET RBRACKET [ASSIGN | QUESTION]
  private static boolean operator_symbol_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "operator_symbol_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PLUS);
    if (!result_) result_ = consumeToken(builder_, MINUS);
    if (!result_) result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_STAR);
    if (!result_) result_ = consumeToken(builder_, SLASH);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_SLASH);
    if (!result_) result_ = consumeToken(builder_, EQ);
    if (!result_) result_ = consumeToken(builder_, CASE_EQ);
    if (!result_) result_ = consumeToken(builder_, MATCH_OP);
    if (!result_) result_ = consumeToken(builder_, BANG);
    if (!result_) result_ = consumeToken(builder_, NEQ);
    if (!result_) result_ = consumeToken(builder_, BANG_TILDE);
    if (!result_) result_ = consumeToken(builder_, LT);
    if (!result_) result_ = consumeToken(builder_, LTE);
    if (!result_) result_ = consumeToken(builder_, SPACESHIP);
    if (!result_) result_ = consumeToken(builder_, LSHIFT);
    if (!result_) result_ = consumeToken(builder_, GT);
    if (!result_) result_ = consumeToken(builder_, GTE);
    if (!result_) result_ = consumeToken(builder_, RSHIFT);
    if (!result_) result_ = consumeToken(builder_, AMPERSAND);
    if (!result_) result_ = consumeToken(builder_, WRAP_PLUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_MINUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_STAR);
    if (!result_) result_ = consumeToken(builder_, WRAP_DOUBLE_STAR);
    if (!result_) result_ = consumeToken(builder_, PIPE);
    if (!result_) result_ = consumeToken(builder_, CARET);
    if (!result_) result_ = consumeToken(builder_, TILDE);
    if (!result_) result_ = consumeToken(builder_, PERCENT);
    if (!result_) result_ = operator_symbol_2_28(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LBRACKET RBRACKET [ASSIGN | QUESTION]
  private static boolean operator_symbol_2_28(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "operator_symbol_2_28")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, LBRACKET, RBRACKET);
    result_ = result_ && operator_symbol_2_28_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [ASSIGN | QUESTION]
  private static boolean operator_symbol_2_28_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "operator_symbol_2_28_2")) return false;
    operator_symbol_2_28_2_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN | QUESTION
  private static boolean operator_symbol_2_28_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "operator_symbol_2_28_2_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, ASSIGN);
    if (!result_) result_ = consumeToken(builder_, QUESTION);
    return result_;
  }

  /* ********************************************************** */
  // xor_expression (PIPE NLS xor_expression)*
  static boolean or_bitwise_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "or_bitwise_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = xor_expression(builder_, level_ + 1);
    result_ = result_ && or_bitwise_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (PIPE NLS xor_expression)*
  private static boolean or_bitwise_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "or_bitwise_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!or_bitwise_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "or_bitwise_expression_1", pos_)) break;
    }
    return true;
  }

  // PIPE NLS xor_expression
  private static boolean or_bitwise_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "or_bitwise_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PIPE);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && xor_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // and_expression (OR_OR macro_argument_trivia and_expression)*
  static boolean or_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "or_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = and_expression(builder_, level_ + 1);
    result_ = result_ && or_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (OR_OR macro_argument_trivia and_expression)*
  private static boolean or_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "or_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!or_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "or_expression_1", pos_)) break;
    }
    return true;
  }

  // OR_OR macro_argument_trivia and_expression
  private static boolean or_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "or_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, OR_OR);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && and_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // OUT NLS (IDENTIFIER | INSTANCE_VAR)
  static boolean out_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "out_argument")) return false;
    if (!nextTokenIs(builder_, OUT)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, OUT);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && out_argument_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | INSTANCE_VAR
  private static boolean out_argument_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "out_argument_2")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, INSTANCE_VAR);
    return result_;
  }

  /* ********************************************************** */
  // (annotation_usage | macro_control) NLS
  static boolean param_prefix(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "param_prefix")) return false;
    if (!nextTokenIs(builder_, "", AT, MACRO_CONTROL_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = param_prefix_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // annotation_usage | macro_control
  private static boolean param_prefix_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "param_prefix_0")) return false;
    boolean result_;
    result_ = annotation_usage(builder_, level_ + 1);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // param_prefix* (IDENTIFIER | keyword_identifier | string_parameter_name) (IDENTIFIER | instance_var_access | class_var_access) [COLON type_reference] [ASSIGN expression]
  //             // Macro loops generate proc parameters such as
  //             // `arg{{i}} : {{T[i + U.size]}}` in proc.cr. Require a literal
  //             // identifier prefix so bare `{{ x }}` remains an invalid parameter.
  //             | param_prefix* macro_spliced_parameter_name [COLON type_reference] [ASSIGN expression]
  //             | param_prefix* macro_interpolation COLON type_reference [ASSIGN expression]
  //             | param_prefix* keyword_parameter_name [COLON type_reference] [ASSIGN expression]
  //             | param_prefix* AMPERSAND IDENTIFIER COLON type_union COMMA type_union (COMMA type_union)* ARROW [type_reference]
  //             // A double-splat parameter may carry a double-splat restriction
  //             // (`def self.new(**options : **T)` in named_tuple.cr): the compiler
  //             // pairs the restriction splat strictly with the parameter splat
  //             // (parser.cr parse_parameter), so `x : **T` stays invalid. This
  //             // longer alternative precedes the plain splat form (PEG).
  //             | param_prefix* DOUBLE_STAR (IDENTIFIER | instance_var_access | class_var_access | keyword_parameter_name) [COLON [DOUBLE_STAR] type_reference] [ASSIGN expression]
  //             | param_prefix* [STAR | AMPERSAND] (IDENTIFIER | instance_var_access | class_var_access | keyword_parameter_name) [COLON type_reference] [ASSIGN expression]
  //             | param_prefix* AMPERSAND COLON type_union (COMMA type_union)* ARROW [type_union]
  //             | param_prefix* AMPERSAND [COLON type_reference]
  //             | param_prefix* LPAREN tuple_destructure_item (COMMA NLS tuple_destructure_item)* [COMMA] RPAREN
  // // Macro-generated splat fragments (`def initialize({{ properties.map do
  // // |field| ... end.splat }})` in macros.cr `record`, `def {{name.id}}(
  // // {{operands.splat(", ")}}*, node : ASTNode?)` in the interpreter): the
  // // fragment expands to whole parameters, so it binds as one CrystalParameter
  // // whose interpolation child keeps the existing PSI. The splat predicate
  // // gates admission to fragments ending in `.splat(...)` — bare `{{ x }}`
  // // stays a syntax error — and the trailing STAR (the named-only marker)
  // // binds only when tight, exactly as written (`}}*`).
  //             | param_prefix* macro_interpolation &<<isMacroSplatFragment>> [&<<isTokenTightAfterPreviousToken>> STAR]
  public static boolean parameter(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, PARAMETER, "<parameter>");
    result_ = parameter_0(builder_, level_ + 1);
    if (!result_) result_ = parameter_1(builder_, level_ + 1);
    if (!result_) result_ = parameter_2(builder_, level_ + 1);
    if (!result_) result_ = parameter_3(builder_, level_ + 1);
    if (!result_) result_ = parameter_4(builder_, level_ + 1);
    if (!result_) result_ = parameter_5(builder_, level_ + 1);
    if (!result_) result_ = parameter_6(builder_, level_ + 1);
    if (!result_) result_ = parameter_7(builder_, level_ + 1);
    if (!result_) result_ = parameter_8(builder_, level_ + 1);
    if (!result_) result_ = parameter_9(builder_, level_ + 1);
    if (!result_) result_ = parameter_10(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // param_prefix* (IDENTIFIER | keyword_identifier | string_parameter_name) (IDENTIFIER | instance_var_access | class_var_access) [COLON type_reference] [ASSIGN expression]
  private static boolean parameter_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_0_0(builder_, level_ + 1);
    result_ = result_ && parameter_0_1(builder_, level_ + 1);
    result_ = result_ && parameter_0_2(builder_, level_ + 1);
    result_ = result_ && parameter_0_3(builder_, level_ + 1);
    result_ = result_ && parameter_0_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix*
  private static boolean parameter_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_0_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!param_prefix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_0_0", pos_)) break;
    }
    return true;
  }

  // IDENTIFIER | keyword_identifier | string_parameter_name
  private static boolean parameter_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_0_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    if (!result_) result_ = string_parameter_name(builder_, level_ + 1);
    return result_;
  }

  // IDENTIFIER | instance_var_access | class_var_access
  private static boolean parameter_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_0_2")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    return result_;
  }

  // [COLON type_reference]
  private static boolean parameter_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_0_3")) return false;
    parameter_0_3_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean parameter_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [ASSIGN expression]
  private static boolean parameter_0_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_0_4")) return false;
    parameter_0_4_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN expression
  private static boolean parameter_0_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_0_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix* macro_spliced_parameter_name [COLON type_reference] [ASSIGN expression]
  private static boolean parameter_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_1_0(builder_, level_ + 1);
    result_ = result_ && macro_spliced_parameter_name(builder_, level_ + 1);
    result_ = result_ && parameter_1_2(builder_, level_ + 1);
    result_ = result_ && parameter_1_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix*
  private static boolean parameter_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_1_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!param_prefix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_1_0", pos_)) break;
    }
    return true;
  }

  // [COLON type_reference]
  private static boolean parameter_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_1_2")) return false;
    parameter_1_2_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean parameter_1_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_1_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [ASSIGN expression]
  private static boolean parameter_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_1_3")) return false;
    parameter_1_3_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN expression
  private static boolean parameter_1_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_1_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix* macro_interpolation COLON type_reference [ASSIGN expression]
  private static boolean parameter_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_2_0(builder_, level_ + 1);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && parameter_2_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix*
  private static boolean parameter_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_2_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!param_prefix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_2_0", pos_)) break;
    }
    return true;
  }

  // [ASSIGN expression]
  private static boolean parameter_2_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_2_4")) return false;
    parameter_2_4_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN expression
  private static boolean parameter_2_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_2_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix* keyword_parameter_name [COLON type_reference] [ASSIGN expression]
  private static boolean parameter_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_3_0(builder_, level_ + 1);
    result_ = result_ && keyword_parameter_name(builder_, level_ + 1);
    result_ = result_ && parameter_3_2(builder_, level_ + 1);
    result_ = result_ && parameter_3_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix*
  private static boolean parameter_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_3_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!param_prefix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_3_0", pos_)) break;
    }
    return true;
  }

  // [COLON type_reference]
  private static boolean parameter_3_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_3_2")) return false;
    parameter_3_2_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean parameter_3_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_3_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [ASSIGN expression]
  private static boolean parameter_3_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_3_3")) return false;
    parameter_3_3_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN expression
  private static boolean parameter_3_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_3_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix* AMPERSAND IDENTIFIER COLON type_union COMMA type_union (COMMA type_union)* ARROW [type_reference]
  private static boolean parameter_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_4_0(builder_, level_ + 1);
    result_ = result_ && consumeTokens(builder_, 0, AMPERSAND, IDENTIFIER, COLON);
    result_ = result_ && type_union(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && type_union(builder_, level_ + 1);
    result_ = result_ && parameter_4_7(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, ARROW);
    result_ = result_ && parameter_4_9(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix*
  private static boolean parameter_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_4_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!param_prefix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_4_0", pos_)) break;
    }
    return true;
  }

  // (COMMA type_union)*
  private static boolean parameter_4_7(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_4_7")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!parameter_4_7_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_4_7", pos_)) break;
    }
    return true;
  }

  // COMMA type_union
  private static boolean parameter_4_7_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_4_7_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && type_union(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [type_reference]
  private static boolean parameter_4_9(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_4_9")) return false;
    type_reference(builder_, level_ + 1);
    return true;
  }

  // param_prefix* DOUBLE_STAR (IDENTIFIER | instance_var_access | class_var_access | keyword_parameter_name) [COLON [DOUBLE_STAR] type_reference] [ASSIGN expression]
  private static boolean parameter_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_5_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOUBLE_STAR);
    result_ = result_ && parameter_5_2(builder_, level_ + 1);
    result_ = result_ && parameter_5_3(builder_, level_ + 1);
    result_ = result_ && parameter_5_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix*
  private static boolean parameter_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_5_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!param_prefix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_5_0", pos_)) break;
    }
    return true;
  }

  // IDENTIFIER | instance_var_access | class_var_access | keyword_parameter_name
  private static boolean parameter_5_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_5_2")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    if (!result_) result_ = keyword_parameter_name(builder_, level_ + 1);
    return result_;
  }

  // [COLON [DOUBLE_STAR] type_reference]
  private static boolean parameter_5_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_5_3")) return false;
    parameter_5_3_0(builder_, level_ + 1);
    return true;
  }

  // COLON [DOUBLE_STAR] type_reference
  private static boolean parameter_5_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_5_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && parameter_5_3_0_1(builder_, level_ + 1);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_STAR]
  private static boolean parameter_5_3_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_5_3_0_1")) return false;
    consumeToken(builder_, DOUBLE_STAR);
    return true;
  }

  // [ASSIGN expression]
  private static boolean parameter_5_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_5_4")) return false;
    parameter_5_4_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN expression
  private static boolean parameter_5_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_5_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix* [STAR | AMPERSAND] (IDENTIFIER | instance_var_access | class_var_access | keyword_parameter_name) [COLON type_reference] [ASSIGN expression]
  private static boolean parameter_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_6")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_6_0(builder_, level_ + 1);
    result_ = result_ && parameter_6_1(builder_, level_ + 1);
    result_ = result_ && parameter_6_2(builder_, level_ + 1);
    result_ = result_ && parameter_6_3(builder_, level_ + 1);
    result_ = result_ && parameter_6_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix*
  private static boolean parameter_6_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_6_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!param_prefix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_6_0", pos_)) break;
    }
    return true;
  }

  // [STAR | AMPERSAND]
  private static boolean parameter_6_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_6_1")) return false;
    parameter_6_1_0(builder_, level_ + 1);
    return true;
  }

  // STAR | AMPERSAND
  private static boolean parameter_6_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_6_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, AMPERSAND);
    return result_;
  }

  // IDENTIFIER | instance_var_access | class_var_access | keyword_parameter_name
  private static boolean parameter_6_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_6_2")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    if (!result_) result_ = keyword_parameter_name(builder_, level_ + 1);
    return result_;
  }

  // [COLON type_reference]
  private static boolean parameter_6_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_6_3")) return false;
    parameter_6_3_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean parameter_6_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_6_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [ASSIGN expression]
  private static boolean parameter_6_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_6_4")) return false;
    parameter_6_4_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN expression
  private static boolean parameter_6_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_6_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix* AMPERSAND COLON type_union (COMMA type_union)* ARROW [type_union]
  private static boolean parameter_7(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_7")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_7_0(builder_, level_ + 1);
    result_ = result_ && consumeTokens(builder_, 0, AMPERSAND, COLON);
    result_ = result_ && type_union(builder_, level_ + 1);
    result_ = result_ && parameter_7_4(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, ARROW);
    result_ = result_ && parameter_7_6(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix*
  private static boolean parameter_7_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_7_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!param_prefix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_7_0", pos_)) break;
    }
    return true;
  }

  // (COMMA type_union)*
  private static boolean parameter_7_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_7_4")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!parameter_7_4_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_7_4", pos_)) break;
    }
    return true;
  }

  // COMMA type_union
  private static boolean parameter_7_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_7_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && type_union(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [type_union]
  private static boolean parameter_7_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_7_6")) return false;
    type_union(builder_, level_ + 1);
    return true;
  }

  // param_prefix* AMPERSAND [COLON type_reference]
  private static boolean parameter_8(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_8")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_8_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, AMPERSAND);
    result_ = result_ && parameter_8_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix*
  private static boolean parameter_8_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_8_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!param_prefix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_8_0", pos_)) break;
    }
    return true;
  }

  // [COLON type_reference]
  private static boolean parameter_8_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_8_2")) return false;
    parameter_8_2_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean parameter_8_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_8_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix* LPAREN tuple_destructure_item (COMMA NLS tuple_destructure_item)* [COMMA] RPAREN
  private static boolean parameter_9(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_9")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_9_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, LPAREN);
    result_ = result_ && tuple_destructure_item(builder_, level_ + 1);
    result_ = result_ && parameter_9_3(builder_, level_ + 1);
    result_ = result_ && parameter_9_4(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix*
  private static boolean parameter_9_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_9_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!param_prefix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_9_0", pos_)) break;
    }
    return true;
  }

  // (COMMA NLS tuple_destructure_item)*
  private static boolean parameter_9_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_9_3")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!parameter_9_3_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_9_3", pos_)) break;
    }
    return true;
  }

  // COMMA NLS tuple_destructure_item
  private static boolean parameter_9_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_9_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && tuple_destructure_item(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COMMA]
  private static boolean parameter_9_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_9_4")) return false;
    consumeToken(builder_, COMMA);
    return true;
  }

  // param_prefix* macro_interpolation &<<isMacroSplatFragment>> [&<<isTokenTightAfterPreviousToken>> STAR]
  private static boolean parameter_10(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_10")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_10_0(builder_, level_ + 1);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    result_ = result_ && parameter_10_2(builder_, level_ + 1);
    result_ = result_ && parameter_10_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // param_prefix*
  private static boolean parameter_10_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_10_0")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!param_prefix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_10_0", pos_)) break;
    }
    return true;
  }

  // &<<isMacroSplatFragment>>
  private static boolean parameter_10_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_10_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isMacroSplatFragment(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [&<<isTokenTightAfterPreviousToken>> STAR]
  private static boolean parameter_10_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_10_3")) return false;
    parameter_10_3_0(builder_, level_ + 1);
    return true;
  }

  // &<<isTokenTightAfterPreviousToken>> STAR
  private static boolean parameter_10_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_10_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_10_3_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, STAR);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean parameter_10_3_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_10_3_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // bare_splat_separator | DOTDOTDOT | parameter
  static boolean parameter_item(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_item")) return false;
    boolean result_;
    result_ = bare_splat_separator(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, DOTDOTDOT);
    if (!result_) result_ = parameter(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // [parameter_item (COMMA NLS parameter_item)* [COMMA]]
  public static boolean parameter_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_list")) return false;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, PARAMETER_LIST, "<parameter list>");
    parameter_list_0(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, true, false, null);
    return true;
  }

  // parameter_item (COMMA NLS parameter_item)* [COMMA]
  private static boolean parameter_list_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_list_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parameter_item(builder_, level_ + 1);
    result_ = result_ && parameter_list_0_1(builder_, level_ + 1);
    result_ = result_ && parameter_list_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA NLS parameter_item)*
  private static boolean parameter_list_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_list_0_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!parameter_list_0_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "parameter_list_0_1", pos_)) break;
    }
    return true;
  }

  // COMMA NLS parameter_item
  private static boolean parameter_list_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_list_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && parameter_item(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COMMA]
  private static boolean parameter_list_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "parameter_list_0_2")) return false;
    consumeToken(builder_, COMMA);
    return true;
  }

  /* ********************************************************** */
  // PERCENT_LITERAL_BEGIN percent_literal_content* PERCENT_LITERAL_END
  //                   | PERCENT_WORD_ARRAY_BEGIN percent_literal_content* PERCENT_WORD_ARRAY_END
  //                   | PERCENT_SYMBOL_BEGIN percent_symbol_content* PERCENT_SYMBOL_END
  public static boolean percent_literal(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "percent_literal")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, PERCENT_LITERAL, "<percent literal>");
    result_ = percent_literal_0(builder_, level_ + 1);
    if (!result_) result_ = percent_literal_1(builder_, level_ + 1);
    if (!result_) result_ = percent_literal_2(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // PERCENT_LITERAL_BEGIN percent_literal_content* PERCENT_LITERAL_END
  private static boolean percent_literal_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "percent_literal_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PERCENT_LITERAL_BEGIN);
    result_ = result_ && percent_literal_0_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, PERCENT_LITERAL_END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // percent_literal_content*
  private static boolean percent_literal_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "percent_literal_0_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!percent_literal_content(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "percent_literal_0_1", pos_)) break;
    }
    return true;
  }

  // PERCENT_WORD_ARRAY_BEGIN percent_literal_content* PERCENT_WORD_ARRAY_END
  private static boolean percent_literal_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "percent_literal_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PERCENT_WORD_ARRAY_BEGIN);
    result_ = result_ && percent_literal_1_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, PERCENT_WORD_ARRAY_END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // percent_literal_content*
  private static boolean percent_literal_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "percent_literal_1_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!percent_literal_content(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "percent_literal_1_1", pos_)) break;
    }
    return true;
  }

  // PERCENT_SYMBOL_BEGIN percent_symbol_content* PERCENT_SYMBOL_END
  private static boolean percent_literal_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "percent_literal_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PERCENT_SYMBOL_BEGIN);
    result_ = result_ && percent_literal_2_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, PERCENT_SYMBOL_END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // percent_symbol_content*
  private static boolean percent_literal_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "percent_literal_2_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!percent_symbol_content(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "percent_literal_2_1", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // STRING_LITERAL | STRING_ESCAPE | interpolation_expression | SYMBOL_LITERAL | REGEX_LITERAL | COMMAND_LITERAL | NEWLINE
  static boolean percent_literal_content(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "percent_literal_content")) return false;
    boolean result_;
    result_ = consumeToken(builder_, STRING_LITERAL);
    if (!result_) result_ = consumeToken(builder_, STRING_ESCAPE);
    if (!result_) result_ = interpolation_expression(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, SYMBOL_LITERAL);
    if (!result_) result_ = consumeToken(builder_, REGEX_LITERAL);
    if (!result_) result_ = consumeToken(builder_, COMMAND_LITERAL);
    if (!result_) result_ = consumeToken(builder_, NEWLINE);
    return result_;
  }

  /* ********************************************************** */
  // SYMBOL_LITERAL | interpolation_expression | NEWLINE
  static boolean percent_symbol_content(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "percent_symbol_content")) return false;
    boolean result_;
    result_ = consumeToken(builder_, SYMBOL_LITERAL);
    if (!result_) result_ = interpolation_expression(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, NEWLINE);
    return result_;
  }

  /* ********************************************************** */
  // POINTEROF LPAREN NLS pointerof_target NLS RPAREN
  public static boolean pointerof_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_expression")) return false;
    if (!nextTokenIs(builder_, POINTEROF)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, POINTEROF_EXPRESSION, null);
    result_ = consumeTokens(builder_, 1, POINTEROF, LPAREN);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, pointerof_target(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, RPAREN) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // pointerof_lib_receiver lib_external_var_access
  static boolean pointerof_lib_external_var(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_lib_external_var")) return false;
    if (!nextTokenIs(builder_, CONSTANT)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = pointerof_lib_receiver(builder_, level_ + 1);
    result_ = result_ && lib_external_var_access(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // CONSTANT
  public static boolean pointerof_lib_receiver(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_lib_receiver")) return false;
    if (!nextTokenIs(builder_, CONSTANT)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, CONSTANT);
    exit_section_(builder_, marker_, VARIABLE_REFERENCE, result_);
    return result_;
  }

  /* ********************************************************** */
  // (instance_var_access | class_var_access | variable_reference) pointerof_receiver_access* pointerof_terminal_ivar_access
  static boolean pointerof_qualified_instance_var(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_qualified_instance_var")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = pointerof_qualified_instance_var_0(builder_, level_ + 1);
    result_ = result_ && pointerof_qualified_instance_var_1(builder_, level_ + 1);
    result_ = result_ && pointerof_terminal_ivar_access(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // instance_var_access | class_var_access | variable_reference
  private static boolean pointerof_qualified_instance_var_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_qualified_instance_var_0")) return false;
    boolean result_;
    result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    if (!result_) result_ = variable_reference(builder_, level_ + 1);
    return result_;
  }

  // pointerof_receiver_access*
  private static boolean pointerof_qualified_instance_var_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_qualified_instance_var_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!pointerof_receiver_access(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "pointerof_qualified_instance_var_1", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // &(NLS DOT (IDENTIFIER | CONSTANT | keyword_as_method | macro_interpolation)) NLS dot_call_access
  static boolean pointerof_receiver_access(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_receiver_access")) return false;
    if (!nextTokenIs(builder_, "", DOT, NEWLINE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = pointerof_receiver_access_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && dot_call_access(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &(NLS DOT (IDENTIFIER | CONSTANT | keyword_as_method | macro_interpolation))
  private static boolean pointerof_receiver_access_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_receiver_access_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = pointerof_receiver_access_0_0(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // NLS DOT (IDENTIFIER | CONSTANT | keyword_as_method | macro_interpolation)
  private static boolean pointerof_receiver_access_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_receiver_access_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOT);
    result_ = result_ && pointerof_receiver_access_0_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | CONSTANT | keyword_as_method | macro_interpolation
  private static boolean pointerof_receiver_access_0_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_receiver_access_0_0_2")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = keyword_as_method(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // pointerof_qualified_instance_var
  //                            | pointerof_lib_external_var
  //                            | instance_var_access
  //                            | class_var_access
  //                            | variable_reference
  static boolean pointerof_target(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_target")) return false;
    boolean result_;
    result_ = pointerof_qualified_instance_var(builder_, level_ + 1);
    if (!result_) result_ = pointerof_lib_external_var(builder_, level_ + 1);
    if (!result_) result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    if (!result_) result_ = variable_reference(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // &(NLS DOT (INSTANCE_VAR | AT macro_interpolation)) NLS dot_call_access
  static boolean pointerof_terminal_ivar_access(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_terminal_ivar_access")) return false;
    if (!nextTokenIs(builder_, "", DOT, NEWLINE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = pointerof_terminal_ivar_access_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && dot_call_access(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &(NLS DOT (INSTANCE_VAR | AT macro_interpolation))
  private static boolean pointerof_terminal_ivar_access_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_terminal_ivar_access_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = pointerof_terminal_ivar_access_0_0(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // NLS DOT (INSTANCE_VAR | AT macro_interpolation)
  private static boolean pointerof_terminal_ivar_access_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_terminal_ivar_access_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOT);
    result_ = result_ && pointerof_terminal_ivar_access_0_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // INSTANCE_VAR | AT macro_interpolation
  private static boolean pointerof_terminal_ivar_access_0_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_terminal_ivar_access_0_0_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, INSTANCE_VAR);
    if (!result_) result_ = pointerof_terminal_ivar_access_0_0_2_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // AT macro_interpolation
  private static boolean pointerof_terminal_ivar_access_0_0_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "pointerof_terminal_ivar_access_0_0_2_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, AT);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // variable assign_op NLS (nested_assignment | nested_indexed_assignment | expression)
  public static boolean postfix_condition_assignment(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_condition_assignment")) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, POSTFIX_CONDITION_ASSIGNMENT, "<postfix condition assignment>");
    result_ = variable(builder_, level_ + 1);
    result_ = result_ && assign_op(builder_, level_ + 1);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && postfix_condition_assignment_3(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // nested_assignment | nested_indexed_assignment | expression
  private static boolean postfix_condition_assignment_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_condition_assignment_3")) return false;
    boolean result_;
    result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // nested_indexed_assignment | postfix_condition_assignment | expression
  static boolean postfix_condition_with_assignment(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_condition_with_assignment")) return false;
    boolean result_;
    result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = postfix_condition_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // primary_expression postfix_op*
  static boolean postfix_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = primary_expression(builder_, level_ + 1);
    result_ = result_ && postfix_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // postfix_op*
  private static boolean postfix_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!postfix_op(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "postfix_expression_1", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // (IF | UNLESS | RESCUE) postfix_condition_with_assignment [postfix_modifier]
  public static boolean postfix_modifier(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_modifier")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, POSTFIX_MODIFIER, "<postfix modifier>");
    result_ = postfix_modifier_0(builder_, level_ + 1);
    result_ = result_ && postfix_condition_with_assignment(builder_, level_ + 1);
    result_ = result_ && postfix_modifier_2(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // IF | UNLESS | RESCUE
  private static boolean postfix_modifier_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_modifier_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IF);
    if (!result_) result_ = consumeToken(builder_, UNLESS);
    if (!result_) result_ = consumeToken(builder_, RESCUE);
    return result_;
  }

  // [postfix_modifier]
  private static boolean postfix_modifier_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_modifier_2")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // NLS DOT (AS | AS_QUESTION | IS_A) (LPAREN type_reference RPAREN | !LPAREN type_reference)
  //                      | NLS bang_suffix
  //                      | NLS DOT LBRACKET argument_list RBRACKET [&<<isTokenTightAfterPreviousToken>> QUESTION]
  //                       // PEG: member assignment must precede ordinary dot-call access, otherwise
  //                       // `config.server ||= value` commits to `.server` and strands the assign op.
  //                       // Plain ASSIGN covers setter calls as nested assignment values
  //                       // (`x = node.exp.visibility = node.modifier`, ameba scope_visitor);
  //                       // top-level setter statements keep binding through the statement suffix.
  //                       // Member assignment also accepts keyword setter names
  //                       // (`@tail = tail.next = node` in thread_linked_list.cr): `next`
  //                       // lexes as NEXT, but Crystal allows keyword method names as
  //                       // setters exactly like ordinary dot calls. keyword_identifier
  //                       // admits word keywords only — operators stay invalid in this
  //                       // nested position (they bind through the statement-level
  //                       // expression_assign_suffix instead).
  //                       | NLS DOT (IDENTIFIER | keyword_identifier) (compound_assign_op | ASSIGN) (nested_assignment | nested_indexed_assignment | expression)
  //                      | NLS dot_call_access [block]
  //                      // Nil-question chain on non-identifier receivers (`$1?.presence`,
  //                      // ameba admonition): tight only, so the spaced ternary `a ? b : c`
  //                      // keeps binding at the expression level.
  //                      | &<<isTokenTightAfterPreviousToken>> QUESTION
  //                           | namespace_access
  //                           | bracket_call_access
  //                           | LBRACKET argument_list RBRACKET [&<<isTokenTightAfterPreviousToken>> QUESTION]
  //                           | call_args [block]
  //                      // Macro-operator juxtaposition (`@x {{op.id}} other.x` in
  //                      // {% for %} bodies, e.g. raytracer.cr): the interpolation
  //                      // expands to a binary operator — proven by evaluation
  //                      // (`1 {{op.id}} 2` with op `+` yields 3). Modeled as a
  //                      // postfix tail so the receiver keeps its node and the
  //                      // shape stays flat like ordinary binary operators (which
  //                      // also inline as leaves). Tried last among postfix tails,
  //                      // and none of the existing tails starts with `{{`, so
  //                      // every previously successful parse is untouched; in
  //                      // particular `foo {{x}} bar` still binds as a bare call
  //                      // because method_call_expression matches first, deep
  //                      // inside primary. The operand is required (a lone
  //                      // `@x {{op}}` keeps failing as before), and no NLS may
  //                      // intervene: a newline breaks the chain into separate
  //                      // statements instead of gluing them. Bare-argument
  //                      // positions (`bare_postfix_op`) deliberately have no
  //                      // twin: no corpus case needs it.
  //                      | macro_interpolation postfix_expression
  static boolean postfix_op(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = postfix_op_0(builder_, level_ + 1);
    if (!result_) result_ = postfix_op_1(builder_, level_ + 1);
    if (!result_) result_ = postfix_op_2(builder_, level_ + 1);
    if (!result_) result_ = postfix_op_3(builder_, level_ + 1);
    if (!result_) result_ = postfix_op_4(builder_, level_ + 1);
    if (!result_) result_ = postfix_op_5(builder_, level_ + 1);
    if (!result_) result_ = namespace_access(builder_, level_ + 1);
    if (!result_) result_ = bracket_call_access(builder_, level_ + 1);
    if (!result_) result_ = postfix_op_8(builder_, level_ + 1);
    if (!result_) result_ = postfix_op_9(builder_, level_ + 1);
    if (!result_) result_ = postfix_op_10(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NLS DOT (AS | AS_QUESTION | IS_A) (LPAREN type_reference RPAREN | !LPAREN type_reference)
  private static boolean postfix_op_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOT);
    result_ = result_ && postfix_op_0_2(builder_, level_ + 1);
    result_ = result_ && postfix_op_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // AS | AS_QUESTION | IS_A
  private static boolean postfix_op_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_0_2")) return false;
    boolean result_;
    result_ = consumeToken(builder_, AS);
    if (!result_) result_ = consumeToken(builder_, AS_QUESTION);
    if (!result_) result_ = consumeToken(builder_, IS_A);
    return result_;
  }

  // LPAREN type_reference RPAREN | !LPAREN type_reference
  private static boolean postfix_op_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_0_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = postfix_op_0_3_0(builder_, level_ + 1);
    if (!result_) result_ = postfix_op_0_3_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LPAREN type_reference RPAREN
  private static boolean postfix_op_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !LPAREN type_reference
  private static boolean postfix_op_0_3_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_0_3_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = postfix_op_0_3_1_0(builder_, level_ + 1);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !LPAREN
  private static boolean postfix_op_0_3_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_0_3_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, LPAREN);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // NLS bang_suffix
  private static boolean postfix_op_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && bang_suffix(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NLS DOT LBRACKET argument_list RBRACKET [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean postfix_op_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeTokens(builder_, 0, DOT, LBRACKET);
    result_ = result_ && argument_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    result_ = result_ && postfix_op_2_5(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean postfix_op_2_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_2_5")) return false;
    postfix_op_2_5_0(builder_, level_ + 1);
    return true;
  }

  // &<<isTokenTightAfterPreviousToken>> QUESTION
  private static boolean postfix_op_2_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_2_5_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = postfix_op_2_5_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, QUESTION);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean postfix_op_2_5_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_2_5_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // NLS DOT (IDENTIFIER | keyword_identifier) (compound_assign_op | ASSIGN) (nested_assignment | nested_indexed_assignment | expression)
  private static boolean postfix_op_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOT);
    result_ = result_ && postfix_op_3_2(builder_, level_ + 1);
    result_ = result_ && postfix_op_3_3(builder_, level_ + 1);
    result_ = result_ && postfix_op_3_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | keyword_identifier
  private static boolean postfix_op_3_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_3_2")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    return result_;
  }

  // compound_assign_op | ASSIGN
  private static boolean postfix_op_3_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_3_3")) return false;
    boolean result_;
    result_ = compound_assign_op(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, ASSIGN);
    return result_;
  }

  // nested_assignment | nested_indexed_assignment | expression
  private static boolean postfix_op_3_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_3_4")) return false;
    boolean result_;
    result_ = nested_assignment(builder_, level_ + 1);
    if (!result_) result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  // NLS dot_call_access [block]
  private static boolean postfix_op_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && dot_call_access(builder_, level_ + 1);
    result_ = result_ && postfix_op_4_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [block]
  private static boolean postfix_op_4_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_4_2")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // &<<isTokenTightAfterPreviousToken>> QUESTION
  private static boolean postfix_op_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = postfix_op_5_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, QUESTION);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean postfix_op_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_5_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // LBRACKET argument_list RBRACKET [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean postfix_op_8(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_8")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACKET);
    result_ = result_ && argument_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    result_ = result_ && postfix_op_8_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [&<<isTokenTightAfterPreviousToken>> QUESTION]
  private static boolean postfix_op_8_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_8_3")) return false;
    postfix_op_8_3_0(builder_, level_ + 1);
    return true;
  }

  // &<<isTokenTightAfterPreviousToken>> QUESTION
  private static boolean postfix_op_8_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_8_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = postfix_op_8_3_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, QUESTION);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean postfix_op_8_3_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_8_3_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // call_args [block]
  private static boolean postfix_op_9(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_9")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = call_args(builder_, level_ + 1);
    result_ = result_ && postfix_op_9_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [block]
  private static boolean postfix_op_9_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_9_1")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // macro_interpolation postfix_expression
  private static boolean postfix_op_10(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "postfix_op_10")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_interpolation(builder_, level_ + 1);
    result_ = result_ && postfix_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // unary_expression ((DOUBLE_STAR | WRAP_DOUBLE_STAR) NLS unary_expression)*
  static boolean power_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "power_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = unary_expression(builder_, level_ + 1);
    result_ = result_ && power_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ((DOUBLE_STAR | WRAP_DOUBLE_STAR) NLS unary_expression)*
  private static boolean power_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "power_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!power_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "power_expression_1", pos_)) break;
    }
    return true;
  }

  // (DOUBLE_STAR | WRAP_DOUBLE_STAR) NLS unary_expression
  private static boolean power_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "power_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = power_expression_1_0_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && unary_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOUBLE_STAR | WRAP_DOUBLE_STAR
  private static boolean power_expression_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "power_expression_1_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, DOUBLE_STAR);
    if (!result_) result_ = consumeToken(builder_, WRAP_DOUBLE_STAR);
    return result_;
  }

  /* ********************************************************** */
  // grouped_expression
  //                              | control_flow_expression
  //                              | with_yield_statement
  //                              | array_literal
  //                              | hash_literal
  //                              | typed_collection_literal
  //                              | tuple_literal
  //                              | proc_literal
  //                              | require_statement
  //                              | namespace_access
  //                              | method_call_expression
  //                              | implicit_object_call
  //                              | literal
  //                              | instance_var_access
  //                              | class_var_access
  //                              | variable_reference
  //                              | macro_fresh_variable
  //                              | typeof_expression
  //                              | sizeof_expression
  //                              | instance_sizeof_expression
  //                              | alignof_expression
  //                              | instance_alignof_expression
  //                               | pointerof_expression
  //                              | offsetof_expression
  //                                    | uninitialized_expression
  //                                    | asm_expression
  //                                    | macro_interpolation_call
  //                               | macro_content_expression
  //                                | yield_expression
  //                               | if_statement
  //                               | unless_statement
  //                               | while_statement
  //                               | until_statement
  //                               | case_statement
  //                              | begin_statement
  //                              | select_statement
  //                              | SELF
  static boolean primary_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "primary_expression")) return false;
    boolean result_;
    result_ = grouped_expression(builder_, level_ + 1);
    if (!result_) result_ = control_flow_expression(builder_, level_ + 1);
    if (!result_) result_ = with_yield_statement(builder_, level_ + 1);
    if (!result_) result_ = array_literal(builder_, level_ + 1);
    if (!result_) result_ = hash_literal(builder_, level_ + 1);
    if (!result_) result_ = typed_collection_literal(builder_, level_ + 1);
    if (!result_) result_ = tuple_literal(builder_, level_ + 1);
    if (!result_) result_ = proc_literal(builder_, level_ + 1);
    if (!result_) result_ = require_statement(builder_, level_ + 1);
    if (!result_) result_ = namespace_access(builder_, level_ + 1);
    if (!result_) result_ = method_call_expression(builder_, level_ + 1);
    if (!result_) result_ = implicit_object_call(builder_, level_ + 1);
    if (!result_) result_ = literal(builder_, level_ + 1);
    if (!result_) result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    if (!result_) result_ = variable_reference(builder_, level_ + 1);
    if (!result_) result_ = macro_fresh_variable(builder_, level_ + 1);
    if (!result_) result_ = typeof_expression(builder_, level_ + 1);
    if (!result_) result_ = sizeof_expression(builder_, level_ + 1);
    if (!result_) result_ = instance_sizeof_expression(builder_, level_ + 1);
    if (!result_) result_ = alignof_expression(builder_, level_ + 1);
    if (!result_) result_ = instance_alignof_expression(builder_, level_ + 1);
    if (!result_) result_ = pointerof_expression(builder_, level_ + 1);
    if (!result_) result_ = offsetof_expression(builder_, level_ + 1);
    if (!result_) result_ = uninitialized_expression(builder_, level_ + 1);
    if (!result_) result_ = asm_expression(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_call(builder_, level_ + 1);
    if (!result_) result_ = macro_content_expression(builder_, level_ + 1);
    if (!result_) result_ = yield_expression(builder_, level_ + 1);
    if (!result_) result_ = if_statement(builder_, level_ + 1);
    if (!result_) result_ = unless_statement(builder_, level_ + 1);
    if (!result_) result_ = while_statement(builder_, level_ + 1);
    if (!result_) result_ = until_statement(builder_, level_ + 1);
    if (!result_) result_ = case_statement(builder_, level_ + 1);
    if (!result_) result_ = begin_statement(builder_, level_ + 1);
    if (!result_) result_ = select_statement(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, SELF);
    return result_;
  }

  /* ********************************************************** */
  // ARROW LPAREN proc_parameter_trivia parameter_list proc_parameter_trivia RPAREN [COLON type_reference] LBRACE statement_list RBRACE
  //                | ARROW LPAREN proc_parameter_trivia parameter_list proc_parameter_trivia RPAREN [COLON type_reference] DO [statement_list] rescue_clause* [else_clause] [ensure_clause] END
  //                | ARROW [COLON type_reference] DO [statement_list] rescue_clause* [else_clause] [ensure_clause] END
  //                | ARROW [COLON type_reference] LBRACE statement_list RBRACE
  //                | ARROW (INSTANCE_VAR | CLASS_VAR | SELF) DOT (IDENTIFIER | CONSTANT) macro_fragment_suffix* [LPAREN type_reference (COMMA type_reference)* RPAREN]
  //                | ARROW [DOUBLE_COLON] (CONSTANT (DOUBLE_COLON CONSTANT)* | IDENTIFIER | macro_interpolation) [DOT (IDENTIFIER | CONSTANT) macro_fragment_suffix*] [LPAREN type_reference (COMMA type_reference)* RPAREN]
  public static boolean proc_literal(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal")) return false;
    if (!nextTokenIs(builder_, ARROW)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = proc_literal_0(builder_, level_ + 1);
    if (!result_) result_ = proc_literal_1(builder_, level_ + 1);
    if (!result_) result_ = proc_literal_2(builder_, level_ + 1);
    if (!result_) result_ = proc_literal_3(builder_, level_ + 1);
    if (!result_) result_ = proc_literal_4(builder_, level_ + 1);
    if (!result_) result_ = proc_literal_5(builder_, level_ + 1);
    exit_section_(builder_, marker_, PROC_LITERAL, result_);
    return result_;
  }

  // ARROW LPAREN proc_parameter_trivia parameter_list proc_parameter_trivia RPAREN [COLON type_reference] LBRACE statement_list RBRACE
  private static boolean proc_literal_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, ARROW, LPAREN);
    result_ = result_ && proc_parameter_trivia(builder_, level_ + 1);
    result_ = result_ && parameter_list(builder_, level_ + 1);
    result_ = result_ && proc_parameter_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    result_ = result_ && proc_literal_0_6(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, LBRACE);
    result_ = result_ && statement_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACE);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COLON type_reference]
  private static boolean proc_literal_0_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_0_6")) return false;
    proc_literal_0_6_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean proc_literal_0_6_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_0_6_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ARROW LPAREN proc_parameter_trivia parameter_list proc_parameter_trivia RPAREN [COLON type_reference] DO [statement_list] rescue_clause* [else_clause] [ensure_clause] END
  private static boolean proc_literal_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, ARROW, LPAREN);
    result_ = result_ && proc_parameter_trivia(builder_, level_ + 1);
    result_ = result_ && parameter_list(builder_, level_ + 1);
    result_ = result_ && proc_parameter_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    result_ = result_ && proc_literal_1_6(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DO);
    result_ = result_ && proc_literal_1_8(builder_, level_ + 1);
    result_ = result_ && proc_literal_1_9(builder_, level_ + 1);
    result_ = result_ && proc_literal_1_10(builder_, level_ + 1);
    result_ = result_ && proc_literal_1_11(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COLON type_reference]
  private static boolean proc_literal_1_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_1_6")) return false;
    proc_literal_1_6_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean proc_literal_1_6_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_1_6_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [statement_list]
  private static boolean proc_literal_1_8(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_1_8")) return false;
    statement_list(builder_, level_ + 1);
    return true;
  }

  // rescue_clause*
  private static boolean proc_literal_1_9(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_1_9")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!rescue_clause(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "proc_literal_1_9", pos_)) break;
    }
    return true;
  }

  // [else_clause]
  private static boolean proc_literal_1_10(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_1_10")) return false;
    else_clause(builder_, level_ + 1);
    return true;
  }

  // [ensure_clause]
  private static boolean proc_literal_1_11(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_1_11")) return false;
    ensure_clause(builder_, level_ + 1);
    return true;
  }

  // ARROW [COLON type_reference] DO [statement_list] rescue_clause* [else_clause] [ensure_clause] END
  private static boolean proc_literal_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ARROW);
    result_ = result_ && proc_literal_2_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DO);
    result_ = result_ && proc_literal_2_3(builder_, level_ + 1);
    result_ = result_ && proc_literal_2_4(builder_, level_ + 1);
    result_ = result_ && proc_literal_2_5(builder_, level_ + 1);
    result_ = result_ && proc_literal_2_6(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, END);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COLON type_reference]
  private static boolean proc_literal_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_2_1")) return false;
    proc_literal_2_1_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean proc_literal_2_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_2_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [statement_list]
  private static boolean proc_literal_2_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_2_3")) return false;
    statement_list(builder_, level_ + 1);
    return true;
  }

  // rescue_clause*
  private static boolean proc_literal_2_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_2_4")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!rescue_clause(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "proc_literal_2_4", pos_)) break;
    }
    return true;
  }

  // [else_clause]
  private static boolean proc_literal_2_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_2_5")) return false;
    else_clause(builder_, level_ + 1);
    return true;
  }

  // [ensure_clause]
  private static boolean proc_literal_2_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_2_6")) return false;
    ensure_clause(builder_, level_ + 1);
    return true;
  }

  // ARROW [COLON type_reference] LBRACE statement_list RBRACE
  private static boolean proc_literal_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ARROW);
    result_ = result_ && proc_literal_3_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, LBRACE);
    result_ = result_ && statement_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACE);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COLON type_reference]
  private static boolean proc_literal_3_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_3_1")) return false;
    proc_literal_3_1_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean proc_literal_3_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_3_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ARROW (INSTANCE_VAR | CLASS_VAR | SELF) DOT (IDENTIFIER | CONSTANT) macro_fragment_suffix* [LPAREN type_reference (COMMA type_reference)* RPAREN]
  private static boolean proc_literal_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ARROW);
    result_ = result_ && proc_literal_4_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, DOT);
    result_ = result_ && proc_literal_4_3(builder_, level_ + 1);
    result_ = result_ && proc_literal_4_4(builder_, level_ + 1);
    result_ = result_ && proc_literal_4_5(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // INSTANCE_VAR | CLASS_VAR | SELF
  private static boolean proc_literal_4_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_4_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, INSTANCE_VAR);
    if (!result_) result_ = consumeToken(builder_, CLASS_VAR);
    if (!result_) result_ = consumeToken(builder_, SELF);
    return result_;
  }

  // IDENTIFIER | CONSTANT
  private static boolean proc_literal_4_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_4_3")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    return result_;
  }

  // macro_fragment_suffix*
  private static boolean proc_literal_4_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_4_4")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_fragment_suffix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "proc_literal_4_4", pos_)) break;
    }
    return true;
  }

  // [LPAREN type_reference (COMMA type_reference)* RPAREN]
  private static boolean proc_literal_4_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_4_5")) return false;
    proc_literal_4_5_0(builder_, level_ + 1);
    return true;
  }

  // LPAREN type_reference (COMMA type_reference)* RPAREN
  private static boolean proc_literal_4_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_4_5_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && proc_literal_4_5_0_2(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA type_reference)*
  private static boolean proc_literal_4_5_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_4_5_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!proc_literal_4_5_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "proc_literal_4_5_0_2", pos_)) break;
    }
    return true;
  }

  // COMMA type_reference
  private static boolean proc_literal_4_5_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_4_5_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ARROW [DOUBLE_COLON] (CONSTANT (DOUBLE_COLON CONSTANT)* | IDENTIFIER | macro_interpolation) [DOT (IDENTIFIER | CONSTANT) macro_fragment_suffix*] [LPAREN type_reference (COMMA type_reference)* RPAREN]
  private static boolean proc_literal_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ARROW);
    result_ = result_ && proc_literal_5_1(builder_, level_ + 1);
    result_ = result_ && proc_literal_5_2(builder_, level_ + 1);
    result_ = result_ && proc_literal_5_3(builder_, level_ + 1);
    result_ = result_ && proc_literal_5_4(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean proc_literal_5_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_1")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  // CONSTANT (DOUBLE_COLON CONSTANT)* | IDENTIFIER | macro_interpolation
  private static boolean proc_literal_5_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = proc_literal_5_2_0(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // CONSTANT (DOUBLE_COLON CONSTANT)*
  private static boolean proc_literal_5_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, CONSTANT);
    result_ = result_ && proc_literal_5_2_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (DOUBLE_COLON CONSTANT)*
  private static boolean proc_literal_5_2_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_2_0_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!proc_literal_5_2_0_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "proc_literal_5_2_0_1", pos_)) break;
    }
    return true;
  }

  // DOUBLE_COLON CONSTANT
  private static boolean proc_literal_5_2_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_2_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, DOUBLE_COLON, CONSTANT);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOT (IDENTIFIER | CONSTANT) macro_fragment_suffix*]
  private static boolean proc_literal_5_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_3")) return false;
    proc_literal_5_3_0(builder_, level_ + 1);
    return true;
  }

  // DOT (IDENTIFIER | CONSTANT) macro_fragment_suffix*
  private static boolean proc_literal_5_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOT);
    result_ = result_ && proc_literal_5_3_0_1(builder_, level_ + 1);
    result_ = result_ && proc_literal_5_3_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | CONSTANT
  private static boolean proc_literal_5_3_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_3_0_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    return result_;
  }

  // macro_fragment_suffix*
  private static boolean proc_literal_5_3_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_3_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_fragment_suffix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "proc_literal_5_3_0_2", pos_)) break;
    }
    return true;
  }

  // [LPAREN type_reference (COMMA type_reference)* RPAREN]
  private static boolean proc_literal_5_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_4")) return false;
    proc_literal_5_4_0(builder_, level_ + 1);
    return true;
  }

  // LPAREN type_reference (COMMA type_reference)* RPAREN
  private static boolean proc_literal_5_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && proc_literal_5_4_0_2(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA type_reference)*
  private static boolean proc_literal_5_4_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_4_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!proc_literal_5_4_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "proc_literal_5_4_0_2", pos_)) break;
    }
    return true;
  }

  // COMMA type_reference
  private static boolean proc_literal_5_4_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_literal_5_4_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // (NEWLINE | macro_control)*
  static boolean proc_parameter_trivia(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_parameter_trivia")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!proc_parameter_trivia_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "proc_parameter_trivia", pos_)) break;
    }
    return true;
  }

  // NEWLINE | macro_control
  private static boolean proc_parameter_trivia_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_parameter_trivia_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // type_union (COMMA NLS type_union)* ARROW [type_union]
  static boolean proc_type_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_type_argument")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_union(builder_, level_ + 1);
    result_ = result_ && proc_type_argument_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, ARROW);
    result_ = result_ && proc_type_argument_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA NLS type_union)*
  private static boolean proc_type_argument_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_type_argument_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!proc_type_argument_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "proc_type_argument_1", pos_)) break;
    }
    return true;
  }

  // COMMA NLS type_union
  private static boolean proc_type_argument_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_type_argument_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && type_union(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [type_union]
  private static boolean proc_type_argument_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "proc_type_argument_3")) return false;
    type_union(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // (instance_var_access | class_var_access | IDENTIFIER | SELF DOT IDENTIFIER) COLON type_reference [ASSIGN expression]
  public static boolean property_declaration(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "property_declaration")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, PROPERTY_DECLARATION, "<property declaration>");
    result_ = property_declaration_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && property_declaration_3(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // instance_var_access | class_var_access | IDENTIFIER | SELF DOT IDENTIFIER
  private static boolean property_declaration_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "property_declaration_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = parseTokens(builder_, 0, SELF, DOT, IDENTIFIER);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [ASSIGN expression]
  private static boolean property_declaration_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "property_declaration_3")) return false;
    property_declaration_3_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN expression
  private static boolean property_declaration_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "property_declaration_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // IDENTIFIER ASSIGN
  //                                   | keyword_identifier ASSIGN
  //                                   | IDENTIFIER
  //                                   | keyword_as_method
  //                                   | operator_method_name
  static boolean qualified_method_target(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "qualified_method_target")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = parseTokens(builder_, 0, IDENTIFIER, ASSIGN);
    if (!result_) result_ = qualified_method_target_1(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_as_method(builder_, level_ + 1);
    if (!result_) result_ = operator_method_name(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // keyword_identifier ASSIGN
  private static boolean qualified_method_target_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "qualified_method_target_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = keyword_identifier(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, ASSIGN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // (DOTDOT | DOTDOTDOT) [or_bitwise_expression]
  //                            | or_bitwise_expression [(DOTDOT | DOTDOTDOT) [or_bitwise_expression]]
  static boolean range_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "range_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = range_expression_0(builder_, level_ + 1);
    if (!result_) result_ = range_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (DOTDOT | DOTDOTDOT) [or_bitwise_expression]
  private static boolean range_expression_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "range_expression_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = range_expression_0_0(builder_, level_ + 1);
    result_ = result_ && range_expression_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOTDOT | DOTDOTDOT
  private static boolean range_expression_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "range_expression_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, DOTDOT);
    if (!result_) result_ = consumeToken(builder_, DOTDOTDOT);
    return result_;
  }

  // [or_bitwise_expression]
  private static boolean range_expression_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "range_expression_0_1")) return false;
    or_bitwise_expression(builder_, level_ + 1);
    return true;
  }

  // or_bitwise_expression [(DOTDOT | DOTDOTDOT) [or_bitwise_expression]]
  private static boolean range_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "range_expression_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = or_bitwise_expression(builder_, level_ + 1);
    result_ = result_ && range_expression_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [(DOTDOT | DOTDOTDOT) [or_bitwise_expression]]
  private static boolean range_expression_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "range_expression_1_1")) return false;
    range_expression_1_1_0(builder_, level_ + 1);
    return true;
  }

  // (DOTDOT | DOTDOTDOT) [or_bitwise_expression]
  private static boolean range_expression_1_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "range_expression_1_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = range_expression_1_1_0_0(builder_, level_ + 1);
    result_ = result_ && range_expression_1_1_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // DOTDOT | DOTDOTDOT
  private static boolean range_expression_1_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "range_expression_1_1_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, DOTDOT);
    if (!result_) result_ = consumeToken(builder_, DOTDOTDOT);
    return result_;
  }

  // [or_bitwise_expression]
  private static boolean range_expression_1_1_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "range_expression_1_1_0_1")) return false;
    or_bitwise_expression(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // REGEX_BEGIN (REGEX_LITERAL | STRING_ESCAPE | interpolation_expression)* REGEX_END
  public static boolean regex_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "regex_expression")) return false;
    if (!nextTokenIs(builder_, REGEX_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, REGEX_BEGIN);
    result_ = result_ && regex_expression_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, REGEX_END);
    exit_section_(builder_, marker_, REGEX_EXPRESSION, result_);
    return result_;
  }

  // (REGEX_LITERAL | STRING_ESCAPE | interpolation_expression)*
  private static boolean regex_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "regex_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!regex_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "regex_expression_1", pos_)) break;
    }
    return true;
  }

  // REGEX_LITERAL | STRING_ESCAPE | interpolation_expression
  private static boolean regex_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "regex_expression_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, REGEX_LITERAL);
    if (!result_) result_ = consumeToken(builder_, STRING_ESCAPE);
    if (!result_) result_ = interpolation_expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // REQUIRE string_expression
  public static boolean require_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "require_statement")) return false;
    if (!nextTokenIs(builder_, REQUIRE)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, REQUIRE_STATEMENT, null);
    result_ = consumeToken(builder_, REQUIRE);
    pinned_ = result_; // pin = 1
    result_ = result_ && string_expression(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // RESCUE [rescue_spec] then_clause statement_list
  public static boolean rescue_clause(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "rescue_clause")) return false;
    if (!nextTokenIs(builder_, RESCUE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, RESCUE);
    result_ = result_ && rescue_clause_1(builder_, level_ + 1);
    result_ = result_ && then_clause(builder_, level_ + 1);
    result_ = result_ && statement_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, RESCUE_CLAUSE, result_);
    return result_;
  }

  // [rescue_spec]
  private static boolean rescue_clause_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "rescue_clause_1")) return false;
    rescue_spec(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // &<<isTokenTightAfterPreviousToken>> macro_control [PIPE type_reference] macro_control
  static boolean rescue_macro_tail(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "rescue_macro_tail")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = rescue_macro_tail_0(builder_, level_ + 1);
    result_ = result_ && macro_control(builder_, level_ + 1);
    result_ = result_ && rescue_macro_tail_2(builder_, level_ + 1);
    result_ = result_ && macro_control(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean rescue_macro_tail_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "rescue_macro_tail_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [PIPE type_reference]
  private static boolean rescue_macro_tail_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "rescue_macro_tail_2")) return false;
    rescue_macro_tail_2_0(builder_, level_ + 1);
    return true;
  }

  // PIPE type_reference
  private static boolean rescue_macro_tail_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "rescue_macro_tail_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PIPE);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // IDENTIFIER COLON type_reference
  //                        | IDENTIFIER
  //                        | type_reference [rescue_macro_tail]
  static boolean rescue_spec(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "rescue_spec")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = rescue_spec_0(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = rescue_spec_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER COLON type_reference
  private static boolean rescue_spec_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "rescue_spec_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, IDENTIFIER, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // type_reference [rescue_macro_tail]
  private static boolean rescue_spec_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "rescue_spec_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_reference(builder_, level_ + 1);
    result_ = result_ && rescue_spec_2_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [rescue_macro_tail]
  private static boolean rescue_spec_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "rescue_spec_2_1")) return false;
    rescue_macro_tail(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // RETURN postfix_modifier
  //                    | RETURN abrupt_value_list [postfix_modifier] [heredoc_bodies]
  //                    | RETURN
  public static boolean return_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "return_statement")) return false;
    if (!nextTokenIs(builder_, RETURN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = return_statement_0(builder_, level_ + 1);
    if (!result_) result_ = return_statement_1(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, RETURN);
    exit_section_(builder_, marker_, RETURN_STATEMENT, result_);
    return result_;
  }

  // RETURN postfix_modifier
  private static boolean return_statement_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "return_statement_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, RETURN);
    result_ = result_ && postfix_modifier(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // RETURN abrupt_value_list [postfix_modifier] [heredoc_bodies]
  private static boolean return_statement_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "return_statement_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, RETURN);
    result_ = result_ && abrupt_value_list(builder_, level_ + 1);
    result_ = result_ && return_statement_1_2(builder_, level_ + 1);
    result_ = result_ && return_statement_1_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [postfix_modifier]
  private static boolean return_statement_1_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "return_statement_1_2")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  // [heredoc_bodies]
  private static boolean return_statement_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "return_statement_1_3")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // SELECT (NEWLINE | SEMICOLON)+ select_when_clause+ [else_clause] END
  public static boolean select_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "select_statement")) return false;
    if (!nextTokenIs(builder_, SELECT)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, SELECT_STATEMENT, null);
    result_ = consumeToken(builder_, SELECT);
    result_ = result_ && select_statement_1(builder_, level_ + 1);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, select_statement_2(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, select_statement_3(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // (NEWLINE | SEMICOLON)+
  private static boolean select_statement_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "select_statement_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = select_statement_1_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!select_statement_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "select_statement_1", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // NEWLINE | SEMICOLON
  private static boolean select_statement_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "select_statement_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    return result_;
  }

  // select_when_clause+
  private static boolean select_statement_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "select_statement_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = select_when_clause(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!select_when_clause(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "select_statement_2", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [else_clause]
  private static boolean select_statement_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "select_statement_3")) return false;
    else_clause(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // WHEN statement then_clause statement_list
  public static boolean select_when_clause(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "select_when_clause")) return false;
    if (!nextTokenIs(builder_, WHEN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, WHEN);
    result_ = result_ && statement(builder_, level_ + 1);
    result_ = result_ && then_clause(builder_, level_ + 1);
    result_ = result_ && statement_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, SELECT_WHEN_CLAUSE, result_);
    return result_;
  }

  /* ********************************************************** */
  // additive_expression ((LSHIFT | RSHIFT) NLS additive_expression)*
  static boolean shift_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "shift_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = additive_expression(builder_, level_ + 1);
    result_ = result_ && shift_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // ((LSHIFT | RSHIFT) NLS additive_expression)*
  private static boolean shift_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "shift_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!shift_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "shift_expression_1", pos_)) break;
    }
    return true;
  }

  // (LSHIFT | RSHIFT) NLS additive_expression
  private static boolean shift_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "shift_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = shift_expression_1_0_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && additive_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LSHIFT | RSHIFT
  private static boolean shift_expression_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "shift_expression_1_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, LSHIFT);
    if (!result_) result_ = consumeToken(builder_, RSHIFT);
    return result_;
  }

  /* ********************************************************** */
  // SIZEOF LPAREN NLS type_reference NLS RPAREN
  public static boolean sizeof_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "sizeof_expression")) return false;
    if (!nextTokenIs(builder_, SIZEOF)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, SIZEOF_EXPRESSION, null);
    result_ = consumeTokens(builder_, 1, SIZEOF, LPAREN);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, type_reference(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, RPAREN) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // &<<colonHasLeadingDeclarationWhitespace>> COLON
  static boolean spaced_colon(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "spaced_colon")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = spaced_colon_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COLON);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<colonHasLeadingDeclarationWhitespace>>
  private static boolean spaced_colon_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "spaced_colon_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = colonHasLeadingDeclarationWhitespace(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // (IDENTIFIER | CONSTANT) macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)*
  //                    | macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)+
  public static boolean spliced_hash_key(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "spliced_hash_key")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, EXPRESSION, "<spliced hash key>");
    result_ = spliced_hash_key_0(builder_, level_ + 1);
    if (!result_) result_ = spliced_hash_key_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (IDENTIFIER | CONSTANT) macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)*
  private static boolean spliced_hash_key_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "spliced_hash_key_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = spliced_hash_key_0_0(builder_, level_ + 1);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    result_ = result_ && spliced_hash_key_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | CONSTANT
  private static boolean spliced_hash_key_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "spliced_hash_key_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    return result_;
  }

  // (IDENTIFIER | CONSTANT | macro_interpolation)*
  private static boolean spliced_hash_key_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "spliced_hash_key_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!spliced_hash_key_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "spliced_hash_key_0_2", pos_)) break;
    }
    return true;
  }

  // IDENTIFIER | CONSTANT | macro_interpolation
  private static boolean spliced_hash_key_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "spliced_hash_key_0_2_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  // macro_interpolation (IDENTIFIER | CONSTANT | macro_interpolation)+
  private static boolean spliced_hash_key_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "spliced_hash_key_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_interpolation(builder_, level_ + 1);
    result_ = result_ && spliced_hash_key_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (IDENTIFIER | CONSTANT | macro_interpolation)+
  private static boolean spliced_hash_key_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "spliced_hash_key_1_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = spliced_hash_key_1_1_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!spliced_hash_key_1_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "spliced_hash_key_1_1", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | CONSTANT | macro_interpolation
  private static boolean spliced_hash_key_1_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "spliced_hash_key_1_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // type_path &<<isTokenTightAfterPreviousToken>> (STAR | DOUBLE_STAR)+
  static boolean starred_type_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "starred_type_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_path(builder_, level_ + 1);
    result_ = result_ && starred_type_expression_1(builder_, level_ + 1);
    result_ = result_ && starred_type_expression_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean starred_type_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "starred_type_expression_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (STAR | DOUBLE_STAR)+
  private static boolean starred_type_expression_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "starred_type_expression_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = starred_type_expression_2_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!starred_type_expression_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "starred_type_expression_2", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // STAR | DOUBLE_STAR
  private static boolean starred_type_expression_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "starred_type_expression_2_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_STAR);
    return result_;
  }

  /* ********************************************************** */
  // !WHEN statement_body
  public static boolean statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, STATEMENT, "<statement>");
    result_ = statement_0(builder_, level_ + 1);
    result_ = result_ && statement_body(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !WHEN
  private static boolean statement_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, WHEN);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // if_statement [trailing_logical_continuation]
  //              | unless_statement [trailing_logical_continuation]
  //              | while_statement
  //              | until_statement
  //              | begin_statement [trailing_logical_continuation | postfix_modifier]
  //              | for_statement
  //              | select_statement
  //              | return_statement
  //              | break_statement
  //              | next_statement
  //              | yield_statement
  //              | with_yield_statement
  //              | include_statement
  //              | extend_statement
  //              | multi_assignment
  //              | property_declaration
  //              | indexed_assignment
  //              | assignment
  //              | constant_assignment
  //              | macro_control
  //              | macro_control_escaped
  //              | macro_interpolation_escaped
  //              | expression_statement
  static boolean statement_body(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement_body")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = statement_body_0(builder_, level_ + 1);
    if (!result_) result_ = statement_body_1(builder_, level_ + 1);
    if (!result_) result_ = while_statement(builder_, level_ + 1);
    if (!result_) result_ = until_statement(builder_, level_ + 1);
    if (!result_) result_ = statement_body_4(builder_, level_ + 1);
    if (!result_) result_ = for_statement(builder_, level_ + 1);
    if (!result_) result_ = select_statement(builder_, level_ + 1);
    if (!result_) result_ = return_statement(builder_, level_ + 1);
    if (!result_) result_ = break_statement(builder_, level_ + 1);
    if (!result_) result_ = next_statement(builder_, level_ + 1);
    if (!result_) result_ = yield_statement(builder_, level_ + 1);
    if (!result_) result_ = with_yield_statement(builder_, level_ + 1);
    if (!result_) result_ = include_statement(builder_, level_ + 1);
    if (!result_) result_ = extend_statement(builder_, level_ + 1);
    if (!result_) result_ = multi_assignment(builder_, level_ + 1);
    if (!result_) result_ = property_declaration(builder_, level_ + 1);
    if (!result_) result_ = indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = constant_assignment(builder_, level_ + 1);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    if (!result_) result_ = macro_control_escaped(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_escaped(builder_, level_ + 1);
    if (!result_) result_ = expression_statement(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // if_statement [trailing_logical_continuation]
  private static boolean statement_body_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement_body_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = if_statement(builder_, level_ + 1);
    result_ = result_ && statement_body_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [trailing_logical_continuation]
  private static boolean statement_body_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement_body_0_1")) return false;
    trailing_logical_continuation(builder_, level_ + 1);
    return true;
  }

  // unless_statement [trailing_logical_continuation]
  private static boolean statement_body_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement_body_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = unless_statement(builder_, level_ + 1);
    result_ = result_ && statement_body_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [trailing_logical_continuation]
  private static boolean statement_body_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement_body_1_1")) return false;
    trailing_logical_continuation(builder_, level_ + 1);
    return true;
  }

  // begin_statement [trailing_logical_continuation | postfix_modifier]
  private static boolean statement_body_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement_body_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = begin_statement(builder_, level_ + 1);
    result_ = result_ && statement_body_4_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [trailing_logical_continuation | postfix_modifier]
  private static boolean statement_body_4_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement_body_4_1")) return false;
    statement_body_4_1_0(builder_, level_ + 1);
    return true;
  }

  // trailing_logical_continuation | postfix_modifier
  private static boolean statement_body_4_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement_body_4_1_0")) return false;
    boolean result_;
    result_ = trailing_logical_continuation(builder_, level_ + 1);
    if (!result_) result_ = postfix_modifier(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // statement_or_separator*
  public static boolean statement_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement_list")) return false;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, STATEMENT_LIST, "<statement list>");
    while (true) {
      int pos_ = current_position_(builder_);
      if (!statement_or_separator(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "statement_list", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, true, false, null);
    return true;
  }

  /* ********************************************************** */
  // NEWLINE | SEMICOLON | statement | stray_operator | <<recoverStatement>>
  static boolean statement_or_separator(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "statement_or_separator")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    if (!result_) result_ = statement(builder_, level_ + 1);
    if (!result_) result_ = stray_operator(builder_, level_ + 1);
    if (!result_) result_ = recoverStatement(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // &<<isAfterAssignOp>> (AND_AND | OR_OR | BANG_TILDE | CASE_EQ | MATCH_OP | SPACESHIP | EQ | NEQ | LT | LTE | GT | GTE)
  static boolean stray_operator(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "stray_operator")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = stray_operator_0(builder_, level_ + 1);
    result_ = result_ && stray_operator_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isAfterAssignOp>>
  private static boolean stray_operator_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "stray_operator_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isAfterAssignOp(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // AND_AND | OR_OR | BANG_TILDE | CASE_EQ | MATCH_OP | SPACESHIP | EQ | NEQ | LT | LTE | GT | GTE
  private static boolean stray_operator_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "stray_operator_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, AND_AND);
    if (!result_) result_ = consumeToken(builder_, OR_OR);
    if (!result_) result_ = consumeToken(builder_, BANG_TILDE);
    if (!result_) result_ = consumeToken(builder_, CASE_EQ);
    if (!result_) result_ = consumeToken(builder_, MATCH_OP);
    if (!result_) result_ = consumeToken(builder_, SPACESHIP);
    if (!result_) result_ = consumeToken(builder_, EQ);
    if (!result_) result_ = consumeToken(builder_, NEQ);
    if (!result_) result_ = consumeToken(builder_, LT);
    if (!result_) result_ = consumeToken(builder_, LTE);
    if (!result_) result_ = consumeToken(builder_, GT);
    if (!result_) result_ = consumeToken(builder_, GTE);
    return result_;
  }

  /* ********************************************************** */
  // (STRING_LITERAL | STRING_ESCAPE | interpolation_expression) (STRING_LITERAL | STRING_ESCAPE | interpolation_expression | macro_interpolation)*
  public static boolean string_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "string_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, STRING_EXPRESSION, "<string expression>");
    result_ = string_expression_0(builder_, level_ + 1);
    result_ = result_ && string_expression_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // STRING_LITERAL | STRING_ESCAPE | interpolation_expression
  private static boolean string_expression_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "string_expression_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, STRING_LITERAL);
    if (!result_) result_ = consumeToken(builder_, STRING_ESCAPE);
    if (!result_) result_ = interpolation_expression(builder_, level_ + 1);
    return result_;
  }

  // (STRING_LITERAL | STRING_ESCAPE | interpolation_expression | macro_interpolation)*
  private static boolean string_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "string_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!string_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "string_expression_1", pos_)) break;
    }
    return true;
  }

  // STRING_LITERAL | STRING_ESCAPE | interpolation_expression | macro_interpolation
  private static boolean string_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "string_expression_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, STRING_LITERAL);
    if (!result_) result_ = consumeToken(builder_, STRING_ESCAPE);
    if (!result_) result_ = interpolation_expression(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // (STRING_LITERAL | STRING_ESCAPE | macro_interpolation)+
  static boolean string_label(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "string_label")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = string_label_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!string_label_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "string_label", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // STRING_LITERAL | STRING_ESCAPE | macro_interpolation
  private static boolean string_label_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "string_label_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, STRING_LITERAL);
    if (!result_) result_ = consumeToken(builder_, STRING_ESCAPE);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // &<<isNonEmptyStringParameterName>> (STRING_LITERAL | STRING_ESCAPE)+
  public static boolean string_parameter_name(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "string_parameter_name")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, STRING_EXPRESSION, "<string parameter name>");
    result_ = string_parameter_name_0(builder_, level_ + 1);
    result_ = result_ && string_parameter_name_1(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // &<<isNonEmptyStringParameterName>>
  private static boolean string_parameter_name_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "string_parameter_name_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isNonEmptyStringParameterName(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (STRING_LITERAL | STRING_ESCAPE)+
  private static boolean string_parameter_name_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "string_parameter_name_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = string_parameter_name_1_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!string_parameter_name_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "string_parameter_name_1", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // STRING_LITERAL | STRING_ESCAPE
  private static boolean string_parameter_name_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "string_parameter_name_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, STRING_LITERAL);
    if (!result_) result_ = consumeToken(builder_, STRING_ESCAPE);
    return result_;
  }

  /* ********************************************************** */
  // [ABSTRACT] STRUCT type_name [type_parameters] [superclass_clause] class_body END
  public static boolean struct_definition(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "struct_definition")) return false;
    if (!nextTokenIs(builder_, "<struct definition>", ABSTRACT, STRUCT)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, STRUCT_DEFINITION, "<struct definition>");
    result_ = struct_definition_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, STRUCT);
    pinned_ = result_; // pin = 2
    result_ = result_ && report_error_(builder_, type_name(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, struct_definition_3(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, struct_definition_4(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, class_body(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [ABSTRACT]
  private static boolean struct_definition_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "struct_definition_0")) return false;
    consumeToken(builder_, ABSTRACT);
    return true;
  }

  // [type_parameters]
  private static boolean struct_definition_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "struct_definition_3")) return false;
    type_parameters(builder_, level_ + 1);
    return true;
  }

  // [superclass_clause]
  private static boolean struct_definition_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "struct_definition_4")) return false;
    superclass_clause(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // LT type_reference
  public static boolean superclass_clause(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "superclass_clause")) return false;
    if (!nextTokenIs(builder_, LT)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LT);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, SUPERCLASS_CLAUSE, result_);
    return result_;
  }

  /* ********************************************************** */
  // SYMBOL_COLON (STRING_LITERAL | STRING_ESCAPE | interpolation_expression)+
  //                             | SYMBOL_LITERAL &<<isTokenTightAfterPreviousToken>> macro_interpolation macro_fragment_suffix*
  //                             | COLON &<<isTokenTightAfterPreviousToken>> macro_interpolation macro_fragment_suffix*
  public static boolean symbol_string_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "symbol_string_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, SYMBOL_STRING_EXPRESSION, "<symbol string expression>");
    result_ = symbol_string_expression_0(builder_, level_ + 1);
    if (!result_) result_ = symbol_string_expression_1(builder_, level_ + 1);
    if (!result_) result_ = symbol_string_expression_2(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // SYMBOL_COLON (STRING_LITERAL | STRING_ESCAPE | interpolation_expression)+
  private static boolean symbol_string_expression_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "symbol_string_expression_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, SYMBOL_COLON);
    result_ = result_ && symbol_string_expression_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (STRING_LITERAL | STRING_ESCAPE | interpolation_expression)+
  private static boolean symbol_string_expression_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "symbol_string_expression_0_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = symbol_string_expression_0_1_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!symbol_string_expression_0_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "symbol_string_expression_0_1", pos_)) break;
    }
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // STRING_LITERAL | STRING_ESCAPE | interpolation_expression
  private static boolean symbol_string_expression_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "symbol_string_expression_0_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, STRING_LITERAL);
    if (!result_) result_ = consumeToken(builder_, STRING_ESCAPE);
    if (!result_) result_ = interpolation_expression(builder_, level_ + 1);
    return result_;
  }

  // SYMBOL_LITERAL &<<isTokenTightAfterPreviousToken>> macro_interpolation macro_fragment_suffix*
  private static boolean symbol_string_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "symbol_string_expression_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, SYMBOL_LITERAL);
    result_ = result_ && symbol_string_expression_1_1(builder_, level_ + 1);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    result_ = result_ && symbol_string_expression_1_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean symbol_string_expression_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "symbol_string_expression_1_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // macro_fragment_suffix*
  private static boolean symbol_string_expression_1_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "symbol_string_expression_1_3")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_fragment_suffix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "symbol_string_expression_1_3", pos_)) break;
    }
    return true;
  }

  // COLON &<<isTokenTightAfterPreviousToken>> macro_interpolation macro_fragment_suffix*
  private static boolean symbol_string_expression_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "symbol_string_expression_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && symbol_string_expression_2_1(builder_, level_ + 1);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    result_ = result_ && symbol_string_expression_2_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean symbol_string_expression_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "symbol_string_expression_2_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // macro_fragment_suffix*
  private static boolean symbol_string_expression_2_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "symbol_string_expression_2_3")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_fragment_suffix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "symbol_string_expression_2_3", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // THEN | NEWLINE | SEMICOLON
  static boolean then_clause(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "then_clause")) return false;
    boolean result_;
    result_ = consumeToken(builder_, THEN);
    if (!result_) result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    return result_;
  }

  /* ********************************************************** */
  // FUN top_level_fun_name [LPAREN NLS parameter_list NLS RPAREN] [COLON type_reference] method_body END
  public static boolean top_level_fun(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "top_level_fun")) return false;
    if (!nextTokenIs(builder_, FUN)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, TOP_LEVEL_FUN, null);
    result_ = consumeToken(builder_, FUN);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, top_level_fun_name(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, top_level_fun_2(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, top_level_fun_3(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, method_body(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [LPAREN NLS parameter_list NLS RPAREN]
  private static boolean top_level_fun_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "top_level_fun_2")) return false;
    top_level_fun_2_0(builder_, level_ + 1);
    return true;
  }

  // LPAREN NLS parameter_list NLS RPAREN
  private static boolean top_level_fun_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "top_level_fun_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && parameter_list(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COLON type_reference]
  private static boolean top_level_fun_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "top_level_fun_3")) return false;
    top_level_fun_3_0(builder_, level_ + 1);
    return true;
  }

  // COLON type_reference
  private static boolean top_level_fun_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "top_level_fun_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // macro_spliced_name | IDENTIFIER | keyword_identifier
  static boolean top_level_fun_name(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "top_level_fun_name")) return false;
    boolean result_;
    result_ = macro_spliced_name(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // NEWLINE
  //                               | SEMICOLON
  //                               | include_statement
  //                               | extend_statement
  //                               | annotation_usage
  //                               | class_definition
  //                               | module_definition
  //                               | struct_definition
  //                               | enum_definition
  //                               | lib_definition
  //                               | top_level_fun
  //                               | annotation_definition
  //                               | method_definition
  //                               | macro_definition
  //                               | alias_definition
  //                               | visibility_modifier
  //                               | macro_control
  //                               | macro_control_escaped
  //                               | macro_interpolation_escaped
  //                               | statement
  //                               | stray_operator
  //                               | <<recoverTopLevelStatement>>
  static boolean top_level_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "top_level_statement")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, NEWLINE);
    if (!result_) result_ = consumeToken(builder_, SEMICOLON);
    if (!result_) result_ = include_statement(builder_, level_ + 1);
    if (!result_) result_ = extend_statement(builder_, level_ + 1);
    if (!result_) result_ = annotation_usage(builder_, level_ + 1);
    if (!result_) result_ = class_definition(builder_, level_ + 1);
    if (!result_) result_ = module_definition(builder_, level_ + 1);
    if (!result_) result_ = struct_definition(builder_, level_ + 1);
    if (!result_) result_ = enum_definition(builder_, level_ + 1);
    if (!result_) result_ = lib_definition(builder_, level_ + 1);
    if (!result_) result_ = top_level_fun(builder_, level_ + 1);
    if (!result_) result_ = annotation_definition(builder_, level_ + 1);
    if (!result_) result_ = method_definition(builder_, level_ + 1);
    if (!result_) result_ = macro_definition(builder_, level_ + 1);
    if (!result_) result_ = alias_definition(builder_, level_ + 1);
    if (!result_) result_ = visibility_modifier(builder_, level_ + 1);
    if (!result_) result_ = macro_control(builder_, level_ + 1);
    if (!result_) result_ = macro_control_escaped(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation_escaped(builder_, level_ + 1);
    if (!result_) result_ = statement(builder_, level_ + 1);
    if (!result_) result_ = stray_operator(builder_, level_ + 1);
    if (!result_) result_ = recoverTopLevelStatement(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // (OR_OR | AND_AND) NLS expression [postfix_modifier]
  static boolean trailing_logical_continuation(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "trailing_logical_continuation")) return false;
    if (!nextTokenIs(builder_, "", AND_AND, OR_OR)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = trailing_logical_continuation_0(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    result_ = result_ && trailing_logical_continuation_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // OR_OR | AND_AND
  private static boolean trailing_logical_continuation_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "trailing_logical_continuation_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, OR_OR);
    if (!result_) result_ = consumeToken(builder_, AND_AND);
    return result_;
  }

  // [postfix_modifier]
  private static boolean trailing_logical_continuation_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "trailing_logical_continuation_3")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // LPAREN tuple_destructure_item (COMMA NLS tuple_destructure_item)* [COMMA] RPAREN
  //                                  | IDENTIFIER | UNDERSCORE
  static boolean tuple_destructure_item(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_destructure_item")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = tuple_destructure_item_0(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, UNDERSCORE);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LPAREN tuple_destructure_item (COMMA NLS tuple_destructure_item)* [COMMA] RPAREN
  private static boolean tuple_destructure_item_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_destructure_item_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && tuple_destructure_item(builder_, level_ + 1);
    result_ = result_ && tuple_destructure_item_0_2(builder_, level_ + 1);
    result_ = result_ && tuple_destructure_item_0_3(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA NLS tuple_destructure_item)*
  private static boolean tuple_destructure_item_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_destructure_item_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!tuple_destructure_item_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "tuple_destructure_item_0_2", pos_)) break;
    }
    return true;
  }

  // COMMA NLS tuple_destructure_item
  private static boolean tuple_destructure_item_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_destructure_item_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && tuple_destructure_item(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COMMA]
  private static boolean tuple_destructure_item_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_destructure_item_0_3")) return false;
    consumeToken(builder_, COMMA);
    return true;
  }

  /* ********************************************************** */
  // nested_indexed_assignment | assignment | expression
  static boolean tuple_entry(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_entry")) return false;
    boolean result_;
    result_ = nested_indexed_assignment(builder_, level_ + 1);
    if (!result_) result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // macro_argument_trivia tuple_entry (macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] tuple_entry)* [COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia]]
  public static boolean tuple_entry_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_entry_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, EXPRESSION_LIST, "<tuple entry list>");
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && tuple_entry(builder_, level_ + 1);
    result_ = result_ && tuple_entry_list_2(builder_, level_ + 1);
    result_ = result_ && tuple_entry_list_3(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] tuple_entry)*
  private static boolean tuple_entry_list_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_entry_list_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!tuple_entry_list_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "tuple_entry_list_2", pos_)) break;
    }
    return true;
  }

  // macro_argument_trivia COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia] tuple_entry
  private static boolean tuple_entry_list_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_entry_list_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && tuple_entry_list_2_0_3(builder_, level_ + 1);
    result_ = result_ && tuple_entry(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [interleaved_heredoc_bodies macro_argument_trivia]
  private static boolean tuple_entry_list_2_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_entry_list_2_0_3")) return false;
    tuple_entry_list_2_0_3_0(builder_, level_ + 1);
    return true;
  }

  // interleaved_heredoc_bodies macro_argument_trivia
  private static boolean tuple_entry_list_2_0_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_entry_list_2_0_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = interleaved_heredoc_bodies(builder_, level_ + 1);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia]]
  private static boolean tuple_entry_list_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_entry_list_3")) return false;
    tuple_entry_list_3_0(builder_, level_ + 1);
    return true;
  }

  // COMMA macro_argument_trivia [interleaved_heredoc_bodies macro_argument_trivia]
  private static boolean tuple_entry_list_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_entry_list_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && tuple_entry_list_3_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [interleaved_heredoc_bodies macro_argument_trivia]
  private static boolean tuple_entry_list_3_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_entry_list_3_0_2")) return false;
    tuple_entry_list_3_0_2_0(builder_, level_ + 1);
    return true;
  }

  // interleaved_heredoc_bodies macro_argument_trivia
  private static boolean tuple_entry_list_3_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_entry_list_3_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = interleaved_heredoc_bodies(builder_, level_ + 1);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // LBRACE NLS [interleaved_heredoc_bodies NLS] tuple_entry_list [heredoc_bodies] macro_argument_trivia NLS RBRACE
  public static boolean tuple_literal(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_literal")) return false;
    if (!nextTokenIs(builder_, LBRACE)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACE);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && tuple_literal_2(builder_, level_ + 1);
    result_ = result_ && tuple_entry_list(builder_, level_ + 1);
    result_ = result_ && tuple_literal_4(builder_, level_ + 1);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACE);
    exit_section_(builder_, marker_, TUPLE_LITERAL, result_);
    return result_;
  }

  // [interleaved_heredoc_bodies NLS]
  private static boolean tuple_literal_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_literal_2")) return false;
    tuple_literal_2_0(builder_, level_ + 1);
    return true;
  }

  // interleaved_heredoc_bodies NLS
  private static boolean tuple_literal_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_literal_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = interleaved_heredoc_bodies(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [heredoc_bodies]
  private static boolean tuple_literal_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "tuple_literal_4")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // ALIAS CONSTANT ASSIGN type_reference
  public static boolean type_alias_lib(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_alias_lib")) return false;
    if (!nextTokenIs(builder_, ALIAS)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, ALIAS, CONSTANT, ASSIGN);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, TYPE_ALIAS_LIB, result_);
    return result_;
  }

  /* ********************************************************** */
  // (IDENTIFIER | CONSTANT | keyword_identifier | string_label) compact_colon NLS type_reference
  //                         | type_reference
  //                         | INTEGER_LITERAL
  static boolean type_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_argument")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_argument_0(builder_, level_ + 1);
    if (!result_) result_ = type_reference(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, INTEGER_LITERAL);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (IDENTIFIER | CONSTANT | keyword_identifier | string_label) compact_colon NLS type_reference
  private static boolean type_argument_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_argument_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_argument_0_0(builder_, level_ + 1);
    result_ = result_ && compact_colon(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // IDENTIFIER | CONSTANT | keyword_identifier | string_label
  private static boolean type_argument_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_argument_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = keyword_identifier(builder_, level_ + 1);
    if (!result_) result_ = string_label(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // LPAREN NLS type_argument (NLS COMMA NLS type_argument)* [NLS COMMA] NLS RPAREN
  public static boolean type_arguments(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_arguments")) return false;
    if (!nextTokenIs(builder_, LPAREN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && type_argument(builder_, level_ + 1);
    result_ = result_ && type_arguments_3(builder_, level_ + 1);
    result_ = result_ && type_arguments_4(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, TYPE_ARGUMENTS, result_);
    return result_;
  }

  // (NLS COMMA NLS type_argument)*
  private static boolean type_arguments_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_arguments_3")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!type_arguments_3_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "type_arguments_3", pos_)) break;
    }
    return true;
  }

  // NLS COMMA NLS type_argument
  private static boolean type_arguments_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_arguments_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && type_argument(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [NLS COMMA]
  private static boolean type_arguments_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_arguments_4")) return false;
    type_arguments_4_0(builder_, level_ + 1);
    return true;
  }

  // NLS COMMA
  private static boolean type_arguments_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_arguments_4_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // type_path [type_arguments]
  //                         // `num : {{type.id}} = 0` — macro-interpolated types appear in
  //                         // macro-generated method bodies (int.cr from_digits).
  //                        | macro_interpolation
  //                        | SELF
  //                        | TYPEOF LPAREN NLS typeof_argument_list NLS RPAREN
  //                        | LPAREN type_reference (COMMA type_reference)* RPAREN
  //                        | LBRACE NLS IDENTIFIER COLON type_reference (NLS COMMA NLS IDENTIFIER COLON type_reference)* NLS RBRACE
  //                        | LBRACE NLS type_reference (NLS COMMA NLS type_reference)* NLS RBRACE
  //                        | IDENTIFIER
  static boolean type_atom(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_atom_0(builder_, level_ + 1);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, SELF);
    if (!result_) result_ = type_atom_3(builder_, level_ + 1);
    if (!result_) result_ = type_atom_4(builder_, level_ + 1);
    if (!result_) result_ = type_atom_5(builder_, level_ + 1);
    if (!result_) result_ = type_atom_6(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // type_path [type_arguments]
  private static boolean type_atom_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_path(builder_, level_ + 1);
    result_ = result_ && type_atom_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [type_arguments]
  private static boolean type_atom_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_0_1")) return false;
    type_arguments(builder_, level_ + 1);
    return true;
  }

  // TYPEOF LPAREN NLS typeof_argument_list NLS RPAREN
  private static boolean type_atom_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, TYPEOF, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && typeof_argument_list(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LPAREN type_reference (COMMA type_reference)* RPAREN
  private static boolean type_atom_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_4")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && type_atom_4_2(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA type_reference)*
  private static boolean type_atom_4_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_4_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!type_atom_4_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "type_atom_4_2", pos_)) break;
    }
    return true;
  }

  // COMMA type_reference
  private static boolean type_atom_4_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_4_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LBRACE NLS IDENTIFIER COLON type_reference (NLS COMMA NLS IDENTIFIER COLON type_reference)* NLS RBRACE
  private static boolean type_atom_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_5")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACE);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeTokens(builder_, 0, IDENTIFIER, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && type_atom_5_5(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACE);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (NLS COMMA NLS IDENTIFIER COLON type_reference)*
  private static boolean type_atom_5_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_5_5")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!type_atom_5_5_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "type_atom_5_5", pos_)) break;
    }
    return true;
  }

  // NLS COMMA NLS IDENTIFIER COLON type_reference
  private static boolean type_atom_5_5_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_5_5_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeTokens(builder_, 0, IDENTIFIER, COLON);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LBRACE NLS type_reference (NLS COMMA NLS type_reference)* NLS RBRACE
  private static boolean type_atom_6(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_6")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACE);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && type_reference(builder_, level_ + 1);
    result_ = result_ && type_atom_6_3(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACE);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (NLS COMMA NLS type_reference)*
  private static boolean type_atom_6_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_6_3")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!type_atom_6_3_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "type_atom_6_3", pos_)) break;
    }
    return true;
  }

  // NLS COMMA NLS type_reference
  private static boolean type_atom_6_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_atom_6_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // [DOUBLE_COLON] CONSTANT (DOUBLE_COLON CONSTANT)*
  //                     // `struct {{num.id}}` / `class {{name.id}} < View` / `class ::{{ model_klass }}` —
  //                     // macro-generated type names inside {% for %} bodies
  //                     // (primitives.cr, compiler_rt.cr, log/format.cr,
  //                     // io/byte_format.cr, marten). Precedes nothing sensitive: PEG only
  //                     // reaches the interpolation when no CONSTANT starts the name.
  //                     | [DOUBLE_COLON] macro_interpolation
  static boolean type_name(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_name")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_name_0(builder_, level_ + 1);
    if (!result_) result_ = type_name_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON] CONSTANT (DOUBLE_COLON CONSTANT)*
  private static boolean type_name_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_name_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_name_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, CONSTANT);
    result_ = result_ && type_name_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean type_name_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_name_0_0")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  // (DOUBLE_COLON CONSTANT)*
  private static boolean type_name_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_name_0_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!type_name_0_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "type_name_0_2", pos_)) break;
    }
    return true;
  }

  // DOUBLE_COLON CONSTANT
  private static boolean type_name_0_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_name_0_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeTokens(builder_, 0, DOUBLE_COLON, CONSTANT);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON] macro_interpolation
  private static boolean type_name_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_name_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_name_1_0(builder_, level_ + 1);
    result_ = result_ && macro_interpolation(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean type_name_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_name_1_0")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  /* ********************************************************** */
  // [STAR] CONSTANT [ASSIGN type_reference]
  static boolean type_parameter_item(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_parameter_item")) return false;
    if (!nextTokenIs(builder_, "", CONSTANT, STAR)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_parameter_item_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, CONSTANT);
    result_ = result_ && type_parameter_item_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [STAR]
  private static boolean type_parameter_item_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_parameter_item_0")) return false;
    consumeToken(builder_, STAR);
    return true;
  }

  // [ASSIGN type_reference]
  private static boolean type_parameter_item_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_parameter_item_2")) return false;
    type_parameter_item_2_0(builder_, level_ + 1);
    return true;
  }

  // ASSIGN type_reference
  private static boolean type_parameter_item_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_parameter_item_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ASSIGN);
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // LPAREN NLS type_parameter_item (COMMA NLS type_parameter_item)* [COMMA] NLS RPAREN
  public static boolean type_parameters(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_parameters")) return false;
    if (!nextTokenIs(builder_, LPAREN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && type_parameter_item(builder_, level_ + 1);
    result_ = result_ && type_parameters_3(builder_, level_ + 1);
    result_ = result_ && type_parameters_4(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, TYPE_PARAMETERS, result_);
    return result_;
  }

  // (COMMA NLS type_parameter_item)*
  private static boolean type_parameters_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_parameters_3")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!type_parameters_3_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "type_parameters_3", pos_)) break;
    }
    return true;
  }

  // COMMA NLS type_parameter_item
  private static boolean type_parameters_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_parameters_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && type_parameter_item(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COMMA]
  private static boolean type_parameters_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_parameters_4")) return false;
    consumeToken(builder_, COMMA);
    return true;
  }

  /* ********************************************************** */
  // [DOUBLE_COLON] type_path_piece (DOUBLE_COLON type_path_piece)*
  public static boolean type_path(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_path")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, TYPE_PATH, "<type path>");
    result_ = type_path_0(builder_, level_ + 1);
    result_ = result_ && type_path_piece(builder_, level_ + 1);
    result_ = result_ && type_path_2(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // [DOUBLE_COLON]
  private static boolean type_path_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_path_0")) return false;
    consumeToken(builder_, DOUBLE_COLON);
    return true;
  }

  // (DOUBLE_COLON type_path_piece)*
  private static boolean type_path_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_path_2")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!type_path_2_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "type_path_2", pos_)) break;
    }
    return true;
  }

  // DOUBLE_COLON type_path_piece
  private static boolean type_path_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_path_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, DOUBLE_COLON);
    result_ = result_ && type_path_piece(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // (CONSTANT | macro_interpolation) macro_fragment_suffix*
  static boolean type_path_piece(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_path_piece")) return false;
    if (!nextTokenIs(builder_, "", CONSTANT, MACRO_INTERPOLATION_BEGIN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_path_piece_0(builder_, level_ + 1);
    result_ = result_ && type_path_piece_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // CONSTANT | macro_interpolation
  private static boolean type_path_piece_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_path_piece_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = macro_interpolation(builder_, level_ + 1);
    return result_;
  }

  // macro_fragment_suffix*
  private static boolean type_path_piece_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_path_piece_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!macro_fragment_suffix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "type_path_piece_1", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // type_union (COMMA NLS type_union)* ARROW [type_union]
  //                  | type_union [ARROW [type_union]]
  //                  | ARROW [type_union]
  public static boolean type_reference(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_reference")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _COLLAPSE_, TYPE_REFERENCE, "<type reference>");
    result_ = type_reference_0(builder_, level_ + 1);
    if (!result_) result_ = type_reference_1(builder_, level_ + 1);
    if (!result_) result_ = type_reference_2(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // type_union (COMMA NLS type_union)* ARROW [type_union]
  private static boolean type_reference_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_reference_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_union(builder_, level_ + 1);
    result_ = result_ && type_reference_0_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, ARROW);
    result_ = result_ && type_reference_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA NLS type_union)*
  private static boolean type_reference_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_reference_0_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!type_reference_0_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "type_reference_0_1", pos_)) break;
    }
    return true;
  }

  // COMMA NLS type_union
  private static boolean type_reference_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_reference_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && type_union(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [type_union]
  private static boolean type_reference_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_reference_0_3")) return false;
    type_union(builder_, level_ + 1);
    return true;
  }

  // type_union [ARROW [type_union]]
  private static boolean type_reference_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_reference_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_union(builder_, level_ + 1);
    result_ = result_ && type_reference_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [ARROW [type_union]]
  private static boolean type_reference_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_reference_1_1")) return false;
    type_reference_1_1_0(builder_, level_ + 1);
    return true;
  }

  // ARROW [type_union]
  private static boolean type_reference_1_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_reference_1_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ARROW);
    result_ = result_ && type_reference_1_1_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [type_union]
  private static boolean type_reference_1_1_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_reference_1_1_0_1")) return false;
    type_union(builder_, level_ + 1);
    return true;
  }

  // ARROW [type_union]
  private static boolean type_reference_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_reference_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, ARROW);
    result_ = result_ && type_reference_2_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [type_union]
  private static boolean type_reference_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_reference_2_1")) return false;
    type_union(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // STAR type_path [type_arguments] [QUESTION]
  //                        | type_atom type_suffix*
  static boolean type_single(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_single")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_single_0(builder_, level_ + 1);
    if (!result_) result_ = type_single_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // STAR type_path [type_arguments] [QUESTION]
  private static boolean type_single_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_single_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, STAR);
    result_ = result_ && type_path(builder_, level_ + 1);
    result_ = result_ && type_single_0_2(builder_, level_ + 1);
    result_ = result_ && type_single_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [type_arguments]
  private static boolean type_single_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_single_0_2")) return false;
    type_arguments(builder_, level_ + 1);
    return true;
  }

  // [QUESTION]
  private static boolean type_single_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_single_0_3")) return false;
    consumeToken(builder_, QUESTION);
    return true;
  }

  // type_atom type_suffix*
  private static boolean type_single_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_single_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_atom(builder_, level_ + 1);
    result_ = result_ && type_single_1_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // type_suffix*
  private static boolean type_single_1_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_single_1_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!type_suffix(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "type_single_1_1", pos_)) break;
    }
    return true;
  }

  /* ********************************************************** */
  // QUESTION
  //                       | STAR
  //                       | DOUBLE_STAR
  //                       | LBRACKET (INTEGER_LITERAL | type_path) RBRACKET
  //                       | DOT CLASS
  static boolean type_suffix(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_suffix")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, QUESTION);
    if (!result_) result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, DOUBLE_STAR);
    if (!result_) result_ = type_suffix_3(builder_, level_ + 1);
    if (!result_) result_ = parseTokens(builder_, 0, DOT, CLASS);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LBRACKET (INTEGER_LITERAL | type_path) RBRACKET
  private static boolean type_suffix_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_suffix_3")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LBRACKET);
    result_ = result_ && type_suffix_3_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACKET);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // INTEGER_LITERAL | type_path
  private static boolean type_suffix_3_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_suffix_3_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, INTEGER_LITERAL);
    if (!result_) result_ = type_path(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // type_single (PIPE NLS type_single)*
  static boolean type_union(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_union")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_single(builder_, level_ + 1);
    result_ = result_ && type_union_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (PIPE NLS type_single)*
  private static boolean type_union_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_union_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!type_union_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "type_union_1", pos_)) break;
    }
    return true;
  }

  // PIPE NLS type_single
  private static boolean type_union_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "type_union_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, PIPE);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && type_single(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // type_path [type_arguments] LBRACE NLS [hash_entry_list | expression_list] NLS RBRACE
  static boolean typed_collection_literal(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "typed_collection_literal")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = type_path(builder_, level_ + 1);
    result_ = result_ && typed_collection_literal_1(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, LBRACE);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && typed_collection_literal_4(builder_, level_ + 1);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RBRACE);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [type_arguments]
  private static boolean typed_collection_literal_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "typed_collection_literal_1")) return false;
    type_arguments(builder_, level_ + 1);
    return true;
  }

  // [hash_entry_list | expression_list]
  private static boolean typed_collection_literal_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "typed_collection_literal_4")) return false;
    typed_collection_literal_4_0(builder_, level_ + 1);
    return true;
  }

  // hash_entry_list | expression_list
  private static boolean typed_collection_literal_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "typed_collection_literal_4_0")) return false;
    boolean result_;
    result_ = hash_entry_list(builder_, level_ + 1);
    if (!result_) result_ = expression_list(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // expression (COMMA NLS expression)* [COMMA]
  static boolean typeof_argument_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "typeof_argument_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = expression(builder_, level_ + 1);
    result_ = result_ && typeof_argument_list_1(builder_, level_ + 1);
    result_ = result_ && typeof_argument_list_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (COMMA NLS expression)*
  private static boolean typeof_argument_list_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "typeof_argument_list_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!typeof_argument_list_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "typeof_argument_list_1", pos_)) break;
    }
    return true;
  }

  // COMMA NLS expression
  private static boolean typeof_argument_list_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "typeof_argument_list_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [COMMA]
  private static boolean typeof_argument_list_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "typeof_argument_list_2")) return false;
    consumeToken(builder_, COMMA);
    return true;
  }

  /* ********************************************************** */
  // TYPEOF LPAREN NLS typeof_argument_list NLS RPAREN
  public static boolean typeof_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "typeof_expression")) return false;
    if (!nextTokenIs(builder_, TYPEOF)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, TYPEOF_EXPRESSION, null);
    result_ = consumeTokens(builder_, 1, TYPEOF, LPAREN);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, NLS(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, typeof_argument_list(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, NLS(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, RPAREN) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // (PLUS | MINUS | TILDE | STAR | CARET | BANG) unary_expression
  //                            | &<<isBlockPassAllowed>> AMPERSAND unary_expression
  //                            | &<<isWrapUnaryAllowed>> (WRAP_PLUS | WRAP_MINUS) unary_expression
  //                             | postfix_expression
  static boolean unary_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "unary_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = unary_expression_0(builder_, level_ + 1);
    if (!result_) result_ = unary_expression_1(builder_, level_ + 1);
    if (!result_) result_ = unary_expression_2(builder_, level_ + 1);
    if (!result_) result_ = postfix_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (PLUS | MINUS | TILDE | STAR | CARET | BANG) unary_expression
  private static boolean unary_expression_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "unary_expression_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = unary_expression_0_0(builder_, level_ + 1);
    result_ = result_ && unary_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // PLUS | MINUS | TILDE | STAR | CARET | BANG
  private static boolean unary_expression_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "unary_expression_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, PLUS);
    if (!result_) result_ = consumeToken(builder_, MINUS);
    if (!result_) result_ = consumeToken(builder_, TILDE);
    if (!result_) result_ = consumeToken(builder_, STAR);
    if (!result_) result_ = consumeToken(builder_, CARET);
    if (!result_) result_ = consumeToken(builder_, BANG);
    return result_;
  }

  // &<<isBlockPassAllowed>> AMPERSAND unary_expression
  private static boolean unary_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "unary_expression_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = unary_expression_1_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, AMPERSAND);
    result_ = result_ && unary_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isBlockPassAllowed>>
  private static boolean unary_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "unary_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isBlockPassAllowed(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // &<<isWrapUnaryAllowed>> (WRAP_PLUS | WRAP_MINUS) unary_expression
  private static boolean unary_expression_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "unary_expression_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = unary_expression_2_0(builder_, level_ + 1);
    result_ = result_ && unary_expression_2_1(builder_, level_ + 1);
    result_ = result_ && unary_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isWrapUnaryAllowed>>
  private static boolean unary_expression_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "unary_expression_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isWrapUnaryAllowed(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // WRAP_PLUS | WRAP_MINUS
  private static boolean unary_expression_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "unary_expression_2_1")) return false;
    boolean result_;
    result_ = consumeToken(builder_, WRAP_PLUS);
    if (!result_) result_ = consumeToken(builder_, WRAP_MINUS);
    return result_;
  }

  /* ********************************************************** */
  // UNINITIALIZED type_reference
  public static boolean uninitialized_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "uninitialized_expression")) return false;
    if (!nextTokenIs(builder_, UNINITIALIZED)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, UNINITIALIZED_EXPRESSION, null);
    result_ = consumeToken(builder_, UNINITIALIZED);
    pinned_ = result_; // pin = 1
    result_ = result_ && type_reference(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // UNINITIALIZED !type_reference
  static boolean uninitialized_variable_reference(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "uninitialized_variable_reference")) return false;
    if (!nextTokenIs(builder_, UNINITIALIZED)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, UNINITIALIZED);
    result_ = result_ && uninitialized_variable_reference_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !type_reference
  private static boolean uninitialized_variable_reference_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "uninitialized_variable_reference_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !type_reference(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // UNLESS condition [heredoc_bodies] then_clause statement_list [else_clause] END
  public static boolean unless_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "unless_statement")) return false;
    if (!nextTokenIs(builder_, UNLESS)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, UNLESS_STATEMENT, null);
    result_ = consumeToken(builder_, UNLESS);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, condition(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, unless_statement_2(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, then_clause(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, statement_list(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, unless_statement_5(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [heredoc_bodies]
  private static boolean unless_statement_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "unless_statement_2")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

  // [else_clause]
  private static boolean unless_statement_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "unless_statement_5")) return false;
    else_clause(builder_, level_ + 1);
    return true;
  }

  /* ********************************************************** */
  // UNTIL condition then_clause statement_list END
  public static boolean until_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "until_statement")) return false;
    if (!nextTokenIs(builder_, UNTIL)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, UNTIL_STATEMENT, null);
    result_ = consumeToken(builder_, UNTIL);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, condition(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, then_clause(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, statement_list(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // instance_var_access | class_var_access | GLOBAL_VAR | IDENTIFIER
  //                        | keyword_variable
  //                        | macro_fresh_variable
  static boolean variable(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "variable")) return false;
    boolean result_;
    result_ = instance_var_access(builder_, level_ + 1);
    if (!result_) result_ = class_var_access(builder_, level_ + 1);
    if (!result_) result_ = consumeToken(builder_, GLOBAL_VAR);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = keyword_variable(builder_, level_ + 1);
    if (!result_) result_ = macro_fresh_variable(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // GLOBAL_VAR | IDENTIFIER | CONSTANT | keyword_variable_value | uninitialized_variable_reference
  public static boolean variable_reference(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "variable_reference")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, VARIABLE_REFERENCE, "<variable reference>");
    result_ = consumeToken(builder_, GLOBAL_VAR);
    if (!result_) result_ = consumeToken(builder_, IDENTIFIER);
    if (!result_) result_ = consumeToken(builder_, CONSTANT);
    if (!result_) result_ = keyword_variable_value(builder_, level_ + 1);
    if (!result_) result_ = uninitialized_variable_reference(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // (PRIVATE | PROTECTED) (method_definition | macro_definition | class_definition | struct_definition | module_definition | enum_definition | annotation_definition | alias_definition | lib_definition | constant_assignment | statement)
  //                       | (PRIVATE | PROTECTED) SELF DOT IDENTIFIER [call_args | bare_argument_list] [block]
  //                       | (PRIVATE | PROTECTED) &NEWLINE
  public static boolean visibility_modifier(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier")) return false;
    if (!nextTokenIs(builder_, "<visibility modifier>", PRIVATE, PROTECTED)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, VISIBILITY_MODIFIER, "<visibility modifier>");
    result_ = visibility_modifier_0(builder_, level_ + 1);
    if (!result_) result_ = visibility_modifier_1(builder_, level_ + 1);
    if (!result_) result_ = visibility_modifier_2(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // (PRIVATE | PROTECTED) (method_definition | macro_definition | class_definition | struct_definition | module_definition | enum_definition | annotation_definition | alias_definition | lib_definition | constant_assignment | statement)
  private static boolean visibility_modifier_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = visibility_modifier_0_0(builder_, level_ + 1);
    result_ = result_ && visibility_modifier_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // PRIVATE | PROTECTED
  private static boolean visibility_modifier_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier_0_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, PRIVATE);
    if (!result_) result_ = consumeToken(builder_, PROTECTED);
    return result_;
  }

  // method_definition | macro_definition | class_definition | struct_definition | module_definition | enum_definition | annotation_definition | alias_definition | lib_definition | constant_assignment | statement
  private static boolean visibility_modifier_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier_0_1")) return false;
    boolean result_;
    result_ = method_definition(builder_, level_ + 1);
    if (!result_) result_ = macro_definition(builder_, level_ + 1);
    if (!result_) result_ = class_definition(builder_, level_ + 1);
    if (!result_) result_ = struct_definition(builder_, level_ + 1);
    if (!result_) result_ = module_definition(builder_, level_ + 1);
    if (!result_) result_ = enum_definition(builder_, level_ + 1);
    if (!result_) result_ = annotation_definition(builder_, level_ + 1);
    if (!result_) result_ = alias_definition(builder_, level_ + 1);
    if (!result_) result_ = lib_definition(builder_, level_ + 1);
    if (!result_) result_ = constant_assignment(builder_, level_ + 1);
    if (!result_) result_ = statement(builder_, level_ + 1);
    return result_;
  }

  // (PRIVATE | PROTECTED) SELF DOT IDENTIFIER [call_args | bare_argument_list] [block]
  private static boolean visibility_modifier_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = visibility_modifier_1_0(builder_, level_ + 1);
    result_ = result_ && consumeTokens(builder_, 0, SELF, DOT, IDENTIFIER);
    result_ = result_ && visibility_modifier_1_4(builder_, level_ + 1);
    result_ = result_ && visibility_modifier_1_5(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // PRIVATE | PROTECTED
  private static boolean visibility_modifier_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier_1_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, PRIVATE);
    if (!result_) result_ = consumeToken(builder_, PROTECTED);
    return result_;
  }

  // [call_args | bare_argument_list]
  private static boolean visibility_modifier_1_4(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier_1_4")) return false;
    visibility_modifier_1_4_0(builder_, level_ + 1);
    return true;
  }

  // call_args | bare_argument_list
  private static boolean visibility_modifier_1_4_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier_1_4_0")) return false;
    boolean result_;
    result_ = call_args(builder_, level_ + 1);
    if (!result_) result_ = bare_argument_list(builder_, level_ + 1);
    return result_;
  }

  // [block]
  private static boolean visibility_modifier_1_5(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier_1_5")) return false;
    block(builder_, level_ + 1);
    return true;
  }

  // (PRIVATE | PROTECTED) &NEWLINE
  private static boolean visibility_modifier_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = visibility_modifier_2_0(builder_, level_ + 1);
    result_ = result_ && visibility_modifier_2_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // PRIVATE | PROTECTED
  private static boolean visibility_modifier_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier_2_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, PRIVATE);
    if (!result_) result_ = consumeToken(builder_, PROTECTED);
    return result_;
  }

  // &NEWLINE
  private static boolean visibility_modifier_2_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "visibility_modifier_2_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = consumeToken(builder_, NEWLINE);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // WHEN when_entry_list then_clause statement_list
  public static boolean when_clause(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "when_clause")) return false;
    if (!nextTokenIs(builder_, WHEN)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, WHEN);
    result_ = result_ && when_entry_list(builder_, level_ + 1);
    result_ = result_ && then_clause(builder_, level_ + 1);
    result_ = result_ && statement_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, WHEN_CLAUSE, result_);
    return result_;
  }

  /* ********************************************************** */
  // multi_assignment | assignment | expression
  static boolean when_condition_entry(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "when_condition_entry")) return false;
    boolean result_;
    result_ = multi_assignment(builder_, level_ + 1);
    if (!result_) result_ = assignment(builder_, level_ + 1);
    if (!result_) result_ = expression(builder_, level_ + 1);
    return result_;
  }

  /* ********************************************************** */
  // (implicit_when_comparison | when_condition_entry)
  //                             (macro_argument_trivia COMMA macro_argument_trivia (implicit_when_comparison | when_condition_entry))*
  //                             [macro_argument_trivia COMMA]
  static boolean when_entry_list(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "when_entry_list")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = when_entry_list_0(builder_, level_ + 1);
    result_ = result_ && when_entry_list_1(builder_, level_ + 1);
    result_ = result_ && when_entry_list_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // implicit_when_comparison | when_condition_entry
  private static boolean when_entry_list_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "when_entry_list_0")) return false;
    boolean result_;
    result_ = implicit_when_comparison(builder_, level_ + 1);
    if (!result_) result_ = when_condition_entry(builder_, level_ + 1);
    return result_;
  }

  // (macro_argument_trivia COMMA macro_argument_trivia (implicit_when_comparison | when_condition_entry))*
  private static boolean when_entry_list_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "when_entry_list_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!when_entry_list_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "when_entry_list_1", pos_)) break;
    }
    return true;
  }

  // macro_argument_trivia COMMA macro_argument_trivia (implicit_when_comparison | when_condition_entry)
  private static boolean when_entry_list_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "when_entry_list_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    result_ = result_ && macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && when_entry_list_1_0_3(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // implicit_when_comparison | when_condition_entry
  private static boolean when_entry_list_1_0_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "when_entry_list_1_0_3")) return false;
    boolean result_;
    result_ = implicit_when_comparison(builder_, level_ + 1);
    if (!result_) result_ = when_condition_entry(builder_, level_ + 1);
    return result_;
  }

  // [macro_argument_trivia COMMA]
  private static boolean when_entry_list_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "when_entry_list_2")) return false;
    when_entry_list_2_0(builder_, level_ + 1);
    return true;
  }

  // macro_argument_trivia COMMA
  private static boolean when_entry_list_2_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "when_entry_list_2_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = macro_argument_trivia(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, COMMA);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // WHILE condition then_clause statement_list END
  public static boolean while_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "while_statement")) return false;
    if (!nextTokenIs(builder_, WHILE)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, WHILE_STATEMENT, null);
    result_ = consumeToken(builder_, WHILE);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, condition(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, then_clause(builder_, level_ + 1)) && result_;
    result_ = pinned_ && report_error_(builder_, statement_list(builder_, level_ + 1)) && result_;
    result_ = pinned_ && consumeToken(builder_, END) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // WITH expression YIELD [LPAREN argument_list RPAREN | bare_argument_list]
  public static boolean with_yield_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "with_yield_statement")) return false;
    if (!nextTokenIs(builder_, WITH)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, WITH_YIELD_STATEMENT, null);
    result_ = consumeToken(builder_, WITH);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, expression(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, consumeToken(builder_, YIELD)) && result_;
    result_ = pinned_ && with_yield_statement_3(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [LPAREN argument_list RPAREN | bare_argument_list]
  private static boolean with_yield_statement_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "with_yield_statement_3")) return false;
    with_yield_statement_3_0(builder_, level_ + 1);
    return true;
  }

  // LPAREN argument_list RPAREN | bare_argument_list
  private static boolean with_yield_statement_3_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "with_yield_statement_3_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = with_yield_statement_3_0_0(builder_, level_ + 1);
    if (!result_) result_ = bare_argument_list(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LPAREN argument_list RPAREN
  private static boolean with_yield_statement_3_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "with_yield_statement_3_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && argument_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // and_bitwise_expression (CARET NLS and_bitwise_expression)*
  static boolean xor_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "xor_expression")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = and_bitwise_expression(builder_, level_ + 1);
    result_ = result_ && xor_expression_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // (CARET NLS and_bitwise_expression)*
  private static boolean xor_expression_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "xor_expression_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!xor_expression_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "xor_expression_1", pos_)) break;
    }
    return true;
  }

  // CARET NLS and_bitwise_expression
  private static boolean xor_expression_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "xor_expression_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, CARET);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && and_bitwise_expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // YIELD yield_expression_args
  public static boolean yield_expression(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_expression")) return false;
    if (!nextTokenIs(builder_, YIELD)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, YIELD_EXPRESSION, null);
    result_ = consumeToken(builder_, YIELD);
    pinned_ = result_; // pin = 1
    result_ = result_ && yield_expression_args(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  /* ********************************************************** */
  // [yield_leading_argument] (COMMA NLS expression)*
  //                                 | LPAREN argument_list RPAREN
  static boolean yield_expression_args(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_expression_args")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = yield_expression_args_0(builder_, level_ + 1);
    if (!result_) result_ = yield_expression_args_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [yield_leading_argument] (COMMA NLS expression)*
  private static boolean yield_expression_args_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_expression_args_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = yield_expression_args_0_0(builder_, level_ + 1);
    result_ = result_ && yield_expression_args_0_1(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [yield_leading_argument]
  private static boolean yield_expression_args_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_expression_args_0_0")) return false;
    yield_leading_argument(builder_, level_ + 1);
    return true;
  }

  // (COMMA NLS expression)*
  private static boolean yield_expression_args_0_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_expression_args_0_1")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!yield_expression_args_0_1_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "yield_expression_args_0_1", pos_)) break;
    }
    return true;
  }

  // COMMA NLS expression
  private static boolean yield_expression_args_0_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_expression_args_0_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, COMMA);
    result_ = result_ && NLS(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // LPAREN argument_list RPAREN
  private static boolean yield_expression_args_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_expression_args_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && argument_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  /* ********************************************************** */
  // !IF !UNLESS expression
  static boolean yield_leading_argument(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_leading_argument")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = yield_leading_argument_0(builder_, level_ + 1);
    result_ = result_ && yield_leading_argument_1(builder_, level_ + 1);
    result_ = result_ && expression(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // !IF
  private static boolean yield_leading_argument_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_leading_argument_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, IF);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // !UNLESS
  private static boolean yield_leading_argument_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_leading_argument_1")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NOT_);
    result_ = !consumeToken(builder_, UNLESS);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  /* ********************************************************** */
  // YIELD [&<<isTokenTightAfterPreviousToken>> LPAREN argument_list RPAREN | bare_argument_list | LPAREN argument_list RPAREN] [postfix_modifier] [heredoc_bodies]
  public static boolean yield_statement(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_statement")) return false;
    if (!nextTokenIs(builder_, YIELD)) return false;
    boolean result_, pinned_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, YIELD_STATEMENT, null);
    result_ = consumeToken(builder_, YIELD);
    pinned_ = result_; // pin = 1
    result_ = result_ && report_error_(builder_, yield_statement_1(builder_, level_ + 1));
    result_ = pinned_ && report_error_(builder_, yield_statement_2(builder_, level_ + 1)) && result_;
    result_ = pinned_ && yield_statement_3(builder_, level_ + 1) && result_;
    exit_section_(builder_, level_, marker_, result_, pinned_, null);
    return result_ || pinned_;
  }

  // [&<<isTokenTightAfterPreviousToken>> LPAREN argument_list RPAREN | bare_argument_list | LPAREN argument_list RPAREN]
  private static boolean yield_statement_1(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_statement_1")) return false;
    yield_statement_1_0(builder_, level_ + 1);
    return true;
  }

  // &<<isTokenTightAfterPreviousToken>> LPAREN argument_list RPAREN | bare_argument_list | LPAREN argument_list RPAREN
  private static boolean yield_statement_1_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_statement_1_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = yield_statement_1_0_0(builder_, level_ + 1);
    if (!result_) result_ = bare_argument_list(builder_, level_ + 1);
    if (!result_) result_ = yield_statement_1_0_2(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>> LPAREN argument_list RPAREN
  private static boolean yield_statement_1_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_statement_1_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = yield_statement_1_0_0_0(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, LPAREN);
    result_ = result_ && argument_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // &<<isTokenTightAfterPreviousToken>>
  private static boolean yield_statement_1_0_0_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_statement_1_0_0_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _AND_);
    result_ = isTokenTightAfterPreviousToken(builder_, level_ + 1);
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // LPAREN argument_list RPAREN
  private static boolean yield_statement_1_0_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_statement_1_0_2")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = consumeToken(builder_, LPAREN);
    result_ = result_ && argument_list(builder_, level_ + 1);
    result_ = result_ && consumeToken(builder_, RPAREN);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

  // [postfix_modifier]
  private static boolean yield_statement_2(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_statement_2")) return false;
    postfix_modifier(builder_, level_ + 1);
    return true;
  }

  // [heredoc_bodies]
  private static boolean yield_statement_3(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "yield_statement_3")) return false;
    heredoc_bodies(builder_, level_ + 1);
    return true;
  }

}
