package com.thesis.antiunification.term;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record pGen(
  pGen parent,
  Variable expanded,
  List<Term> alternative,
  Set<Variable> vars,
  Set<Variable> todoVars,
  List<Term> shared,
  int cost
) {
  private static pGen create(
    pGen parent,
    Variable expanded,
    List<Term> alternative,
    Set<Variable> vars,
    Set<Variable> todoVars,
    List<Term> baseShared
  ) {
    List<Term> shared = new ArrayList<>(baseShared);
    int cost = differences(vars, todoVars, shared);
    return new pGen(
      parent,
      expanded,
      alternative,
      vars,
      todoVars,
      shared,
      cost
    );
  }

  public static pGen empty(Variable root) {
    return create(
      null,
      null,
      null,
      Set.of(),
      Set.of(root),
      List.of()
    );
  }

  public static pGen of(Set<Variable> vars) {
    return create(null, null, null, vars, Set.of(), List.of());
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
    List<Term> nextShared = getShared();

    newTodo.remove(expanded);

    for (Term t : alternative) {
      collect(t, newVars, newTodo, nextShared);
    }

    return create(
      this,
      expanded,
      alternative,
      newVars,
      newTodo,
      nextShared
    );
  }

  private List<Term> getShared() {
    List<Term> list = new ArrayList<>();
    pGen cur = this;
    while (cur != null) {
      if (cur.alternative != null) {
        for (Term t : cur.alternative) {
          collectShared(t, list);
        }
      }
      cur = cur.parent;
    }
    return list;
  }

  private static void collectShared(Term t, List<Term> out) {
    if (t instanceof Variable) {
      return;
    }
    out.add(t);
    for (Term arg : t.args()) {
      collectShared(arg, out);
    }
  }

  private static void collect(
    Term t,
    Set<Variable> vars,
    Set<Variable> todoVars,
    List<Term> shared
  ) {
    if (t instanceof Variable v) {
      if (!vars.contains(v)) {
        todoVars.add(v);
      }
      return;
    }

    shared.add(t);
    for (Term arg : t.args()) {
      collect(arg, vars, todoVars, shared);
    }
  }

  public pGen addVariable(Variable v) {
    Set<Variable> newVars = new LinkedHashSet<>(vars);
    newVars.add(v);

    Set<Variable> newTodo = new LinkedHashSet<>(todoVars);
    newTodo.remove(v);

    return create(this, v, null, newVars, newTodo, getShared());
  }

  private static int differences(
    Set<Variable> vars,
    Set<Variable> todoVars,
    List<Term> shared
  ) {
    Map<Term, Term> idMap = new HashMap<>();
    Set<Term> collision = new HashSet<>();
    List<Variable> idVars = new ArrayList<>();

    for (Term t : shared) {
      if (t.top().startsWith("id#")) {
        idMap.put(t, t);
      }
    }

    int sum = 0;

    for (Variable v : vars) {
      sum += processVar(v, idMap, collision, idVars);
    }
    for (Variable v : todoVars) {
      if (!vars.contains(v)) {
        sum += processVar(v, idMap, collision, idVars);
      }
    }
// 
//     for (Variable v : idVars) {
//       Term left = v.pair().left()[0];
//       if (collision.contains(left)) {
//         sum += v.cost();
//       } else {
//         shared.add(v);
//       }
//     }

    return sum;
  }

  private static int processVar(
    Variable v,
    Map<Term, Term> idMap,
    Set<Term> collision,
    List<Variable> idVars
  ) {
//     // Substition
//     HedgePair pair = v.pair();
//     
//     if (isIdPair(pair)) {
//       Term left = pair.left()[0];
//       Term right = pair.right()[0];
// 
//       Term prev = idMap.putIfAbsent(left, right);
//       if (prev != null && !prev.equals(right)) {
//         collision.add(left);
//       }
// 
//       idVars.add(v);
//       return 0;
//     }

    return v.cost();
  }

  // private static boolean isIdPair(HedgePair pair) {
  //   Term[] left = pair.left();
  //   Term[] right = pair.right();
  //   if (left.length != 1 || right.length != 1) {
  //     return false;
  //   }
  //   return (
  //     left[0].top().startsWith("id#") &&
  //     right[0].top().startsWith("id#")
  //   );
  // }

  // Traverse the parent chain
  // X1 -> X2, X3
  // X2 -> a
  // X3 -> b
  //
  // chain X3 -> X2 -> X1
  public Term toTerm() {
    Map<Variable, List<Term>> store = new LinkedHashMap<>();

    pGen current = this;

    while (current.parent != null) {
      if (!store.containsKey(current.expanded)) {
        store.put(current.expanded, current.alternative);
      }

      current = current.parent;
    }

    return materialize(new Variable(0), store).getFirst();
  }

  private static List<Term> materialize(
    Term term,
    Map<Variable, List<Term>> choices
  ) {
    if (term instanceof Variable v) {
      List<Term> alternative = choices.get(v);
      if (alternative == null) {
        return List.of(v);
      }

      List<Term> result = new ArrayList<>();
      for (Term t : alternative) {
        result.addAll(materialize(t, choices));
      }
      return result;
    }

    List<Term> args = new ArrayList<>();
    for (Term arg : term.args()) {
      args.addAll(materialize(arg, choices));
    }
    return List.of(
      new Term(term.top(), args.toArray(Term[]::new))
    );
  }

  public Map<String, Integer> getSharedTypes() {
    Map<String, Integer> types = new LinkedHashMap<>();
    for (Term t : shared) {
      String type =
        t instanceof Variable v
          ? v.pair().left()[0].top()
          : t.top();
      types.merge(type, 1, Integer::sum);
    }
    return types;
  }

  public Map<String, Integer> getDifferenceTypes() {
    Map<String, Integer> types = new HashMap<>();

    Set<Variable> relevant = new HashSet<>(vars);
    relevant.addAll(todoVars);

    for (Variable v : relevant) {
      HedgePair pair = v.pair();
      if (pair == null) continue;

      collectTypes(pair.left(), types);
      collectTypes(pair.right(), types);
    }

    return types;
  }

  private static void collectTypes(
    Term[] terms,
    Map<String, Integer> types
  ) {
    for (Term term : terms) {
      collectTypes(term, types);
    }
  }

  private static void collectTypes(
    Term term,
    Map<String, Integer> types
  ) {
    String type = term.top().split(":", 2)[0];
    types.merge(type, 1, Integer::sum);

    for (Term arg : term.args()) {
      collectTypes(arg, types);
    }
  }

  @Override
  public String toString() {
    return "pGen(cost = %d, vars = %s, todoVars = %s)".formatted(
      cost,
      vars,
      todoVars
    );
  }
}
