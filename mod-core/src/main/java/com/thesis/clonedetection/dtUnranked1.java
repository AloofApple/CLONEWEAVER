package com.thesis.clonedetection;

import com.thesis._enum.eALIGN;
import com.thesis.antiunification._models.Term;
import com.thesis.antiunification.alignment.*;
import com.thesis.antiunification.au1Unranked;
import com.thesis.antiunification._models.pGen;
import com.thesis.clonedetection._models.Candidate;
import com.thesis.clonedetection._models.ClonePair;

import java.util.List;

public class dtUnranked1 extends dtA {
  private final boolean hashCons;
  private final int maxBranch;
  private final eALIGN rigidity;

  public dtUnranked1(
    int maxBranch,
    double theta,
    eALIGN strategy
  ) {
    this(maxBranch, theta, strategy, true);
  }
  
  public dtUnranked1(
    int maxBranch,
    double theta,
    eALIGN strategy,
    boolean hashCons
  ) {
    super(theta);
    this.maxBranch = maxBranch;
    this.rigidity = strategy;
    this.hashCons = hashCons;
  }

  @Override
  public ClonePair evaluatePair(Candidate m1, Candidate m2) {
    Term ast1 = m1.ast;
    Term ast2 = m2.ast;

    au1Unranked au = new au1Unranked(
      this.hashCons,
      getStrategy(this.rigidity)
    );
//     au.antiunify(ast1, ast2, maxBranch);
//
//     pGen gen = au.getGen();
//     int diffs = gen.differences();
//     double sim = 1.0 - (double) diffs / (m1.size + m2.size);
    return new ClonePair(m1, m2, 0, 0);
    // return new ClonePair(m1, m2, sim, diffs);
  }

  private alI getStrategy(eALIGN strategy) {
    return switch (strategy) {
      case LCSQ -> new alLCSQ();
      case LCSS -> new alLCSS();
      case NW -> new alNW();
      case NWD -> new alNWh();
      case STM -> new alSTM();
    };
  }
}
