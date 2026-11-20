package com.thesis._test;

import com.thesis.antiunification._models.Term;
import com.thesis.antiunification._models.HedgePair;
import com.thesis.antiunification._models.pGen;
import com.thesis.antiunification._models.Variable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/***************************************************************
 * TESTS
 **************************************************************/

public class testPgens {

  public static void main(String[] args) {
    test1();
  }

  private static void sub(
    Map<Variable, List<List<Term>>> subs,
    Variable var,
    Term[]... alternatives
  ) {
    List<List<Term>> alts = new ArrayList<>();

    for (Term[] alt : alternatives) {
      alts.add(List.of(alt));
    }

    subs.put(var, alts);
  }

  private static Term[] alt(Term... terms) {
    return terms;
  }

/***************************************************************
 * TESTCASES
 **************************************************************/

  private static void test1() {
    Map<Variable, List<List<Term>>> subs = new LinkedHashMap<>();

    Variable X0 = new Variable(0);
    Variable X1 = new Variable(1);
    Variable X2 = new Variable(2);
    Variable X3 = new Variable(3);
    Variable X4 = new Variable(4);
    Variable X5 = new Variable(5);
    Variable X6 = new Variable(6);

    sub(subs, X0,
      alt(X1, X2)
    );
    sub(subs, X1,
      alt(X3),
      alt(X4)
    );
    sub(subs, X2,
      alt(X5),
      alt(X6)
    );

    System.out.println("SUBSTITUTIONS:");
    subs.forEach((var, terms) ->
      System.out.printf("  %s -> %s%n", var.top(), terms)
    );
    System.out.println();

//     List<pGen> gens = auUtils.createGens(subs, 6);
// 
//     for (pGen gen : gens) {
//       System.out.println("  " + gen);
//     }
  }
}
