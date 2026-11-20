package com.thesis.antiunification._models;

import java.util.Arrays;
import java.util.Objects;
import java.util.StringJoiner;

public class HedgePair {

  private final Term[] left;
  private final Term[] right;
  private final boolean hashCons;
  private final int hash;

  public HedgePair(Term[] left, Term[] right) {
    this(left, right, true);
  }

  public HedgePair(
    Term[] left,
    Term[] right,
    boolean hashCons
  ) {
    this.left = left;
    this.right = right;
    this.hashCons = hashCons;

    this.hash =
      31 * Arrays.hashCode(left) + Arrays.hashCode(right);
  }

  public final Term[] left() {
    return left;
  }

  public final Term[] right() {
    return right;
  }

  public int size() {
    int s = 0;

    for (Term t : left) {
      s += t.size();
    }

    for (Term t : right) {
      s += t.size();
    }

    return s;
  }

  public String summarizeLeft() {
    return summarize(left);
  }

  public String summarizeRight() {
    return summarize(right);
  }

  private String summarize(Term[] hedge) {
    StringJoiner joiner = new StringJoiner(", ", "[", "]");
    for (Term t : hedge) {
      joiner.add(t.summarize());
    }
    return joiner.toString();
  }

  public boolean sameTops() {
    if (left.length != right.length) {
      return false;
    }

    for (int i = 0; i < left.length; i++) {
      if (!left[i].top().equals(right[i].top())) {
        return false;
      }
    }

    return true;
  }

  private static boolean sameHedge(Term[] a, Term[] b) {
    if (a.length != b.length) return false;

    for (int i = 0; i < a.length; i++) {
      if (a[i] != b[i]) return false;
    }

    return true;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof HedgePair other)) return false;

    if (hash != other.hash) return false;

    return hashCons
      ? sameHedge(left, other.left) &&
          sameHedge(right, other.right)
      : Arrays.equals(left, other.left) &&
          Arrays.equals(right, other.right);
  }

  @Override
  public int hashCode() {
    return hash;
  }
}
