package com.thesis.antiunification._models;

public class AUPH {
  private final Variable variable;
  private final HedgePair pair;
  
	public AUPH(
	  Variable variable, 
	  Term[] left, Term[] right, boolean hashCons
	) {
	  this(variable, new HedgePair(left, right, hashCons));
	}

	public AUPH(Variable variable, HedgePair pair) {
		this.variable = variable;
		this.pair = pair;
	}

	public final Variable variable() {
	  return this.variable;
	}

	public final HedgePair pair() {
	  return this.pair;
	}

	public final Term[] left() {
		return pair.left();
	}

	public final Term[] right() {
		return pair.right();
	}
}
