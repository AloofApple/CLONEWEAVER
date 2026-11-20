package com.thesis.antiunification._models;

public class Variable extends Term {

  private final int cost;
  private final int id;

  public Variable(int id) {
    this(id, 0);
  }

  public Variable(int id, int cost) {
    super("X" + id);
    this.id = id;
    this.cost = cost;
  }

  public int id() {
    return id;
  }

  public int cost() {
    return cost;
  }
}
