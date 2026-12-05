package com.thesis.antiunification.term;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record pGen(Set<Variable> vars, Set<Variable> todoVars) {
  public pGen(Set<Variable> vars) {
    this(vars, Set.of());
  }

  public static pGen empty(Variable root) {
    return new pGen(Set.of(), Set.of(root));
  }

  public boolean isDone() {
    return todoVars.isEmpty();
  }

  public pGen addAlt(
    Variable expanded,
    List<Term> alternative
  ) {
    Set<Variable> newVars = new LinkedHashSet<>(vars);
    Set<Variable> newTodo = new LinkedHashSet<>(todoVars);

    newTodo.remove(expanded);

    for (Term t : alternative) {
      collect(t, newVars, newTodo);
    }

    return new pGen(newVars, newTodo);
  }

  private static void collect(
    Term t,
    Set<Variable> vars,
    Set<Variable> todoVars
  ) {
    if (t instanceof Variable v) {
      if (!vars.contains(v)) {
        todoVars.add(v);
      }
      return;
    }

    for (Term arg : t.args()) {
      collect(arg, vars, todoVars);
    }
  }

  public pGen addVariable(Variable v) {
    Set<Variable> newVars = new LinkedHashSet<>(vars);
    newVars.add(v);

    Set<Variable> newTodo = new LinkedHashSet<>(todoVars);
    newTodo.remove(v);

    return new pGen(newVars, newTodo);
  }

  public int differences() {
    int sum = 0;
    for (Variable v : vars) sum += v.cost();
    for (Variable v : todoVars) {
      if (!vars.contains(v)) sum += v.cost();
    }
    return sum;
  }

  @Override
  public String toString() {
    return "pGen(cost = %d, vars = %s, todoVars = %s)".formatted(
      differences(),
      vars,
      todoVars
    );
  }
}
