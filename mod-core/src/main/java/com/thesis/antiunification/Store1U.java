package com.thesis.antiunification;

import com.thesis.antiunification.term.HedgePair;
import com.thesis.antiunification.term.Term;
import com.thesis.antiunification.term.Variable;
import com.thesis.antiunification.term.pGen;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class Store1U {

  private final Map<HedgePair, Variable> store =
    new HashMap<>();
  private int varCounter = 0;

  public Variable get(HedgePair pair) {
    return store.get(pair);
  }

  public Variable getOrCreate(HedgePair pair) {
    return store.computeIfAbsent(pair, p ->
      new Variable(varCounter++, p.size())
    );
  }

  public Variable freshVariable() {
    return new Variable(varCounter++);
  }

  public void clear() {
    store.clear();
    varCounter = 0;
  }

  public Map<HedgePair, Variable> getStore() {
    return store;
  }

  public void print() {
    System.out.println("\n STORE");

    var entries = new ArrayList<>(store.entrySet());
    entries.sort(
      Map.Entry.comparingByValue(
        Comparator.comparingInt(Variable::id)
      )
    );

    for (Map.Entry<HedgePair, Variable> entry : entries) {
      Variable var = entry.getValue();
      HedgePair pair = entry.getKey();

      if (pair.sameTops()) {
        continue;
      }

      System.out.println(var.top());
      System.out.println(
        " [L] " +
          pair.summarizeLeft() +
          "\n" +
          " [R] " +
          pair.summarizeRight()
      );
    }
  }

  public Map<String, Integer> getTypes(pGen gen) {
    Map<String, Integer> types = new HashMap<>();

    Set<Variable> relevant = new HashSet<>(gen.vars());
    relevant.addAll(gen.todoVars());

    for (Map.Entry<
      HedgePair,
      Variable
    > entry : store.entrySet()) {
      if (!relevant.contains(entry.getValue())) {
        continue;
      }

      HedgePair pair = entry.getKey();

      collectTypes(pair.left(), types);
      collectTypes(pair.right(), types);
    }

    return types;
  }

  private void collectTypes(
    Term[] terms,
    Map<String, Integer> types
  ) {
    for (Term term : terms) {
      collectTypes(term, types);
    }
  }

  private void collectTypes(
    Term term,
    Map<String, Integer> types
  ) {
    String type = term.top().split(":", 2)[0];
    types.merge(type, 1, Integer::sum);

    for (Term arg : term.args()) {
      collectTypes(arg, types);
    }
  }
}
