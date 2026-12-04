// This is a generated file. Not intended for manual editing.
package de.magynhard.crystal.psi;

import com.intellij.psi.tree.IElementType;
import com.intellij.psi.PsiElement;
import com.intellij.lang.ASTNode;
import de.magynhard.crystal.stubs.CrystalStubElementTypeFactory;
import de.magynhard.crystal.lexer.CrystalTokenType;
import de.magynhard.crystal.psi.impl.*;

public interface CrystalTypes {

  IElementType ALIAS_DEFINITION = CrystalStubElementTypeFactory.create("ALIAS_DEFINITION");
  IElementType ALIGNOF_EXPRESSION = new CrystalElementType("ALIGNOF_EXPRESSION");
  IElementType ANNOTATION_DEFINITION = CrystalStubElementTypeFactory.create("ANNOTATION_DEFINITION");
  IElementType ANNOTATION_USAGE = new CrystalElementType("ANNOTATION_USAGE");
  IElementType ARGUMENT = new CrystalElementType("ARGUMENT");
  IElementType ARGUMENT_LIST = new CrystalElementType("ARGUMENT_LIST");
  IElementType ARRAY_LITERAL = new CrystalElementType("ARRAY_LITERAL");
  IElementType ASM_EXPRESSION = new CrystalElementType("ASM_EXPRESSION");
  IElementType ASM_OPERAND = new CrystalElementType("ASM_OPERAND");
  IElementType ASSIGNMENT = new CrystalElementType("ASSIGNMENT");
  IElementType BARE_ARGUMENT = new CrystalElementType("BARE_ARGUMENT");
  IElementType BARE_ARGUMENT_LIST = new CrystalElementType("BARE_ARGUMENT_LIST");
  IElementType BARE_METHOD_CALL_EXPRESSION = new CrystalElementType("BARE_METHOD_CALL_EXPRESSION");
  IElementType BEGIN_STATEMENT = new CrystalElementType("BEGIN_STATEMENT");
  IElementType BLOCK = new CrystalElementType("BLOCK");
  IElementType BRACKET_CALL_ACCESS = new CrystalElementType("BRACKET_CALL_ACCESS");
  IElementType BREAK_STATEMENT = new CrystalElementType("BREAK_STATEMENT");
  IElementType CALL_ARGS = new CrystalElementType("CALL_ARGS");
  IElementType CASE_STATEMENT = new CrystalElementType("CASE_STATEMENT");
  IElementType CLASS_BODY = new CrystalElementType("CLASS_BODY");
  IElementType CLASS_DEFINITION = CrystalStubElementTypeFactory.create("CLASS_DEFINITION");
  IElementType CLASS_VAR_ACCESS = new CrystalElementType("CLASS_VAR_ACCESS");
  IElementType COMMAND_EXPRESSION = new CrystalElementType("COMMAND_EXPRESSION");
  IElementType CONDITION = new CrystalElementType("CONDITION");
  IElementType CONSTANT_ASSIGNMENT = CrystalStubElementTypeFactory.create("CONSTANT_ASSIGNMENT");
  IElementType DOT_CALL_ACCESS = new CrystalElementType("DOT_CALL_ACCESS");
  IElementType ELSE_CLAUSE = new CrystalElementType("ELSE_CLAUSE");
  IElementType ELSIF_CLAUSE = new CrystalElementType("ELSIF_CLAUSE");
  IElementType ENSURE_CLAUSE = new CrystalElementType("ENSURE_CLAUSE");
  IElementType ENUM_BODY = new CrystalElementType("ENUM_BODY");
  IElementType ENUM_CONSTANT = new CrystalElementType("ENUM_CONSTANT");
  IElementType ENUM_DEFINITION = CrystalStubElementTypeFactory.create("ENUM_DEFINITION");
  IElementType EXPRESSION = new CrystalElementType("EXPRESSION");
  IElementType EXPRESSION_LIST = new CrystalElementType("EXPRESSION_LIST");
  IElementType EXPRESSION_STATEMENT = new CrystalElementType("EXPRESSION_STATEMENT");
  IElementType EXTEND_STATEMENT = new CrystalElementType("EXTEND_STATEMENT");
  IElementType FOR_STATEMENT = new CrystalElementType("FOR_STATEMENT");
  IElementType FUN_DEFINITION = CrystalStubElementTypeFactory.create("FUN_DEFINITION");
  IElementType GROUPED_EXPRESSION = new CrystalElementType("GROUPED_EXPRESSION");
  IElementType HASH_ENTRY = new CrystalElementType("HASH_ENTRY");
  IElementType HASH_ENTRY_LIST = new CrystalElementType("HASH_ENTRY_LIST");
  IElementType HASH_LITERAL = new CrystalElementType("HASH_LITERAL");
  IElementType HEREDOC_BODIES = new CrystalElementType("HEREDOC_BODIES");
  IElementType HEREDOC_LITERAL = new CrystalElementType("HEREDOC_LITERAL");
  IElementType IF_STATEMENT = new CrystalElementType("IF_STATEMENT");
  IElementType IMPLICIT_OBJECT_CALL = new CrystalElementType("IMPLICIT_OBJECT_CALL");
  IElementType INCLUDE_STATEMENT = new CrystalElementType("INCLUDE_STATEMENT");
  IElementType INDEXED_ASSIGNMENT = new CrystalElementType("INDEXED_ASSIGNMENT");
  IElementType INSTANCE_ALIGNOF_EXPRESSION = new CrystalElementType("INSTANCE_ALIGNOF_EXPRESSION");
  IElementType INSTANCE_SIZEOF_EXPRESSION = new CrystalElementType("INSTANCE_SIZEOF_EXPRESSION");
  IElementType INSTANCE_VAR_ACCESS = new CrystalElementType("INSTANCE_VAR_ACCESS");
  IElementType IN_CLAUSE = new CrystalElementType("IN_CLAUSE");
  IElementType LIB_BODY = new CrystalElementType("LIB_BODY");
  IElementType LIB_DEFINITION = CrystalStubElementTypeFactory.create("LIB_DEFINITION");
  IElementType LIB_EXTERNAL_VAR = new CrystalElementType("LIB_EXTERNAL_VAR");
  IElementType LIB_FIELD = new CrystalElementType("LIB_FIELD");
  IElementType LIB_STRUCT_DEFINITION = new CrystalElementType("LIB_STRUCT_DEFINITION");
  IElementType LIB_TYPE_ALIAS = new CrystalElementType("LIB_TYPE_ALIAS");
  IElementType LIB_UNION_DEFINITION = new CrystalElementType("LIB_UNION_DEFINITION");
  IElementType MACRO_BODY = new CrystalElementType("MACRO_BODY");
  IElementType MACRO_BRANCH_METHOD_HEADER = new CrystalElementType("MACRO_BRANCH_METHOD_HEADER");
  IElementType MACRO_CONTROL = new CrystalElementType("MACRO_CONTROL");
  IElementType MACRO_CONTROL_ESCAPED = new CrystalElementType("MACRO_CONTROL_ESCAPED");
  IElementType MACRO_DEFINITION = CrystalStubElementTypeFactory.create("MACRO_DEFINITION");
  IElementType MACRO_FRESH_VARIABLE = new CrystalElementType("MACRO_FRESH_VARIABLE");
  IElementType MACRO_IF_ENVELOPE = new CrystalElementType("MACRO_IF_ENVELOPE");
  IElementType MACRO_INTERPOLATION = new CrystalElementType("MACRO_INTERPOLATION");
  IElementType MACRO_INTERPOLATION_ESCAPED = new CrystalElementType("MACRO_INTERPOLATION_ESCAPED");
  IElementType METHOD_BODY = new CrystalElementType("METHOD_BODY");
  IElementType METHOD_CALL_EXPRESSION = CrystalStubElementTypeFactory.create("METHOD_CALL_EXPRESSION");
  IElementType METHOD_DEFINITION = CrystalStubElementTypeFactory.create("METHOD_DEFINITION");
  IElementType MODULE_DEFINITION = CrystalStubElementTypeFactory.create("MODULE_DEFINITION");
  IElementType MULTI_ASSIGNMENT = new CrystalElementType("MULTI_ASSIGNMENT");
  IElementType MULTI_ASSIGN_TARGET = new CrystalElementType("MULTI_ASSIGN_TARGET");
  IElementType NAMESPACE_ACCESS = new CrystalElementType("NAMESPACE_ACCESS");
  IElementType NESTED_ASSIGNMENT = new CrystalElementType("NESTED_ASSIGNMENT");
  IElementType NESTED_INDEXED_ASSIGNMENT = new CrystalElementType("NESTED_INDEXED_ASSIGNMENT");
  IElementType NEXT_STATEMENT = new CrystalElementType("NEXT_STATEMENT");
  IElementType OFFSETOF_EXPRESSION = new CrystalElementType("OFFSETOF_EXPRESSION");
  IElementType OPERATOR_SYMBOL = new CrystalElementType("OPERATOR_SYMBOL");
  IElementType PARAMETER = new CrystalElementType("PARAMETER");
  IElementType PARAMETER_LIST = new CrystalElementType("PARAMETER_LIST");
  IElementType PERCENT_LITERAL = new CrystalElementType("PERCENT_LITERAL");
  IElementType POINTEROF_EXPRESSION = new CrystalElementType("POINTEROF_EXPRESSION");
  IElementType POSTFIX_CONDITION_ASSIGNMENT = new CrystalElementType("POSTFIX_CONDITION_ASSIGNMENT");
  IElementType POSTFIX_MODIFIER = new CrystalElementType("POSTFIX_MODIFIER");
  IElementType PROC_LITERAL = new CrystalElementType("PROC_LITERAL");
  IElementType PROPERTY_DECLARATION = new CrystalElementType("PROPERTY_DECLARATION");
  IElementType REGEX_EXPRESSION = new CrystalElementType("REGEX_EXPRESSION");
  IElementType REQUIRE_STATEMENT = new CrystalElementType("REQUIRE_STATEMENT");
  IElementType RESCUE_CLAUSE = new CrystalElementType("RESCUE_CLAUSE");
  IElementType RETURN_STATEMENT = new CrystalElementType("RETURN_STATEMENT");
  IElementType SELECT_STATEMENT = new CrystalElementType("SELECT_STATEMENT");
  IElementType SELECT_WHEN_CLAUSE = new CrystalElementType("SELECT_WHEN_CLAUSE");
  IElementType SIZEOF_EXPRESSION = new CrystalElementType("SIZEOF_EXPRESSION");
  IElementType STATEMENT = new CrystalElementType("STATEMENT");
  IElementType STATEMENT_LIST = new CrystalElementType("STATEMENT_LIST");
  IElementType STRING_EXPRESSION = new CrystalElementType("STRING_EXPRESSION");
  IElementType STRUCT_DEFINITION = CrystalStubElementTypeFactory.create("STRUCT_DEFINITION");
  IElementType SUPERCLASS_CLAUSE = new CrystalElementType("SUPERCLASS_CLAUSE");
  IElementType SYMBOL_STRING_EXPRESSION = new CrystalElementType("SYMBOL_STRING_EXPRESSION");
  IElementType TOP_LEVEL_FUN = new CrystalElementType("TOP_LEVEL_FUN");
  IElementType TUPLE_LITERAL = new CrystalElementType("TUPLE_LITERAL");
  IElementType TYPEOF_EXPRESSION = new CrystalElementType("TYPEOF_EXPRESSION");
  IElementType TYPE_ALIAS_LIB = new CrystalElementType("TYPE_ALIAS_LIB");
  IElementType TYPE_ARGUMENTS = new CrystalElementType("TYPE_ARGUMENTS");
  IElementType TYPE_PARAMETERS = new CrystalElementType("TYPE_PARAMETERS");
  IElementType TYPE_PATH = new CrystalElementType("TYPE_PATH");
  IElementType TYPE_REFERENCE = new CrystalElementType("TYPE_REFERENCE");
  IElementType UNINITIALIZED_EXPRESSION = new CrystalElementType("UNINITIALIZED_EXPRESSION");
  IElementType UNLESS_STATEMENT = new CrystalElementType("UNLESS_STATEMENT");
  IElementType UNTIL_STATEMENT = new CrystalElementType("UNTIL_STATEMENT");
  IElementType VARIABLE_REFERENCE = new CrystalElementType("VARIABLE_REFERENCE");
  IElementType VISIBILITY_MODIFIER = new CrystalElementType("VISIBILITY_MODIFIER");
  IElementType WHEN_CLAUSE = new CrystalElementType("WHEN_CLAUSE");
  IElementType WHILE_STATEMENT = new CrystalElementType("WHILE_STATEMENT");
  IElementType WITH_YIELD_STATEMENT = new CrystalElementType("WITH_YIELD_STATEMENT");
  IElementType YIELD_EXPRESSION = new CrystalElementType("YIELD_EXPRESSION");
  IElementType YIELD_STATEMENT = new CrystalElementType("YIELD_STATEMENT");

