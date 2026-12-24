package com.thesis.antiunification;

import com.thesis.antiunification.term.AUPT;
import com.thesis.antiunification.term.Term;
import com.thesis.antiunification.term.TermPair;
import com.thesis.antiunification.term.Variable;
import com.thesis.antiunification.term.pGen;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

// Always add a AUP to the store.
// Don't add AUPs that are already solved before.
// Don't add AUPs that can not be decomposed further.
public final class au1Ranked {

  private final boolean hashCons;
  private final Deque<AUPT> worklist = new ArrayDeque<>();
  private final Store1R store = new Store1R();
  private final Map<Variable, Term> subst =
    new LinkedHashMap<>();
  private Variable X0;

  public au1Ranked(boolean hashCons) {
    this.hashCons = hashCons;
  }

  public void antiunify(Term left, Term right) {
    resetState();
    X0 = store.put(new TermPair(left, right, hashCons));
    worklist.add(new AUPT(X0, left, right, hashCons));

    while (!worklist.isEmpty()) {
      AUPT aup = worklist.poll();

      TermPair termPair = aup.pair();
      Term t1 = termPair.left();
      Term t2 = termPair.right();

      if (
        t1.top().equals(t2.top()) &&
        t1.args().length == t2.args().length
      ) {
        decompose(aup, t1, t2);
      }
    }
  }

  /***************************************************************
   * RULES
   **************************************************************/

  private void decompose(AUPT aup, Term left, Term right) {
    Term[] leftArgs = left.args();
    Term[] rightArgs = right.args();
    // int minLength = Math.min(leftArgs.length, rightArgs.length);
    Term[] arguments = new Term[leftArgs.length];

    for (int i = 0; i < leftArgs.length; i++) {
      Term lArg = leftArgs[i];
      Term rArg = rightArgs[i];

      if (lArg.equals(rArg)) {
        arguments[i] = lArg;
        continue;
      }

      TermPair pair = new TermPair(lArg, rArg, hashCons);

      Variable newVar = store.get(pair);

      if (newVar != null) {
        arguments[i] = newVar;
      } else {
        newVar = store.put(pair);

        if (!lArg.top().equals(rArg.top())) {
          arguments[i] = newVar;
        } else if (lArg.args().length > 0) {
          arguments[i] = newVar;
          worklist.add(new AUPT(newVar, pair));
        } else {
          arguments[i] = new Term(lArg.top());
        }
      }
    }

    subst.put(aup.variable(), new Term(left.top(), arguments));
  }

  /***************************************************************
   * CREATE GENERALIZATION
   **************************************************************/

  public pGen getPGen(Term t1, Term t2) {
    antiunify(t1, t2);

    Term root = subst.get(X0);
    if (root == null) {
      return pGen.empty(X0);
    }

    Set<Variable> vars = new HashSet<>();
    Deque<Term> worklist = new ArrayDeque<>();
    worklist.push(subst.get(X0));

    while (!worklist.isEmpty()) {
      Term t = worklist.pop();

      if (t instanceof Variable v) {
        Term s = subst.get(v);
        if (s == null) {
          vars.add(v);
        } else {
          worklist.push(s);
        }
      } else {
        for (Term arg : t.args()) {
          worklist.push(arg);
        }
      }
    }

    return pGen.of(vars);
  }

  /***************************************************************
   * HELPERS
   **************************************************************/

  private void resetState() {
    worklist.clear();
    store.clear();
    subst.clear();
  }

  public void printSubst() {
    System.out.println("\n SUBST");

    var entries = new ArrayList<>(subst.entrySet());
    entries.sort(
      Map.Entry.comparingByKey(
        Comparator.comparingInt(Variable::id)
      )
    );

    for (var entry : entries) {
      Variable var = entry.getKey();
      Term term = entry.getValue();

      System.out.println(var.top());
      System.out.println(" -> " + term);
    }
  }

  public void printStore() {
    store.print();
  }
}
