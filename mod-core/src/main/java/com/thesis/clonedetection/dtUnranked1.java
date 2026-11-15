package com.thesis.clonedetection;

import com.thesis._enum.eALIGN;
import com.thesis._model.clone.Candidate;
import com.thesis._model.clone.ClonePair;
import com.thesis._model.term.Term;
import com.thesis._model.term.pGen;
import com.thesis._model.term.pGenMetrics;
import com.thesis._util.auUtils;
import com.thesis.alignment.*;
import com.thesis.antiunification.Unranked1;
import java.util.List;

public class dtUnranked1 extends dtA {

  private final int maxBranch;
  private final eALIGN rigidity;

  public dtUnranked1(
    int maxBranch,
    double theta,
    eALIGN strategy
  ) {
    super(theta);
    this.maxBranch = maxBranch;
    this.rigidity = strategy;
  }

  @Override
  public ClonePair evaluatePair(Candidate m1, Candidate m2) {
    Term ast1 = m1.ast;
    Term ast2 = m2.ast;

    Unranked1 au = new Unranked1(getStrategy(this.rigidity));
    au.antiunify(ast1, ast2, maxBranch);

    List<pGen> gens = auUtils.pGens(au.getSubst());
    pGen bestGen = auUtils.pickBest(gens, au.getStore());

    pGenMetrics metrics = bestGen.metrics(au.getStore());
    int differences = metrics.differences();

    double similarity =
       1.0 - (double) differences / (m1.size + m2.size);

    return new ClonePair(m1, m2, similarity, metrics);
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
