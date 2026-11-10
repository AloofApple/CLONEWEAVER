package com.thesis._model.term;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public record pGen(Set<Variable> storeVars) {
	public static final pGen EMPTY = new pGen(Set.of());

	public static pGen placeholder(Variable v) {
		return new pGen(Set.of(v));
	}

	public pGen combine(pGen other) {
		Set<Variable> mergedVars = new HashSet<>(storeVars);
		mergedVars.addAll(other.storeVars);

		return new pGen(mergedVars);
	}

	@Override
	public String toString() {
		return "pGen(storeVars=" + storeVars + ")";
	}

	public pGenMetrics metrics(Map<TermPair, Variable> store) {
		int totalSize = 0;

		for (Variable v : storeVars) {
			for (Map.Entry<TermPair, Variable> entry : store
					.entrySet()) {
				if (entry.getValue().equals(v)) {
					TermPair pair = entry.getKey();

					for (Term t : pair.left()) {
						totalSize += t.size();
					}
					for (Term t : pair.right()) {
						totalSize += t.size();
					}
				}
			}
		}

		return new pGenMetrics(totalSize); // retainedTypes
	}
}
