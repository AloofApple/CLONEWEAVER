package com.thesis.antiunification.term;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class pGenU {

  private static final Set<String> ADT_TYPES = Set.of(
    "AnnotationDeclaration",
    "AnnotationExpr",
    "AnnotationMemberDeclaration",
    "ArrayAccessExpr",
    "ArrayCreationExpr",
    "ArrayCreationLevel",
    "ArrayInitializerExpr",
    "ArrayType",
    "AssertStmt",
    "AssignExpr",
    "BinaryExpr",
    "BlockStmt",
    "BodyDeclaration",
    "BooleanLiteralExpr",
    "BreakStmt",
    "CallableDeclaration",
    "CastExpr",
    "CatchClause",
    "CharLiteralExpr",
    "ClassExpr",
    "ClassOrInterfaceDeclaration",
    "ClassOrInterfaceType",
    "CompactConstructorDeclaration",
    "CompilationUnit",
    "ComponentPatternExpr",
    "ConditionalExpr",
    "ConstructorDeclaration",
    "ContinueStmt",
    "DoStmt",
    "DoubleLiteralExpr",
    "EmptyStmt",
    "EnclosedExpr",
    "EnumConstantDeclaration",
    "EnumDeclaration",
    "ExplicitConstructorInvocationStmt",
    "Expression",
    "ExpressionStmt",
    "FieldAccessExpr",
    "FieldDeclaration",
    "ForEachStmt",
    "ForStmt",
    "IfStmt",
    "ImportDeclaration",
    "InitializerDeclaration",
    "InstanceOfExpr",
    "IntegerLiteralExpr",
    "IntersectionType",
    "LabeledStmt",
    "LambdaExpr",
    "LiteralExpr",
    "LiteralStringValueExpr",
    "LocalClassDeclarationStmt",
    "LocalRecordDeclarationStmt",
    "LongLiteralExpr",
    "MarkerAnnotationExpr",
    "MatchAllPatternExpr",
    "MemberValuePair",
    "MethodCallExpr",
    "MethodDeclaration",
    "MethodReferenceExpr",
    "Modifier",
    "ModuleDeclaration",
    "ModuleDirective",
    "ModuleExportsDirective",
    "ModuleOpensDirective",
    "ModuleProvidesDirective",
    "ModuleRequiresDirective",
    "ModuleUsesDirective",
    "NameExpr",
    "Name",
    "Node",
    "NormalAnnotationExpr",
    "NullLiteralExpr",
    "ObjectCreationExpr",
    "PackageDeclaration",
    "Parameter",
    "PatternExpr",
    "PrimitiveType",
    "ReceiverParameter",
    "RecordDeclaration",
    "RecordPatternExpr",
    "ReferenceType",
    "ReturnStmt",
    "SimpleName",
    "SingleMemberAnnotationExpr",
    "Statement",
    "StringLiteralExpr",
    "SuperExpr",
    "SwitchEntry",
    "SwitchExpr",
    "SwitchStmt",
    "SynchronizedStmt",
    "TextBlockLiteralExpr",
    "ThisExpr",
    "ThrowStmt",
    "TryStmt",
    "TypeDeclaration",
    "TypeExpr",
    "Type",
    "TypeParameter",
    "TypePatternExpr",
    "UnaryExpr",
    "UnionType",
    "UnknownType",
    "UnparsableStmt",
    "VarType",
    "VariableDeclarationExpr",
    "VariableDeclarator",
    "VoidType",
    "WhileStmt",
    "WildcardType",
    "YieldStmt"
  );

  private final pGenU parent;
  private final Variable expandedVar;
  private final Substitution subst;
  private final int Gn; // Size of the anti substitions sofar
  private final int openCount; // Num of vars still expandable
  // private final Map<Variable, Integer> Hns;
  // private final int Hn; // Heuristic function

  private BitSet seen;
  private ArrayDeque<Variable> openVars;

  private pGenU(
    pGenU parent,
    Variable expandedVar,
    Substitution subst,
    int Gn,
    int openCount
    // Map<Variable, Integer> Hns,
    // int Hn
  ) {
    this.parent = parent;
    this.expandedVar = expandedVar;
    this.subst = subst;
    this.Gn = Gn;
    this.openCount = openCount;
    // Maybe these savings can be put outside of this class
    // this.Hns = Hns;
    // this.Hn = Hn;
  }

  public static pGenU empty(Variable root, boolean expandable) {
    pGenU g;

    if (expandable) {
      g = new pGenU(null, root, null, 0, 1);
    } else {
      g = new pGenU(null, root, null, root.cost(), 0);
    }

    g.seen = new BitSet();
    g.seen.set(root.id());
    g.openVars = new ArrayDeque<>();

    if (expandable) {
      g.openVars.add(root);
    }

    return g;
  }

  public boolean isDone() {
    return openCount == 0;
  }

  // Cost of current pGen
  public int Fn() {
    // return Gn - Hn;
    return Gn;
  }

  public int Gn() {
    return Gn;
  }

  //
  //   public int Hn() {
  //     return Hn;
  //   }

  public Variable peekOpen() {
    updateState();

    return openVars.peekFirst();
  }

  public pGenU addAlt(Variable v, Substitution alt) {
    updateState();

    int nGn = Gn - cost(alt.expandable()) + cost(alt.vars());
    int nOpenCount =
      openCount - 1 + openCount(alt.expandable());

    return new pGenU(this, v, alt, nGn, nOpenCount);
  }

  private int cost(Iterable<Variable> variables) {
    int cost = 0;

    for (Variable x : variables) {
      if (!seen.get(x.id())) {
        cost += x.cost();
      }
    }

    return cost;
  }

  private int openCount(Iterable<Variable> variables) {
    int count = 0;

    for (Variable x : variables) {
      if (!seen.get(x.id())) {
        count++;
      }
    }

    return count;
  }

  private void updateState() {
    if (seen != null) {
      return;
    }

    seen = (BitSet) parent.seen.clone();
    openVars = parent.openVars.clone();
    openVars.pollFirst();

    for (Variable x : subst.expandable()) {
      if (!seen.get(x.id())) {
        openVars.addLast(x);
      }
    }

    for (Variable x : subst.vars()) {
      seen.set(x.id());
    }
  }

  public Set<Variable> vars() {
    Set<Variable> vars = new LinkedHashSet<>();
    Set<Variable> done = new LinkedHashSet<>();
    pGenU g = this;

    // e.g. X0 -> [X1, X2], X1 -> [a, X3]
    // vars = [X1, X2, X3, X0], done = [X0, X1]
    while (g.parent != null) {
      vars.addAll(g.subst.vars());
      done.add(g.expandedVar);
      g = g.parent;
    }

    // [X2, X3] the unexpandable vars
    vars.add(g.expandedVar);
    vars.removeAll(done);

    return vars;
  }

  public Term toTerm() {
    Map<Variable, List<Term>> choices = new HashMap<>();
    pGenU root = this;

    // Reconstruct the [X -> a, b, c]
    while (root.parent != null) {
      choices.put(root.expandedVar, root.subst.terms());
      root = root.parent;
    }

    return build(root.expandedVar, choices).getFirst();
  }

  private static List<Term> build(
    Term term,
    Map<Variable, List<Term>> choices
  ) {
    // Variable
    if (term instanceof Variable v) {
      return build(v, choices);
    }

    // Term is a leaf X or has multiple children if(a, b, c)
    // or a non variable 1 child
    if (
      term.args().length != 1 ||
      !(term.args()[0] instanceof Variable)
    ) {
      return List.of(term);
    }

    // Term looks like f(X1)
    Term[] args = build(term.args()[0], choices).toArray(
      Term[]::new
    );

    return List.of(new Term(term.top(), args));
  }

  private static List<Term> build(
    Variable v,
    Map<Variable, List<Term>> choices
  ) {
    // e.g. X1 not in choices then return
    List<Term> alternative = choices.get(v);
    if (alternative == null) {
      return List.of(v);
    }

    // e.g. X1 -> [a, X2], X2 -> [b] return [a, b]
    List<Term> result = new ArrayList<>();
    for (Term t : alternative) {
      result.addAll(build(t, choices));
    }
    return result;
  }

  public Map<String, Integer> getDifferenceTypes() {
    Map<String, Integer> types = new HashMap<>();

    for (Variable v : vars()) {
      if (v.pair() != null) {
        collectTypes(v.pair().left(), types);
        collectTypes(v.pair().right(), types);
      }
    }

    return types;
  }

  private static void collectTypes(
    Term[] terms,
    Map<String, Integer> types
  ) {
    for (Term term : terms) {
      if (ADT_TYPES.contains(term.top())) {
        types.merge(term.top(), 1, Integer::sum);
      }
      collectTypes(term.args(), types);
    }
  }

  @Override
  public String toString() {
    return "pGenU(Fn = %d, vars = %s)".formatted(Fn(), vars());
  }
}
