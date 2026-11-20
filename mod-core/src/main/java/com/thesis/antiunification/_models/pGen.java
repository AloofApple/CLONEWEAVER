package com.thesis.antiunification._models;

import java.util.HashSet;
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

	public int differences() {
		int sum = 0;
		for (Variable v : storeVars) {
			sum += v.cost();
		}
		return sum;
	}
}
