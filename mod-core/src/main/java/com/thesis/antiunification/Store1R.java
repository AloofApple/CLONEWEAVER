package com.thesis.antiunification;

import com.thesis.antiunification._models.TermPair;
import com.thesis.antiunification._models.Variable;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.Comparator;

public final class Store1R {

  private final Map<TermPair, Variable> store = new HashMap<>();
  private int varCounter = 0;

  public Variable get(TermPair pair) {
    return store.get(pair);
  }

  public Variable put(TermPair pair) {
    Variable v = new Variable(varCounter++, pair.size());
    store.put(pair, v);
    return v;
  }

  public Variable freshVariable() {
    return new Variable(varCounter++);
  }

  public void clear() {
    store.clear();
    varCounter = 0;
  }

  public Map<TermPair, Variable> getStore() {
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

    for (Map.Entry<TermPair, Variable> entry : entries) {
      TermPair pair = entry.getKey();
      Variable var = entry.getValue();

      //TODO: print if children are not equal
      if (pair.left().top().equals(pair.right().top())) {
        continue;
      }

      System.out.println(var.top());
      System.out.println(
        " [L] " + pair.left().summarize() + "\n" +
        " [R] " + pair.right().summarize()
      );
    }
  }
}
