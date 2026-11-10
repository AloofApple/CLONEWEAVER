package com.thesis.antiunification;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.thesis._model.term.AUP1;
import com.thesis._model.term.Term;
import com.thesis._model.term.TermPair;
import com.thesis._model.term.Variable;
import com.thesis._util.auUtils;

public final class FirstOrderRanked {

	// Always add a AUP to the store.
	// Don't add AUPs that are already solved before.
	// Don't add AUPs that can not be decomposed further.

	private final boolean DEBUG;

	private final Deque<AUP1> worklist = new ArrayDeque<>();
	private final Map<TermPair, Variable> store = new HashMap<>();
	private final Map<Variable, Term> subst = new LinkedHashMap<>();

	private int varCounter = 0;
	private int iterations = 0;

	public FirstOrderRanked() {
		this(false);
	}

	public FirstOrderRanked(boolean debug) {
		this.DEBUG = debug;
	}

	public void antiunify(Term left, Term right) {
		resetState();

		Variable X0 = freshVariable();
		worklist.add(new AUP1(X0, left, right));

		while (!worklist.isEmpty()) {
			iterations++;
			AUP1 aup = worklist.poll();

			TermPair termPair = aup.termPair();
			Term t1 = termPair.left()[0];
			Term t2 = termPair.right()[0];

			if (t1.top().equals(t2.top())
					&& t1.arguments().length == t2
							.arguments().length) {
				decompose(aup, t1, t2);
			}
		}

		if (DEBUG) {
			System.out.print("\nIterations: " + iterations);
			System.out.print("\nPreservedsize: "
					+ auUtils.pSize1(X0, subst));
			auUtils.print1(subst, store);
		}
	}

	////
	/// Rules
	///

	private void decompose(AUP1 aup, Term left, Term right) {
		Term[] leftArgs = left.arguments();
		Term[] rightArgs = right.arguments();
		// int minLength = Math.min(leftArgs.length, rightArgs.length);
		Term[] arguments = new Term[leftArgs.length];

		for (int i = 0; i < leftArgs.length; i++) {
			Term leftChild = leftArgs[i];
			Term rightChild = rightArgs[i];
			TermPair pair = new TermPair(leftChild,
					rightChild);

			Variable newVar = store.get(pair);

			if (newVar != null) {
				arguments[i] = newVar;
				continue;
			}

			newVar = freshVariable();
			store.put(pair, newVar);

			if (!leftChild.top().equals(rightChild.top())) {
				arguments[i] = newVar;
			} else if (leftChild.arguments().length > 0) {
				arguments[i] = newVar;
				worklist.add(new AUP1(newVar, pair));
			} else {
				arguments[i] = new Term(leftChild.top());
			}
		}

		subst.put(aup.variable(),
				new Term(left.top(), arguments));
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

	public Map<Variable, Term> getSubst() {
		return subst;
	}

	public Map<TermPair, Variable> getStore() {
		return store;
	}
}
