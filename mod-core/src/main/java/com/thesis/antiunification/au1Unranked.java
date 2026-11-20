package com.thesis.antiunification;

import com.thesis.antiunification._models.AUPH;
import com.thesis.antiunification._models.HedgePair;
import com.thesis.antiunification._models.Match;
import com.thesis.antiunification._models.Term;
import com.thesis.antiunification._models.Variable;
import com.thesis.antiunification._models.pGen;
import com.thesis.antiunification.alignment.alI;
import com.thesis.antiunification.alignment.alLCSQ;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Comparator;

public final class au1Unranked {

  private final boolean hashCons;
  private final alI strategy;
  private final Deque<AUPH> worklist = new ArrayDeque<>();
  private final Store1U store = new Store1U();
  private final Map<Variable, List<List<Term>>> subst =
    new LinkedHashMap<>();
  private Variable X0;

  public au1Unranked() {
    this(true, new alLCSQ());
  }

  public au1Unranked(boolean hashCons, alI strategy) {
    this.hashCons = hashCons;
    this.strategy = strategy;
  }

  public void antiunify(Term left, Term right, int maxbranch) {
    resetState();
    X0 = store.freshVariable();
    Variable X1 = store.freshVariable();
    subst.put(X0, List.of(List.of(new Term("Root", X1))));
    worklist.add(
      new AUPH(X1, left.args(), right.args(), hashCons)
    );

    while (!worklist.isEmpty()) {
      AUPH aup = worklist.poll();

      HedgePair termPair = aup.pair();
      Term[] hedge1 = termPair.left();
      Term[] hedge2 = termPair.right();
      Variable var = aup.variable();

      Set<List<Match>> alignment = strategy.align(
        hedge1,
        hedge2,
        maxbranch
      );

      if (!alignment.isEmpty()) {
        decompose(var, hedge1, hedge2, alignment);
      }
    }
  }

  /***************************************************************
   * RULES
   **************************************************************/

  private void decompose(
    Variable var,
    Term[] left,
    Term[] right,
    Set<List<Match>> alignments
  ) {
    List<List<Term>> alternatives = new ArrayList<>();

    for (List<Match> alignment : alignments) {
      List<Term> gen = new ArrayList<>();

      int lPtr = 0;
      int rPtr = 0;

      for (Match match : alignment) {
        int i = match.pos1();
        int j = match.pos2();

        // Mismatches
        if (lPtr != i || rPtr != j) {
          gen.addAll(mismatch(left, right, lPtr, i, rPtr, j));
        }

        // Match
        Term[] lArgs = left[i].args();
        Term[] rArgs = right[j].args();

        if (lArgs.length == 0 && rArgs.length == 0) {
          gen.add(new Term(left[i].top()));
        } else {
          HedgePair pair = new HedgePair(lArgs, rArgs, hashCons);
          Variable newVar = store.get(pair);

          if (newVar != null) {
            gen.add(new Term(left[i].top(), newVar));
          } else {
            newVar = store.getOrCreate(pair);
            gen.add(new Term(left[i].top(), newVar));
            worklist.add(new AUPH(newVar, pair));
          }
        }

        lPtr = i + 1;
        rPtr = j + 1;
      }

      if (lPtr != left.length || rPtr != right.length) {
        gen.addAll(
          mismatch(
            left,
            right,
            lPtr,
            left.length,
            rPtr,
            right.length
          )
        );
      }

      if (!gen.contains(var)) {
        alternatives.add(gen);
      }
    }

    if (!alternatives.isEmpty()) {
      subst.put(var, alternatives);
    } else {
      subst.remove(var);
    }
  }

