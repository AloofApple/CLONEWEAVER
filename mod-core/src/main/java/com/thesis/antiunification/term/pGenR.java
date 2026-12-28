package com.thesis.antiunification.term;

import java.util.Map;

public record pGenR(
  Variable root,
  int cost,
  Map<Variable, Term> subst
) {
  public Term toTerm() {
    return build(root);
  }

  // X0 -> f(X1), f(X2)
  // X1 -> a
  // X2 -> b
  private Term build(Variable v) {
    // Return v if can't be expanded
    Term t = subst.get(v);
    if (t == null) return v;

    Term[] args = new Term[t.args().length];

    for (int i = 0; i < args.length; i++) {
      Term arg = t.args()[i];

      if (arg instanceof Variable) {
        args[i] = build((Variable) arg);
      } else {
        args[i] = arg;
      }
    }

    return new Term(t.top(), args);
  }
}
