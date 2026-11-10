package com.thesis._model.term;

public record AUP1(Variable variable, TermPair termPair) {
	public AUP1(Variable variable, Term left, Term right) {
		this(variable, new TermPair(left, right));
	}

	public Term[] left() {
		return termPair.left();
	}

	public Term[] right() {
		return termPair.right();
	}
}
