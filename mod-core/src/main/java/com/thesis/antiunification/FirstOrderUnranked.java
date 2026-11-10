package com.thesis.antiunification;

import com.thesis._model.term.Match1;
import com.thesis._model.term.Term;
import com.thesis._model.term.*;
import com.thesis._model.term.Variable;
import com.thesis._model.term.AUP1;
import com.thesis._util.auUtils;
import com.thesis.alignment.LongestCommonSubsequence;
import com.thesis.alignment.RigidityFunction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class FirstOrderUnranked {

	private final boolean DEBUG;
	private final RigidityFunction strategy;

	private final Deque<AUP1> worklist = new ArrayDeque<>();
	private final Map<TermPair, Variable> store = new HashMap<>();
	private final Map<Variable, List<List<Term>>> subst = new LinkedHashMap<>();

	private int varCounter = 0;
	private int iterations = 0;

	public FirstOrderUnranked() {
		this(false, new LongestCommonSubsequence());
	}

	public FirstOrderUnranked(boolean debug,
			RigidityFunction strategy) {
		this.DEBUG = debug;
		this.strategy = strategy;
	}

	public void antiunify(Term left, Term right,
			int maxbranch) {
		resetState();

		Variable X0 = freshVariable();
		// worklist.add(new AUP1(X0, new TermPair(left, right)));

		// Small hardcoded optimisation for the Root(X1) by not putting X1 into
		// the
		// store can never
		// occur again.
		Variable X1 = freshVariable();
		subst.put(X0, List.of(List.of(new Term("Root", X1))));
		worklist.add(new AUP1(X1, new TermPair(left.arguments(),
				right.arguments())));

		while (!worklist.isEmpty()) {
			iterations++;
			AUP1 aup = worklist.poll();

			TermPair termPair = aup.termPair();
			Term[] hedge1 = termPair.left();
			Term[] hedge2 = termPair.right();
			Variable var = aup.variable();

			Set<List<Match1>> alignment = strategy.align(hedge1,
					hedge2, maxbranch);

			// System.out.println("hedge1: " + Arrays.toString(hedge1));
			// System.out.println("hedge2: " + Arrays.toString(hedge2));
			// System.out.println("Alignment: " + alignment);

			if (!alignment.isEmpty()) {
				decompose(var, hedge1, hedge2, alignment);
			}
		}

		if (DEBUG) {
			// System.out.print("\nIterations: " + iterations);
			// auUtils.print2(subst, store);
			// auUtils.printPGens(X0, subst, store);
		}
	}

	////
	/// Rules
	///

	private void decompose(Variable var, Term[] left,
			Term[] right, Set<List<Match1>> alignments) {
		List<List<Term>> alternatives = new ArrayList<>();

		for (List<Match1> alignment : alignments) {
			List<Term> gen = new ArrayList<>();

			int leftPointer = 0;
			int rightPointer = 0;

			for (Match1 match : alignment) {
				int i = match.pos1();
				int j = match.pos2();

				// Mismatches
				if (leftPointer != i || rightPointer != j) {
					gen.addAll(mismatch(left, right,
							leftPointer, i, rightPointer, j));
				}

				// Match
				Term[] leftArgs = left[i].arguments();
				Term[] rightArgs = right[j].arguments();

				if (leftArgs.length == 0
						&& rightArgs.length == 0) {
					gen.add(new Term(left[i].top()));
				} else {
					TermPair pair = new TermPair(leftArgs,
							rightArgs);
					Variable newVar = store.get(pair);

					if (newVar != null) {
						gen.add(new Term(left[i].top(),
								newVar));
					} else {
						newVar = freshVariable();
						store.put(pair, newVar);

						gen.add(new Term(left[i].top(),
								newVar));
						worklist.add(new AUP1(newVar, pair));
					}
				}

				leftPointer = i + 1;
				rightPointer = j + 1;
			}

			if (leftPointer != left.length
					|| rightPointer != right.length) {
				gen.addAll(mismatch(left, right, leftPointer,
						left.length, rightPointer,
						right.length));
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

	private List<Term> mismatch(Term[] hedge1, Term[] hedge2,
			int leftStart, int leftEnd, int rightStart,
			int rightEnd) {
		int lengthDiff1 = leftEnd - leftStart;
		int lenghtDiff2 = rightEnd - rightStart;

		List<Term> hedge = new ArrayList<>();

		if (lengthDiff1 == lenghtDiff2) {
			// Equal length, one variable per position
			for (int k = 0; k < lengthDiff1; k++) {
				TermPair pair = new TermPair(
						hedge1[leftStart + k],
						hedge2[rightStart + k]);
				hedge.add(getVar(pair));
			}
		} else {
			// Unequal length, one hedge variable for the whole gap
			TermPair pair = new TermPair(
					Arrays.copyOfRange(hedge1, leftStart,
							leftEnd),
					Arrays.copyOfRange(hedge2, rightStart,
							rightEnd));
			hedge.add(getVar(pair));
		}

		return hedge;
	}

	////
	/// Helpers
	///

	private Variable getVar(TermPair pair) {
		Variable var = store.get(pair);

		// Store pair if not seen before
		if (var == null) {
			var = freshVariable();
			store.put(pair, var);
		}

		return var;
	}

	private Variable freshVariable() {
		return new Variable("X" + (varCounter++));
	}

	private void resetState() {
		worklist.clear();
		store.clear();
		subst.clear();
		varCounter = 0;
		iterations = 0;
	}

	public Map<Variable, List<List<Term>>> getSubst() {
		return subst;
	}

	public Map<TermPair, Variable> getStore() {
		return store;
	}
}
