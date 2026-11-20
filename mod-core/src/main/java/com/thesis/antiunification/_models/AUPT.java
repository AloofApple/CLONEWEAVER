package com.thesis.antiunification._models;

public class AUPT {
  private final Variable variable;
  private final TermPair pair;

	public AUPT(
	  Variable variable,
	  Term left, Term right, boolean hashCons
	) {
	  this(variable, new TermPair(left, right, hashCons));
	}

	public AUPT(Variable variable, TermPair pair) {
		this.variable = variable;
		this.pair = pair;
	}

	public final Variable variable() {
	  return this.variable;
	}

	public final TermPair pair() {
	  return this.pair;
	}

	public final Term left() {
		return pair.left();
	}

	public final Term right() {
		return pair.right();
	}
}
