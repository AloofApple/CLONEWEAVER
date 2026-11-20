package com.thesis.antiunification._models;

import java.util.HashMap;
import java.util.Map;

public final class TermGenerator {
  private final boolean hashCons;
  private final Map<Term, Term> terms = new HashMap<>();

  public TermGenerator(boolean hashCons) { 
    this.hashCons = hashCons; 
  }

  public Term newTerm(String root, Term... args) {
    Term candidate = new Term(root, args);

    if (!hashCons) { 
      return candidate;
    }
    
    Term existing = terms.putIfAbsent(candidate, candidate);

    return existing != null ? existing : candidate;
  }

  public void clear() {
    terms.clear();
  }
}
