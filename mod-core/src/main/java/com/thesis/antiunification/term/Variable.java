package com.thesis.antiunification.term;

public class Variable extends Term {

  private final int cost;
  private final int id;
  private final HedgePair pair;

  public Variable(int id) {
    this(id, 0, (HedgePair) null);
  }

  public Variable(int id, int cost) {
    this(id, cost, (HedgePair) null);
  }

  public Variable(int id, int cost, TermPair pair) {
    this(
      id,
      cost,
      new HedgePair(
        new Term[] { pair.left() },
        new Term[] { pair.right() },
        pair.hashCons()
      )
    );
  }

  public Variable(int id, int cost, HedgePair pair) {
    super("X" + id);
    this.id = id;
    this.cost = cost;
    this.pair = pair;
  }

  public int id() {
    return id;
  }

  public int cost() {
    return cost;
  }

  public HedgePair pair() {
    return pair;
  }
}
