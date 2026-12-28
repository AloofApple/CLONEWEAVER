package com.thesis.antiunification.term;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record Alternative(
  List<Term> terms,
  List<Variable> vars,
  List<Variable> open
) {
  public static Alternative of(
    List<Term> terms,
    Set<Variable> expandable
  ) {
    Set<Variable> found = new LinkedHashSet<>();
    List<Variable> expandableVars = new ArrayList<>();

    for (Term t : terms) {
      Variable v = null;

      if (t instanceof Variable var) {
        v = var;
      } else if (
        t.args().length == 1 &&
        t.args()[0] instanceof Variable var
      ) {
        v = var;
      }

      if (v != null && found.add(v) && expandable.contains(v)) {
        expandableVars.add(v);
      }
    }

    return new Alternative(
      terms,
      List.copyOf(found),
      List.copyOf(expandableVars)
    );
  }
}
