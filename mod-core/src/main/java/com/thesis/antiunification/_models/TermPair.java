package com.thesis.antiunification._models;

import java.util.Arrays;
import java.util.Objects;
import java.util.StringJoiner;

public class TermPair {
  private final Term left;
  private final Term right;
  private final boolean hashCons;
  private final int hash;

  public TermPair(Term left, Term right) {
    this(left, right, true);
  }
  
  public TermPair(Term left, Term right, boolean hashCons) {
    this.left = left;
    this.right = right;
    this.hashCons = hashCons;
    this.hash = 31 * left.hashCode() + right.hashCode();
  }

  public final Term left(){
    return left;
  }

  public final Term right(){
    return right;
  }

  public int size() {
    return left.size() + right.size();
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof TermPair other)) return false;

    if (hash != other.hash) { 
      return false;
    }
    
    return hashCons
      ? left == other.left && right == other.right  
      : left.equals(other.left) && right.equals(other.right);
  }
  
  @Override
  public int hashCode() { return hash; }
}
