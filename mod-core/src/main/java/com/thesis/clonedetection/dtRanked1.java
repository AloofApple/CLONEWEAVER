package com.thesis.clonedetection;

import com.thesis._model.clone.Candidate;
import com.thesis._model.clone.ClonePair;
import com.thesis._model.term.Term;
import com.thesis._model.term.Variable;
import com.thesis._util.auUtils;
import com.thesis.antiunification.Ranked1;

public class dtRanked1 extends dtA {

  public dtRanked1(double similarityThreshold) {
    super(similarityThreshold);
  }

  @Override
  public ClonePair evaluatePair(Candidate m1, Candidate m2) {
    Term ast1 = m1.ast;
    Term ast2 = m2.ast;

    Ranked1 au = new Ranked1();
    au.antiunify(ast1, ast2);

    int preservedSize = auUtils.pSize1(
      new Variable("X0"),
      au.getSubst()
    );

    double largerNodeCount = Math.max(
      m1.size,
      m2.size
    );
    double similarity = (double) preservedSize/largerNodeCount;

    return new ClonePair(m1, m2, similarity, null);
  }
}
