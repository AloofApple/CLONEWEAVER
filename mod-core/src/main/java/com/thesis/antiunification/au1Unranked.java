package com.thesis.antiunification;

import com.thesis.antiunification.alignment.*;
import com.thesis.antiunification.term.AUPH;
import com.thesis.antiunification.term.HedgePair;
import com.thesis.antiunification.term.Match;
import com.thesis.antiunification.term.Term;
import com.thesis.antiunification.term.Variable;
import com.thesis.antiunification.term.pGen;
import com.thesis.enums.eBEAMMODE;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class au1Unranked {

  private final boolean DEBUG;
  private final eBEAMMODE beamMode;
  private final Random random = new Random(4L);
  private final boolean hashCons;
  private final alI strategy;
  private final Deque<AUPH> worklist = new ArrayDeque<>();
  private final Store1U store = new Store1U();
  private final Map<Variable, List<List<Term>>> subst =
    new LinkedHashMap<>();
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
          HedgePair pair = new HedgePair(
            lArgs,
            rArgs,
            hashCons
          );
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
    pGen gen = getPGen(left, right, max, k);

    Term result = gen.toTerm();

    return result;
  }

  public pGen getPGen(Term left, Term right, int max, int k) {
    antiunify(left, right, max);

    List<pGen> beam = List.of(pGen.empty(X0));
    List<pGen> gens = new ArrayList<>();

    while (!beam.isEmpty()) {
      List<pGen> next = new ArrayList<>();

      for (pGen gen : beam) {
        Variable v = gen.todoVars().iterator().next();

        List<List<Term>> alts = subst.get(v);

        if (alts == null) {
          addStep(gen.addVariable(v), next, gens);
        } else {
          for (List<Term> alt : alts) {
            addStep(gen.addAlt(v, alt), next, gens);
          }
        }
      }

      // if (DEBUG) {
      //   System.out.println(
      //     "\nCandidates (%d)".formatted(beam.size())
      //   );
      //   for (pGen gen : beam) {
      //     System.out.println(" " + gen);
      //   }
      // }

      beam = pickBeam(next, k);
    }

    return pickBest(gens, 1).get(0);
  }

  private List<pGen> pickBeam(List<pGen> candidates, int k) {
    if (candidates.size() <= k) {
      return candidates;
    }

    return switch (beamMode) {
      case RANDOM -> {
        List<pGen> shuffled = new ArrayList<>(candidates);
        Collections.shuffle(shuffled, random);
        yield new ArrayList<>(shuffled.subList(0, k));
      }
      default -> pickBest(candidates, k);
    };
  }

  private List<pGen> pickBest(List<pGen> candidates, int k) {
    if (candidates.size() <= k) {
      return candidates;
    }
    candidates.sort(Comparator.comparingInt(pGen::cost));
    return new ArrayList<>(candidates.subList(0, k));
  }

  private void addStep(
    pGen g,
    List<pGen> next,
    List<pGen> gens
  ) {
    if (g.isDone()) {
      gens.add(g);
    } else {
      next.add(g);
    }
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