  private List<Term> mismatch(
    Term[] hedge1,
    Term[] hedge2,
    int leftStart,
    int leftEnd,
    int rightStart,
    int rightEnd
  ) {
    int lengthDiff1 = leftEnd - leftStart;
    int lenghtDiff2 = rightEnd - rightStart;

    List<Term> hedge = new ArrayList<>();

    if (lengthDiff1 == lenghtDiff2) {
      // Equal length, one variable per position
      for (int k = 0; k < lengthDiff1; k++) {
        HedgePair pair = new HedgePair(
          new Term[] { hedge1[leftStart + k] },
          new Term[] { hedge2[rightStart + k] },
          hashCons
        );
        hedge.add(store.getOrCreate(pair));
      }
    } else {
      // Unequal length, one hedge variable for the whole gap
      HedgePair pair = new HedgePair(
        Arrays.copyOfRange(hedge1, leftStart, leftEnd),
        Arrays.copyOfRange(hedge2, rightStart, rightEnd),
        hashCons
      );
      hedge.add(store.getOrCreate(pair));
    }

    return hedge;
  }

  /***************************************************************
   * CREATE GENERALIZATION
   **************************************************************/

  public static List<pGen> createGens(
    Map<Variable, List<List<Term>>> subs
  ) {
    return createGens(subs, Integer.MAX_VALUE);
  }

  public static List<pGen> createGens(
    Map<Variable, List<List<Term>>> subs,
    int max
  ) {
    List<pGen> pGens = new ArrayList<>();
    Variable X0 = new Variable(0);

    for (pGen gen : processTerm(X0, subs, max)) {
      pGens.add(gen);
    }

    return pGens;
  }

  public static pGen pickBest(List<pGen> gens) {
    pGen best = null;
    int bestDiff = Integer.MAX_VALUE;

    for (pGen g : gens) {
      int diff = g.differences();

      if (diff < bestDiff) {
        best = g;
        bestDiff = diff;
      }
    }

    return best;
  }

  // X0 -> [[Root(X1)]] <-- Start here
  // X1 -> [[Modifier:public, SimpleName:add, VoidType:void, BlockStmt(X3)]]
  // X3 -> [[X4, ExpressionStmt(X5)], [X6, ExpressionStmt(X7), X8],
  // [ExpressionStmt(X9), X10]]
  private static List<pGen> processTerm(
    Term term,
    Map<Variable, List<List<Term>>> subs,
    int max
  ) {
    // Process Variable
    if (term instanceof Variable v) {
      List<List<Term>> alternatives = subs.get(v);

      if (alternatives == null) {
        return List.of(pGen.placeholder(v)); // unsubstituted =
        // placeholder
      }

      List<pGen> result = new ArrayList<>();

      for (List<Term> alt : alternatives) {
        result.addAll(processHedge(alt, subs, max));
      }

      return result;

      // Process Term
    } else {
      return processHedge(term.args(), subs, max);
    }
  }

  private static List<pGen> processHedge(
    List<Term> terms,
    Map<Variable, List<List<Term>>> subs,
    int max
  ) {
    List<pGen> gens = List.of(pGen.EMPTY);

    for (Term t : terms) {
      gens = product(gens, processTerm(t, subs, max), max);
    }

    return gens;
  }

  private static List<pGen> processHedge(
    Term[] terms,
    Map<Variable, List<List<Term>>> subs,
    int max
  ) {
    List<pGen> gens = List.of(pGen.EMPTY);

    for (Term t : terms) {
      gens = product(gens, processTerm(t, subs, max), max);
    }

    return gens;
  }

  private static List<pGen> product(
    List<pGen> left,
    List<pGen> right,
    int max
  ) {
    long full = (long) left.size() * right.size();
    List<pGen> result = new ArrayList<>(
      (int) Math.min(full, max)
    );

    outer: for (pGen a : left) {
      for (pGen b : right) {
        if (result.size() >= max) {
          System.out.println("Too much combinations" + full);
          break outer;
        }
        pGen combined = a.combine(b);
        result.add(combined);
      }
    }

    return result;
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
      List<List<Term>> alternatives = entry.getValue();

      System.out.println(var.top());
      for (List<Term> alt : alternatives) {
        System.out.println(" -> " + alt);
      }
    }
  }

  public void printStore() {
    store.print();
  }
}