  IElementType ABSTRACT = new CrystalTokenType("ABSTRACT");
  IElementType ALIAS = new CrystalTokenType("ALIAS");
  IElementType ALIGNOF = new CrystalTokenType("ALIGNOF");
  IElementType AMPERSAND = new CrystalTokenType("AMPERSAND");
  IElementType AMPERSAND_ASSIGN = new CrystalTokenType("AMPERSAND_ASSIGN");
  IElementType AND_AND = new CrystalTokenType("AND_AND");
  IElementType AND_AND_ASSIGN = new CrystalTokenType("AND_AND_ASSIGN");
  IElementType ANNOTATION = new CrystalTokenType("ANNOTATION");
  IElementType ARROW = new CrystalTokenType("ARROW");
  IElementType AS = new CrystalTokenType("AS");
  IElementType ASM = new CrystalTokenType("ASM");
  IElementType ASSIGN = new CrystalTokenType("ASSIGN");
  IElementType AS_QUESTION = new CrystalTokenType("AS_QUESTION");
  IElementType AT = new CrystalTokenType("AT");
  IElementType BACKTICK = new CrystalTokenType("BACKTICK");
  IElementType BANG = new CrystalTokenType("BANG");
  IElementType BANG_TILDE = new CrystalTokenType("BANG_TILDE");
  IElementType BEGIN = new CrystalTokenType("BEGIN");
  IElementType BREAK = new CrystalTokenType("BREAK");
  IElementType CARET = new CrystalTokenType("CARET");
  IElementType CARET_ASSIGN = new CrystalTokenType("CARET_ASSIGN");
  IElementType CASE = new CrystalTokenType("CASE");
  IElementType CASE_EQ = new CrystalTokenType("CASE_EQ");
  IElementType CHAR_LITERAL = new CrystalTokenType("CHAR_LITERAL");
  IElementType CLASS = new CrystalTokenType("CLASS");
  IElementType CLASS_VAR = new CrystalTokenType("CLASS_VAR");
  IElementType COLON = new CrystalTokenType("COLON");
  IElementType COMMA = new CrystalTokenType("COMMA");
  IElementType COMMAND_BEGIN = new CrystalTokenType("COMMAND_BEGIN");
  IElementType COMMAND_END = new CrystalTokenType("COMMAND_END");
  IElementType COMMAND_LITERAL = new CrystalTokenType("COMMAND_LITERAL");
  IElementType CONSTANT = new CrystalTokenType("CONSTANT");
  IElementType DEF = new CrystalTokenType("DEF");
  IElementType DO = new CrystalTokenType("DO");
  IElementType DOT = new CrystalTokenType("DOT");
  IElementType DOTDOT = new CrystalTokenType("DOTDOT");
  IElementType DOTDOTDOT = new CrystalTokenType("DOTDOTDOT");
  IElementType DOUBLE_ARROW = new CrystalTokenType("DOUBLE_ARROW");
  IElementType DOUBLE_COLON = new CrystalTokenType("DOUBLE_COLON");
  IElementType DOUBLE_SLASH = new CrystalTokenType("DOUBLE_SLASH");
  IElementType DOUBLE_SLASH_ASSIGN = new CrystalTokenType("DOUBLE_SLASH_ASSIGN");
  IElementType DOUBLE_STAR = new CrystalTokenType("DOUBLE_STAR");
  IElementType DOUBLE_STAR_ASSIGN = new CrystalTokenType("DOUBLE_STAR_ASSIGN");
  IElementType ELSE = new CrystalTokenType("ELSE");
  IElementType ELSIF = new CrystalTokenType("ELSIF");
  IElementType END = new CrystalTokenType("END");
  IElementType ENSURE = new CrystalTokenType("ENSURE");
  IElementType ENUM = new CrystalTokenType("ENUM");
  IElementType EQ = new CrystalTokenType("EQ");
  IElementType EXTEND = new CrystalTokenType("EXTEND");
  IElementType FALSE = new CrystalTokenType("FALSE");
  IElementType FLOAT_LITERAL = new CrystalTokenType("FLOAT_LITERAL");
  IElementType FOR = new CrystalTokenType("FOR");
  IElementType FORALL = new CrystalTokenType("FORALL");
  IElementType FUN = new CrystalTokenType("FUN");
  IElementType GLOBAL_VAR = new CrystalTokenType("GLOBAL_VAR");
  IElementType GT = new CrystalTokenType("GT");
  IElementType GTE = new CrystalTokenType("GTE");
  IElementType HASH = new CrystalTokenType("HASH");
  IElementType HEREDOC_CONTENT = new CrystalTokenType("HEREDOC_CONTENT");
  IElementType HEREDOC_END = new CrystalTokenType("HEREDOC_END");
  IElementType HEREDOC_START = new CrystalTokenType("HEREDOC_START");
  IElementType IDENTIFIER = new CrystalTokenType("IDENTIFIER");
  IElementType IF = new CrystalTokenType("IF");
  IElementType IN = new CrystalTokenType("IN");
  IElementType INCLUDE = new CrystalTokenType("INCLUDE");
  IElementType INSTANCE_ALIGNOF = new CrystalTokenType("INSTANCE_ALIGNOF");
  IElementType INSTANCE_SIZEOF = new CrystalTokenType("INSTANCE_SIZEOF");
  IElementType INSTANCE_VAR = new CrystalTokenType("INSTANCE_VAR");
  IElementType INTEGER_LITERAL = new CrystalTokenType("INTEGER_LITERAL");
  IElementType IS_A = new CrystalTokenType("IS_A");
  IElementType LBRACE = new CrystalTokenType("LBRACE");
  IElementType LBRACKET = new CrystalTokenType("LBRACKET");
  IElementType LIB = new CrystalTokenType("LIB");
  IElementType LINE_COMMENT = new CrystalTokenType("LINE_COMMENT");
  IElementType LPAREN = new CrystalTokenType("LPAREN");
  IElementType LSHIFT = new CrystalTokenType("LSHIFT");
  IElementType LSHIFT_ASSIGN = new CrystalTokenType("LSHIFT_ASSIGN");
  IElementType LT = new CrystalTokenType("LT");
  IElementType LTE = new CrystalTokenType("LTE");
  IElementType MACRO = new CrystalTokenType("MACRO");
  IElementType MACRO_BODY_CONTENT = new CrystalTokenType("MACRO_BODY_CONTENT");
  IElementType MACRO_CONTROL_BEGIN = new CrystalTokenType("MACRO_CONTROL_BEGIN");
  IElementType MACRO_CONTROL_END = new CrystalTokenType("MACRO_CONTROL_END");
  IElementType MACRO_CONTROL_ESCAPED_BEGIN = new CrystalTokenType("MACRO_CONTROL_ESCAPED_BEGIN");
  IElementType MACRO_FRESH_VAR = new CrystalTokenType("MACRO_FRESH_VAR");
  IElementType MACRO_INTERPOLATION_BEGIN = new CrystalTokenType("MACRO_INTERPOLATION_BEGIN");
  IElementType MACRO_INTERPOLATION_END = new CrystalTokenType("MACRO_INTERPOLATION_END");
  IElementType MACRO_INTERPOLATION_ESCAPED_BEGIN = new CrystalTokenType("MACRO_INTERPOLATION_ESCAPED_BEGIN");
  IElementType MATCH_OP = new CrystalTokenType("MATCH_OP");
  IElementType MINUS = new CrystalTokenType("MINUS");
  IElementType MINUS_ASSIGN = new CrystalTokenType("MINUS_ASSIGN");
  IElementType MODULE = new CrystalTokenType("MODULE");
  IElementType NEQ = new CrystalTokenType("NEQ");
  IElementType NEWLINE = new CrystalTokenType("NEWLINE");
  IElementType NEXT = new CrystalTokenType("NEXT");
  IElementType NIL = new CrystalTokenType("NIL");
  IElementType NIL_QUESTION = new CrystalTokenType("NIL_QUESTION");
  IElementType OF = new CrystalTokenType("OF");
  IElementType OFFSETOF = new CrystalTokenType("OFFSETOF");
  IElementType OR_OR = new CrystalTokenType("OR_OR");
  IElementType OR_OR_ASSIGN = new CrystalTokenType("OR_OR_ASSIGN");
  IElementType OUT = new CrystalTokenType("OUT");
  IElementType PERCENT = new CrystalTokenType("PERCENT");
  IElementType PERCENT_ASSIGN = new CrystalTokenType("PERCENT_ASSIGN");
  IElementType PERCENT_LITERAL_BEGIN = new CrystalTokenType("PERCENT_LITERAL_BEGIN");
  IElementType PERCENT_LITERAL_END = new CrystalTokenType("PERCENT_LITERAL_END");
  IElementType PERCENT_SYMBOL_BEGIN = new CrystalTokenType("PERCENT_SYMBOL_BEGIN");
  IElementType PERCENT_SYMBOL_END = new CrystalTokenType("PERCENT_SYMBOL_END");
  IElementType PERCENT_WORD_ARRAY_BEGIN = new CrystalTokenType("PERCENT_WORD_ARRAY_BEGIN");
  IElementType PERCENT_WORD_ARRAY_END = new CrystalTokenType("PERCENT_WORD_ARRAY_END");
  IElementType PIPE = new CrystalTokenType("PIPE");
  IElementType PIPE_ASSIGN = new CrystalTokenType("PIPE_ASSIGN");
  IElementType PLUS = new CrystalTokenType("PLUS");
  IElementType PLUS_ASSIGN = new CrystalTokenType("PLUS_ASSIGN");
  IElementType POINTEROF = new CrystalTokenType("POINTEROF");
  IElementType PREVIOUS_DEF = new CrystalTokenType("PREVIOUS_DEF");
  IElementType PRIVATE = new CrystalTokenType("PRIVATE");
  IElementType PROTECTED = new CrystalTokenType("PROTECTED");
  IElementType QUESTION = new CrystalTokenType("QUESTION");
  IElementType RBRACE = new CrystalTokenType("RBRACE");
  IElementType RBRACKET = new CrystalTokenType("RBRACKET");
  IElementType REGEX_BEGIN = new CrystalTokenType("REGEX_BEGIN");
  IElementType REGEX_END = new CrystalTokenType("REGEX_END");
  IElementType REGEX_LITERAL = new CrystalTokenType("REGEX_LITERAL");
  IElementType REQUIRE = new CrystalTokenType("REQUIRE");
  IElementType RESCUE = new CrystalTokenType("RESCUE");
  IElementType RESPONDS_TO = new CrystalTokenType("RESPONDS_TO");
  IElementType RETURN = new CrystalTokenType("RETURN");
  IElementType RPAREN = new CrystalTokenType("RPAREN");
  IElementType RSHIFT = new CrystalTokenType("RSHIFT");
  IElementType RSHIFT_ASSIGN = new CrystalTokenType("RSHIFT_ASSIGN");
  IElementType SELECT = new CrystalTokenType("SELECT");
  IElementType SELF = new CrystalTokenType("SELF");
  IElementType SEMICOLON = new CrystalTokenType("SEMICOLON");
  IElementType SIZEOF = new CrystalTokenType("SIZEOF");
  IElementType SLASH = new CrystalTokenType("SLASH");
  IElementType SLASH_ASSIGN = new CrystalTokenType("SLASH_ASSIGN");
  IElementType SPACESHIP = new CrystalTokenType("SPACESHIP");
  IElementType STAR = new CrystalTokenType("STAR");
  IElementType STAR_ASSIGN = new CrystalTokenType("STAR_ASSIGN");
  IElementType STRING_ESCAPE = new CrystalTokenType("STRING_ESCAPE");
  IElementType STRING_INTERPOLATION_BEGIN = new CrystalTokenType("STRING_INTERPOLATION_BEGIN");
  IElementType STRING_INTERPOLATION_END = new CrystalTokenType("STRING_INTERPOLATION_END");
  IElementType STRING_LITERAL = new CrystalTokenType("STRING_LITERAL");
  IElementType STRUCT = new CrystalTokenType("STRUCT");
  IElementType SUPER = new CrystalTokenType("SUPER");
  IElementType SYMBOL_COLON = new CrystalTokenType("SYMBOL_COLON");
  IElementType SYMBOL_LITERAL = new CrystalTokenType("SYMBOL_LITERAL");
  IElementType THEN = new CrystalTokenType("THEN");
  IElementType TILDE = new CrystalTokenType("TILDE");
  IElementType TRUE = new CrystalTokenType("TRUE");
  IElementType TYPEOF = new CrystalTokenType("TYPEOF");
  IElementType UNDERSCORE = new CrystalTokenType("UNDERSCORE");
  IElementType UNINITIALIZED = new CrystalTokenType("UNINITIALIZED");
  IElementType UNION = new CrystalTokenType("UNION");
  IElementType UNLESS = new CrystalTokenType("UNLESS");
  IElementType UNTIL = new CrystalTokenType("UNTIL");
  IElementType VERBATIM = new CrystalTokenType("VERBATIM");
  IElementType WHEN = new CrystalTokenType("WHEN");
  IElementType WHILE = new CrystalTokenType("WHILE");
  IElementType WITH = new CrystalTokenType("WITH");
  IElementType WRAP_DOUBLE_STAR = new CrystalTokenType("WRAP_DOUBLE_STAR");
  IElementType WRAP_DOUBLE_STAR_ASSIGN = new CrystalTokenType("WRAP_DOUBLE_STAR_ASSIGN");
  IElementType WRAP_MINUS = new CrystalTokenType("WRAP_MINUS");
  IElementType WRAP_MINUS_ASSIGN = new CrystalTokenType("WRAP_MINUS_ASSIGN");
  IElementType WRAP_PLUS = new CrystalTokenType("WRAP_PLUS");
  IElementType WRAP_PLUS_ASSIGN = new CrystalTokenType("WRAP_PLUS_ASSIGN");
  IElementType WRAP_STAR = new CrystalTokenType("WRAP_STAR");
  IElementType WRAP_STAR_ASSIGN = new CrystalTokenType("WRAP_STAR_ASSIGN");
  IElementType YIELD = new CrystalTokenType("YIELD");

