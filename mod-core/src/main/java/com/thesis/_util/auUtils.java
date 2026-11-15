package com.thesis._util;

import com.thesis._model.term.Term;
import com.thesis._model.term.TermPair;
import com.thesis._model.term.Variable;
import com.thesis._model.term.pGen;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class auUtils {

  /*************************************************************
   * PRINT STORE AND SUBS
   ************************************************************/

  public static void print1(
    Map<Variable, Term> subst,
    Map<TermPair, Variable> store
  ) {
    System.out.println("\n SUBSTITUTIONS");
    subst.forEach((var, term) ->
      System.out.printf("     %s -> %s%n", var.top(), term)
    );

    System.out.println("\n STORE");
    store.forEach((pair, var) ->
      System.out.printf(
        "     %s -> %s vs %s%n",
        var.top(),
        Arrays.toString(pair.left()),
        Arrays.toString(pair.right())
      )
    );
  }

  public static void print2(
    Map<Variable, List<List<Term>>> subst,
    Map<TermPair, Variable> store
  ) {
    System.out.println("\n SUBSTITUTIONS");
    subst.forEach((var, terms) ->
      System.out.printf("     %s -> %s%n", var.top(), terms)
    );

    System.out.println("\n STORE");
    store.forEach((pair, var) ->
      System.out.printf(
        "     %s -> %s%n",
        var.top(),
        pair.summarize()
      )
    );

    List<pGen> gens = pGens(subst);
    pGen best = pickBest(gens, store);
    System.out.println("\n BEST GENERALIZATION");
    System.out.printf(
      "     %s differences: %d%n",
      best,
      best.metrics(store).differences()
    );
  }

  public static void printPGens(
    Variable X0,
    Map<Variable, List<List<Term>>> subs,
    Map<TermPair, Variable> store
  ) {
    List<pGen> gens = processTerm(X0, subs);
    System.out.println("\npGens (" + gens.size() + "):");

    for (int i = 0; i < gens.size(); i++) {
      pGen gen = gens.get(i);
      System.out.println(gen);
      System.out.println(gen.metrics(store));
    }
  }

  ////
  /// Preserved sizes Ranked
  ///

  // Term should be the starting variable X0
  public static int pSize1(
    Term term,
    Map<Variable, Term> substitutions
  ) {
    return pSize1(term, substitutions, new HashSet<>());
  }

  public static int pSize1(
    Term term,
    Map<Variable, Term> substitutions,
    Set<Variable> variables
  ) {
    Term tree = substitutions.get(term);

    if (tree != null) {
      return pSize1(tree, substitutions, variables);
    }

    if (term instanceof Variable variable) {
      if (variables.add(variable)) {
        return 1;
      }

      return 0;
    }

    int size = 1;

    for (Term arg : term.args()) {
      size += pSize1(arg, substitutions, variables);
    }

    return size;
  }

  ////
  /// Preserved sizes Unranked
  ///

  public static List<pGen> pGens(
    Map<Variable, List<List<Term>>> subs
  ) {
    List<pGen> pGens = new ArrayList<>();
    Variable X0 = new Variable("X0");

    for (pGen gen : processTerm(X0, subs)) {
      pGens.add(gen);
    }

    return pGens;
  }

  public static pGen pickBest(
    List<pGen> gens,
    Map<TermPair, Variable> store
  ) {
    pGen best = gens.get(0);
    int bestSize = best.metrics(store).differences();

    for (int i = 1; i < gens.size(); i++) {
      pGen g = gens.get(i);
      int currentSize = g.metrics(store).differences();

      if (currentSize < bestSize) {
        best = g;
        bestSize = currentSize;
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
    Map<Variable, List<List<Term>>> subs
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
        result.addAll(processHedge(alt, subs));
      }

      return result;

      // Process Term
    } else {
      return processHedge(term.args(), subs);
    }
  }

  private static List<pGen> processHedge(
    List<Term> terms,
    Map<Variable, List<List<Term>>> subs
  ) {
    List<pGen> acc = List.of(pGen.EMPTY);

    for (Term t : terms) {
      acc = product(acc, processTerm(t, subs));
    }

    return acc;
  }

  private static List<pGen> processHedge(
    Term[] terms,
    Map<Variable, List<List<Term>>> subs
  ) {
    List<pGen> acc = List.of(pGen.EMPTY);

    for (Term t : terms) {
      acc = product(acc, processTerm(t, subs));
    }

    return acc;
  }

  private static List<pGen> product(
    List<pGen> left,
    List<pGen> right
  ) {
    long full = (long) left.size() * right.size();
    int max = 100000;
    List<pGen> result = new ArrayList<>(
      (int) Math.min(full, max)
    );

    outer:
    for (pGen a : left) {
      for (pGen b : right) {
        if (result.size() >= max) {
          System.out.println(
            "[W] cap:" + full + ""
          );
          break outer;
        }
        result.add(a.combine(b));
      }
    }

    return result;
  }
}
