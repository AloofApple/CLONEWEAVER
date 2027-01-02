package com.thesis.antiunification;

import com.thesis.antiunification.alignment.*;
import com.thesis.antiunification.term.AUPH;
import com.thesis.antiunification.term.HedgePair;
import com.thesis.antiunification.term.Match;
import com.thesis.antiunification.term.Substitution;
import com.thesis.antiunification.term.Term;
import com.thesis.antiunification.term.Variable;
import com.thesis.antiunification.term.pGenU;
import com.thesis.enums.eBEAMMODE;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class au1Unranked {

  private final boolean DEBUG;
  private final eBEAMMODE beamMode;
  private Random random = new Random(4L);
  private final boolean hashCons;
  private final alI strategy;
  private final Deque<AUPH> worklist = new ArrayDeque<>();
  private final Store1U store = new Store1U();
  private final Map<Variable, List<List<Term>>> subst =
    new LinkedHashMap<>();
  private final Map<Variable, Integer> Hns = new HashMap<>();
  private Variable X0;

  public au1Unranked() {
    this(true, new alSTM(), eBEAMMODE.BEST, false);
  }

  public au1Unranked(boolean hashCons, alI strategy) {
    this(hashCons, strategy, eBEAMMODE.BEST, false);
  }

  public au1Unranked(
    boolean hashCons,
    alI strategy,
    eBEAMMODE beamMode
  ) {
    this(hashCons, strategy, beamMode, false);
  }

  public au1Unranked(
    boolean hashCons,
    alI strategy,
    eBEAMMODE beamMode,
    boolean debug
  ) {
    this.hashCons = hashCons;
    this.strategy = strategy;
    this.beamMode = beamMode;
    this.DEBUG = debug;
  }

  public void antiunify(Term left, Term right, int maxbranch) {
    resetState();
    Term[] leftH = new Term[] { left };
    Term[] rightH = new Term[] { right };
    X0 = store.getOrCreate(new HedgePair(leftH, rightH));
    worklist.add(new AUPH(X0, leftH, rightH, hashCons));

    while (!worklist.isEmpty()) {
      AUPH aup = worklist.poll();

      HedgePair termPair = aup.pair();
      Term[] hedge1 = termPair.left();
      Term[] hedge2 = termPair.right();
      Variable var = aup.variable();

      List<List<Match>> alignment = strategy.align(
        hedge1,
        hedge2,
        maxbranch
      );

      if (!alignment.isEmpty()) {
        decompose(var, hedge1, hedge2, alignment);
      }
    }

    if (DEBUG) {
      printStore();
      printSubst();
    }
  }

  /***************************************************************
   * RULES
   **************************************************************/

  private void decompose(
    Variable var,
    Term[] left,
    Term[] right,
    List<List<Match>> alignments
  ) {
    List<List<Term>> alternatives = new ArrayList<>();

    for (List<Match> alignment : alignments) {
      // X1 -> [X1, f(X2), X3, g(X4)] f g matches...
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

        if (left[i].equals(right[j])) {
          gen.add(left[i]);
          lPtr = i + 1;
          rPtr = j + 1;
          continue;
        }

        // Match
        Term[] lArgs = left[i].args();
        Term[] rArgs = right[j].args();

        HedgePair pair = new HedgePair(lArgs, rArgs, hashCons);
        Variable newVar = store.get(pair);

        if (newVar == null) {
          newVar = store.getOrCreate(pair);
          if (lArgs.length > 0 && rArgs.length > 0) {
            worklist.add(new AUPH(newVar, pair));
          }
        }
        gen.add(new Term(left[i].top(), newVar));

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

  // ISSUE Suppose the store contains X1 -> (f(A)) , (f(C))
  // and a new mismatch occurs X2 -> (f(A), f(B)), (f(D), f(C))
  // then X1 is subsumed in X2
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

  public Term getGen(Term left, Term right, int max, int k) {
    return getPGen(left, right, max, k).toTerm();
  }

  //TODO do it the other way around... adding vars...
  public pGenU getPGen(Term left, Term right, int max, int k) {
    antiunify(left, right, max);

    Map<Variable, List<Substitution>> substA = new HashMap<>();
    Set<Variable> toDoVars = subst.keySet();

    // wrap each alternative into an substition
    subst.forEach((v, alts) -> {
      List<Substitution> subs = new ArrayList<>(alts.size());

      for (List<Term> terms : alts) {
        subs.add(Substitution.of(terms, toDoVars));
      }

      substA.put(v, subs);
      Hns.put(v, Fn(v, subs));
    });

    // pGenU root = pGenU.empty(X0, substA.containsKey(X0), Hns);
    pGenU root = pGenU.empty(X0, substA.containsKey(X0));

    if (root.isDone()) return root;

    List<pGenU> beam = List.of(root);
    pGenU best = null;
    int iteration = 0;

    while (!beam.isEmpty()) {
      if (DEBUG) {
        System.out.println("\nIteration " + iteration++);
      }

      List<pGenU> choices = new ArrayList<>();

      for (pGenU gen : beam) {
        Variable v = gen.peekOpen();

        if (DEBUG) {
          System.out.println("Expand " + v + " from " + gen);
          System.out.println("CANDIDATES");
        }

        for (Substitution alt : substA.get(v)) {
          pGenU g = gen.addAlt(v, alt);

          if (!g.isDone()) {
            if (DEBUG) {
              System.out.println(" -> " + g);
            }
            choices.add(g);
          } else {
            if (best == null || g.Gn() < best.Gn()) {
              best = g;
            }
            if (DEBUG) {
              System.out.println("  -> " + g + " [Completed] ");
            }
          }
        }
      }

      beam = pickBeam(choices, k);

      if (DEBUG) {
        System.out.println("BEAM:");
        for (pGenU g : beam) {
          System.out.println(" -> " + g);
        }
      }
    }

    if (DEBUG) {
      System.out.println("\nFINAL");
      System.out.println(best);
    }

    return best;
  }

  // Instead of remaining cost, estimated savings of expanding
  private int Fn(Variable v, List<Substitution> alts) {
    //     int cheapest = Integer.MAX_VALUE;
    //
    //     for (Substitution alt : alts) {
    //       int cost = 0;
    //       for (Variable x : alt.vars()) {
    //         cost += x.cost();
    //       }
    //       cheapest = Math.min(cheapest, cost);
    //     }

    int cost = 0;

    for (Variable x : alts.getFirst().vars()) {
      cost += x.cost(); // The size of the unexpandable vars
    }

    // X1 -> [a, X2]
    // X2 -> [b, X3] (X3 cost: 4)
    // X1 cost: 5 - X2 cost: 4 = 1
    return v.cost() - cost;
  }

  private List<pGenU> pickBeam(List<pGenU> candidates, int k) {
    if (candidates.size() <= k) {
      return candidates;
    }

    return switch (beamMode) {
      case RANDOM -> {
        Collections.shuffle(candidates, random);
        yield candidates.subList(0, k);
      }
      default -> pickBest(candidates, k);
    };
  }

  private List<pGenU> pickBest(List<pGenU> candidates, int k) {
    // candidates.sort(Comparator.comparingInt(pGenU::Fn));
    candidates.sort(Comparator.comparingInt(pGenU::Gn));
    return candidates.subList(0, k);
  }

  /***************************************************************
   * HELPERS
   **************************************************************/

  private void resetState() {
    worklist.clear();
    store.clear();
    subst.clear();
    Hns.clear();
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
