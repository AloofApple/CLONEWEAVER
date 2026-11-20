package com.thesis.clonedetection;

import com.thesis.antiunification._models.Term;
import com.thesis.antiunification.au1Ranked;
import com.thesis.antiunification._models.Variable;
import com.thesis.antiunification._models.pGen;
import com.thesis.clonedetection._models.Candidate;
import com.thesis.clonedetection._models.ClonePair;

public class dtRanked1 extends dtA {
  private final boolean hashCons;

  public dtRanked1(double theta) {
    this(theta, true);
  }
  
  public dtRanked1(double theta, boolean hashCons) {
    super(theta);
    this.hashCons = hashCons;
  }

  @Override
  public ClonePair evaluatePair(Candidate m1, Candidate m2) {
    Term t1 = m1.ast;
    Term t2 = m2.ast;

    au1Ranked au = new au1Ranked(hashCons);
    pGen gen = au.getGen(t1, t2);
    int diffs = gen.differences();
    double sim = 1.0 - (double) diffs / (m1.size + m2.size);

    return new ClonePair(m1, m2, sim, diffs);
  }
}
