package com.thesis.antiunification.term;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record Substitution(
  List<Term> terms,
  List<Variable> vars,
  List<Variable> expandable
) {
  // List.of
  public static Substitution of(
    List<Term> terms,
    Set<Variable> expandable
  ) {
    Set<Variable> seen = new LinkedHashSet<>();
    List<Variable> expandableVars = new ArrayList<>();

    for (Term t : terms) {
      Variable v = null;

      // X1, f(X2), X1
      if (t instanceof Variable var) {
        v = var;
      } else if (
        t.args().length == 1 &&
        t.args()[0] instanceof Variable var
      ) {
        v = var;
      }

      // If not seen yet add
      if (v != null && seen.add(v) && expandable.contains(v)) {
        expandableVars.add(v);
      }
    }

    return new Substitution(
      terms,
      List.copyOf(seen),
      expandableVars
    );
  }
}