  class Factory {
    public static PsiElement createElement(ASTNode node) {
      IElementType type = node.getElementType();
      if (type == ALIAS_DEFINITION) {
        return new CrystalAliasDefinitionImpl(node);
      }
      else if (type == ALIGNOF_EXPRESSION) {
        return new CrystalAlignofExpressionImpl(node);
      }
      else if (type == ANNOTATION_DEFINITION) {
        return new CrystalAnnotationDefinitionImpl(node);
      }
      else if (type == ANNOTATION_USAGE) {
        return new CrystalAnnotationUsageImpl(node);
      }
      else if (type == ARGUMENT) {
        return new CrystalArgumentImpl(node);
      }
      else if (type == ARGUMENT_LIST) {
        return new CrystalArgumentListImpl(node);
      }
      else if (type == ARRAY_LITERAL) {
        return new CrystalArrayLiteralImpl(node);
      }
      else if (type == ASM_EXPRESSION) {
        return new CrystalAsmExpressionImpl(node);
      }
      else if (type == ASM_OPERAND) {
        return new CrystalAsmOperandImpl(node);
      }
      else if (type == ASSIGNMENT) {
        return new CrystalAssignmentImpl(node);
      }
      else if (type == BARE_ARGUMENT) {
        return new CrystalBareArgumentImpl(node);
      }
      else if (type == BARE_ARGUMENT_LIST) {
        return new CrystalBareArgumentListImpl(node);
      }
      else if (type == BARE_METHOD_CALL_EXPRESSION) {
        return new CrystalBareMethodCallExpressionImpl(node);
      }
      else if (type == BEGIN_STATEMENT) {
        return new CrystalBeginStatementImpl(node);
      }
      else if (type == BLOCK) {
        return new CrystalBlockImpl(node);
      }
      else if (type == BRACKET_CALL_ACCESS) {
        return new CrystalBracketCallAccessImpl(node);
      }
      else if (type == BREAK_STATEMENT) {
        return new CrystalBreakStatementImpl(node);
      }
      else if (type == CALL_ARGS) {
        return new CrystalCallArgsImpl(node);
      }
      else if (type == CASE_STATEMENT) {
        return new CrystalCaseStatementImpl(node);
      }
      else if (type == CLASS_BODY) {
        return new CrystalClassBodyImpl(node);
      }
      else if (type == CLASS_DEFINITION) {
        return new CrystalClassDefinitionImpl(node);
      }
      else if (type == CLASS_VAR_ACCESS) {
        return new CrystalClassVarAccessImpl(node);
      }
      else if (type == COMMAND_EXPRESSION) {
        return new CrystalCommandExpressionImpl(node);
      }
      else if (type == CONDITION) {
        return new CrystalConditionImpl(node);
      }
      else if (type == CONSTANT_ASSIGNMENT) {
        return new CrystalConstantAssignmentImpl(node);
      }
      else if (type == DOT_CALL_ACCESS) {
        return new CrystalDotCallAccessImpl(node);
      }
      else if (type == ELSE_CLAUSE) {
        return new CrystalElseClauseImpl(node);
      }
      else if (type == ELSIF_CLAUSE) {
        return new CrystalElsifClauseImpl(node);
      }
      else if (type == ENSURE_CLAUSE) {
        return new CrystalEnsureClauseImpl(node);
      }
      else if (type == ENUM_BODY) {
        return new CrystalEnumBodyImpl(node);
      }
      else if (type == ENUM_CONSTANT) {
        return new CrystalEnumConstantImpl(node);
      }
      else if (type == ENUM_DEFINITION) {
        return new CrystalEnumDefinitionImpl(node);
      }
      else if (type == EXPRESSION) {
        return new CrystalExpressionImpl(node);
      }
      else if (type == EXPRESSION_LIST) {
        return new CrystalExpressionListImpl(node);
      }
      else if (type == EXPRESSION_STATEMENT) {
        return new CrystalExpressionStatementImpl(node);
      }
      else if (type == EXTEND_STATEMENT) {
        return new CrystalExtendStatementImpl(node);
      }
      else if (type == FOR_STATEMENT) {
        return new CrystalForStatementImpl(node);
      }
      else if (type == FUN_DEFINITION) {
        return new CrystalFunDefinitionImpl(node);
      }
      else if (type == GROUPED_EXPRESSION) {
        return new CrystalGroupedExpressionImpl(node);
      }
      else if (type == HASH_ENTRY) {
        return new CrystalHashEntryImpl(node);
      }
      else if (type == HASH_ENTRY_LIST) {
        return new CrystalHashEntryListImpl(node);
      }
      else if (type == HASH_LITERAL) {
        return new CrystalHashLiteralImpl(node);
      }
      else if (type == HEREDOC_BODIES) {
        return new CrystalHeredocBodiesImpl(node);
      }
      else if (type == HEREDOC_LITERAL) {
        return new CrystalHeredocLiteralImpl(node);
      }
      else if (type == IF_STATEMENT) {
        return new CrystalIfStatementImpl(node);
      }
      else if (type == IMPLICIT_OBJECT_CALL) {
        return new CrystalImplicitObjectCallImpl(node);
      }
      else if (type == INCLUDE_STATEMENT) {
        return new CrystalIncludeStatementImpl(node);
      }
      else if (type == INDEXED_ASSIGNMENT) {
        return new CrystalIndexedAssignmentImpl(node);
      }
      else if (type == INSTANCE_ALIGNOF_EXPRESSION) {
        return new CrystalInstanceAlignofExpressionImpl(node);
      }
      else if (type == INSTANCE_SIZEOF_EXPRESSION) {
        return new CrystalInstanceSizeofExpressionImpl(node);
      }
      else if (type == INSTANCE_VAR_ACCESS) {
        return new CrystalInstanceVarAccessImpl(node);
      }
      else if (type == IN_CLAUSE) {
        return new CrystalInClauseImpl(node);
      }
      else if (type == LIB_BODY) {
        return new CrystalLibBodyImpl(node);
      }
      else if (type == LIB_DEFINITION) {
        return new CrystalLibDefinitionImpl(node);
      }
      else if (type == LIB_EXTERNAL_VAR) {
        return new CrystalLibExternalVarImpl(node);
      }
      else if (type == LIB_FIELD) {
        return new CrystalLibFieldImpl(node);
      }
      else if (type == LIB_STRUCT_DEFINITION) {
        return new CrystalLibStructDefinitionImpl(node);
      }
      else if (type == LIB_TYPE_ALIAS) {
        return new CrystalLibTypeAliasImpl(node);
      }
      else if (type == LIB_UNION_DEFINITION) {
        return new CrystalLibUnionDefinitionImpl(node);
      }
      else if (type == MACRO_BODY) {
        return new CrystalMacroBodyImpl(node);
      }
      else if (type == MACRO_BRANCH_METHOD_HEADER) {
        return new CrystalMacroBranchMethodHeaderImpl(node);
      }
      else if (type == MACRO_CONTROL) {
        return new CrystalMacroControlImpl(node);
      }
      else if (type == MACRO_CONTROL_ESCAPED) {
        return new CrystalMacroControlEscapedImpl(node);
      }
      else if (type == MACRO_DEFINITION) {
        return new CrystalMacroDefinitionImpl(node);
      }
      else if (type == MACRO_FRESH_VARIABLE) {
        return new CrystalMacroFreshVariableImpl(node);
      }
      else if (type == MACRO_IF_ENVELOPE) {
        return new CrystalMacroIfEnvelopeImpl(node);
      }
      else if (type == MACRO_INTERPOLATION) {
        return new CrystalMacroInterpolationImpl(node);
      }
      else if (type == MACRO_INTERPOLATION_ESCAPED) {
        return new CrystalMacroInterpolationEscapedImpl(node);
      }
      else if (type == METHOD_BODY) {
        return new CrystalMethodBodyImpl(node);
      }
      else if (type == METHOD_CALL_EXPRESSION) {
        return new CrystalMethodCallExpressionImpl(node);
      }
      else if (type == METHOD_DEFINITION) {
        return new CrystalMethodDefinitionImpl(node);
      }
      else if (type == MODULE_DEFINITION) {
        return new CrystalModuleDefinitionImpl(node);
      }
      else if (type == MULTI_ASSIGNMENT) {
        return new CrystalMultiAssignmentImpl(node);
      }
      else if (type == MULTI_ASSIGN_TARGET) {
        return new CrystalMultiAssignTargetImpl(node);
      }
      else if (type == NAMESPACE_ACCESS) {
        return new CrystalNamespaceAccessImpl(node);
      }
      else if (type == NESTED_ASSIGNMENT) {
        return new CrystalNestedAssignmentImpl(node);
      }
      else if (type == NESTED_INDEXED_ASSIGNMENT) {
        return new CrystalNestedIndexedAssignmentImpl(node);
      }
      else if (type == NEXT_STATEMENT) {
        return new CrystalNextStatementImpl(node);
      }
      else if (type == OFFSETOF_EXPRESSION) {
        return new CrystalOffsetofExpressionImpl(node);
      }
      else if (type == OPERATOR_SYMBOL) {
        return new CrystalOperatorSymbolImpl(node);
      }
      else if (type == PARAMETER) {
        return new CrystalParameterImpl(node);
      }
      else if (type == PARAMETER_LIST) {
        return new CrystalParameterListImpl(node);
      }
      else if (type == PERCENT_LITERAL) {
        return new CrystalPercentLiteralImpl(node);
      }
      else if (type == POINTEROF_EXPRESSION) {
        return new CrystalPointerofExpressionImpl(node);
      }
      else if (type == POSTFIX_CONDITION_ASSIGNMENT) {
        return new CrystalPostfixConditionAssignmentImpl(node);
      }
      else if (type == POSTFIX_MODIFIER) {
        return new CrystalPostfixModifierImpl(node);
      }
      else if (type == PROC_LITERAL) {
        return new CrystalProcLiteralImpl(node);
      }
      else if (type == PROPERTY_DECLARATION) {
        return new CrystalPropertyDeclarationImpl(node);
      }
      else if (type == REGEX_EXPRESSION) {
        return new CrystalRegexExpressionImpl(node);
      }
      else if (type == REQUIRE_STATEMENT) {
        return new CrystalRequireStatementImpl(node);
      }
      else if (type == RESCUE_CLAUSE) {
        return new CrystalRescueClauseImpl(node);
      }
      else if (type == RETURN_STATEMENT) {
        return new CrystalReturnStatementImpl(node);
      }
      else if (type == SELECT_STATEMENT) {
        return new CrystalSelectStatementImpl(node);
      }
      else if (type == SELECT_WHEN_CLAUSE) {
        return new CrystalSelectWhenClauseImpl(node);
      }
      else if (type == SIZEOF_EXPRESSION) {
        return new CrystalSizeofExpressionImpl(node);
      }
      else if (type == STATEMENT) {
        return new CrystalStatementImpl(node);
      }
      else if (type == STATEMENT_LIST) {
        return new CrystalStatementListImpl(node);
      }
      else if (type == STRING_EXPRESSION) {
        return new CrystalStringExpressionImpl(node);
      }
      else if (type == STRUCT_DEFINITION) {
        return new CrystalStructDefinitionImpl(node);
      }
      else if (type == SUPERCLASS_CLAUSE) {
        return new CrystalSuperclassClauseImpl(node);
      }
      else if (type == SYMBOL_STRING_EXPRESSION) {
        return new CrystalSymbolStringExpressionImpl(node);
      }
      else if (type == TOP_LEVEL_FUN) {
        return new CrystalTopLevelFunImpl(node);
      }
      else if (type == TUPLE_LITERAL) {
        return new CrystalTupleLiteralImpl(node);
      }
      else if (type == TYPEOF_EXPRESSION) {
        return new CrystalTypeofExpressionImpl(node);
      }
      else if (type == TYPE_ALIAS_LIB) {
        return new CrystalTypeAliasLibImpl(node);
      }
      else if (type == TYPE_ARGUMENTS) {
        return new CrystalTypeArgumentsImpl(node);
      }
      else if (type == TYPE_PARAMETERS) {
        return new CrystalTypeParametersImpl(node);
      }
      else if (type == TYPE_PATH) {
        return new CrystalTypePathImpl(node);
      }
      else if (type == TYPE_REFERENCE) {
        return new CrystalTypeReferenceImpl(node);
      }
      else if (type == UNINITIALIZED_EXPRESSION) {
        return new CrystalUninitializedExpressionImpl(node);
      }
      else if (type == UNLESS_STATEMENT) {
        return new CrystalUnlessStatementImpl(node);
      }
      else if (type == UNTIL_STATEMENT) {
        return new CrystalUntilStatementImpl(node);
      }
      else if (type == VARIABLE_REFERENCE) {
        return new CrystalVariableReferenceImpl(node);
      }
      else if (type == VISIBILITY_MODIFIER) {
        return new CrystalVisibilityModifierImpl(node);
      }
      else if (type == WHEN_CLAUSE) {
        return new CrystalWhenClauseImpl(node);
      }
      else if (type == WHILE_STATEMENT) {
        return new CrystalWhileStatementImpl(node);
      }
      else if (type == WITH_YIELD_STATEMENT) {
        return new CrystalWithYieldStatementImpl(node);
      }
      else if (type == YIELD_EXPRESSION) {
        return new CrystalYieldExpressionImpl(node);
      }
      else if (type == YIELD_STATEMENT) {
        return new CrystalYieldStatementImpl(node);
      }
      throw new AssertionError("Unknown element type: " + type);
    }
  }
}
