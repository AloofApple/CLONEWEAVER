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

  private final pGenU parent;
  private final Variable expandedVar;
  private final Substitution subst;
  private final int Gn; // Size of the anti substitions sofar
  private final int openCount; // Num of vars still expandable
  private final Map<Variable, Integer> Hns;
  private final int Hn; // Heuristic function

  private BitSet seen;
  private ArrayDeque<Variable> openVars;

  private pGenU(
    pGenU parent,
    Variable expandedVar,
    Substitution subst,
    int Gn,
    int openCount,
    Map<Variable, Integer> Hns,
    int Hn
  ) {
    this.parent = parent;
    this.expandedVar = expandedVar;
    this.subst = subst;
    this.Gn = Gn;
    this.openCount = openCount;
    // Maybe these savings can be put outside of this class
    this.Hns = Hns;
    this.Hn = Hn;
  }

  public static pGenU empty(
    Variable root,
    boolean expandable,
    Map<Variable, Integer> savings
  ) {
    pGenU g = new pGenU(
      null,
      root,
      null,
      root.cost(),
      expandable ? 1 : 0,
      savings,
      expandable ? savings.getOrDefault(root, 0) : 0
    );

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
    return Gn - Hn;
  }

  public int Gn() {
    return Gn;
  }

  public int Hn() {
    return Hn;
  }

  public Variable peekOpen() {
    updateState();

    return openVars.peekFirst();
  }

  public pGenU addAlt(Variable v, Substitution alt) {
    updateState();

    // Expanding v so remove its cost and estimated savings
    int newCost = Gn - v.cost();
    int newOpenCount = openCount - 1;
    int newHn = Hn - Hns.getOrDefault(v, 0);

    for (Variable x : alt.vars()) {
      if (!seen.get(x.id())) {
        newCost += x.cost();
      }
    }

    for (Variable x : alt.expandable()) {
      if (!seen.get(x.id())) {
        newOpenCount++;
        newHn += Hns.getOrDefault(x, 0);
      }
    }

    // (seen = null, openVars = null)
    return new pGenU(
      this,
      v,
      alt,
      newCost,
      newOpenCount,
      Hns,
      newHn
    );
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
      types.merge(term.top(), 1, Integer::sum);
      collectTypes(term.args(), types);
    }
  }

  @Override
  public String toString() {
    return "pGenU(Fn = %d, Gn = %d, Hn = %d, vars = %s)".formatted(
      Fn(),
      Gn,
      Hn,
      vars()
    );
  }
}
