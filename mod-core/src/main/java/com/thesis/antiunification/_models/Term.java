package com.thesis.antiunification._models;

import java.util.Arrays;
import java.util.StringJoiner;

public class Term {
  private final String top;
  private final Term[] args;
  private final int size;
  private final int hash;

  public Term(String top, Term... args) {
    this.top = top;
    this.args = args;

    int s = 1;
    for (Term a : args) {
        s += a.size;
    }
    this.size = s;

    this.hash = 31 * top.hashCode() + Arrays.hashCode(args);
  }

  public String top() {
    return top;
  }

  public Term[] args() {
    return args;
  }

  public int size() {
    return size;
  }

  public String summarize() {
    if (args == null || args.length == 0) {
      return top;
    }
    
    return top + "(" + size() + ")";
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Term other)) return false;
    if (hash != other.hash || size != other.size) { 
      return false; 
    }
    if (args.length != other.args.length) { 
      return false;
    }
    
    return top.equals(other.top) && 
      Arrays.equals(args, other.args);
  }

  @Override
  public int hashCode() {
    return hash;
  }

  @Override
  public String toString() {
    if (args.length == 0) {
      return top;
    }

    StringJoiner joiner = new StringJoiner(
      ", ",
      top + "(",
      ")"
    );
    for (Term arg : args) {
      joiner.add(arg.toString());
    }

    return joiner.toString();
  }
}
