package com.thesis._model.term;

import java.util.Arrays;
import java.util.Objects;
import java.util.StringJoiner;

public record TermPair(Term[] left, Term[] right) {
  public TermPair(Term left, Term right) {
    this(new Term[] { left }, new Term[] { right });
  }

  public String summarize() {
    return summarize(left) + " vs " + summarize(right);
  }

  private static String summarize(Term[] terms) {
    StringJoiner joiner = new StringJoiner(", ", "[", "]");
    for (Term t : terms) {
      joiner.add(t.summarize());
    }
    return joiner.toString();
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof TermPair other)) return false;

    return (
      Arrays.equals(left, other.left) &&
      Arrays.equals(right, other.right)
    );
  }

  @Override
  public int hashCode() {
    return Objects.hash(
      Arrays.hashCode(left),
      Arrays.hashCode(right)
    );
  }

  @Override
  public String toString() {
    return (
      "TermPair{" +
      "left=" +
      Arrays.toString(left) +
      ", right=" +
      Arrays.toString(right) +
      '}'
    );
  }
}
