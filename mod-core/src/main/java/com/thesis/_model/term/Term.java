package com.thesis._model.term;

import java.util.Arrays;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.stream.Collectors;

public class Term {

  private String root;
  private Term[] args;

  public Term() {}

  public Term(String root, Term... args) {
    this.root = root;
    this.args = args;
  }

  public String top() {
    return root;
  }

  public Term[] args() {
    return args;
  }

  public int size() {
    int count = 1;
    for (Term arg : args) {
      count += arg.size();
    }
    return count;
  }

  public String summarize() {
      if (args == null || args.length == 0) {
        return root;
      }
      return root + "(" + size() + ")";
    }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Term other)) return false;

    return (
      Objects.equals(root, other.root) &&
      Arrays.equals(args, other.args)
    );
  }

  @Override
  public int hashCode() {
    return Objects.hash(root, Arrays.hashCode(args));
  }

  @Override
  public String toString() {
    if (args.length == 0) {
      return root;
    }

    StringJoiner joiner = new StringJoiner(
      ", ",
      root + "(",
      ")"
    );
    for (Term arg : args) {
      joiner.add(arg.toString());
    }

    return joiner.toString();
  }
}
