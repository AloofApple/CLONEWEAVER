package com.thesis.clonedetection;

import com.thesis._model.clone.Candidate;
import com.thesis._model.clone.ClonePair;
import com.thesis._model.term.Term;
import com.thesis._model.term.Variable;
import com.thesis._util.auUtils;
import com.thesis.antiunification.FirstOrderRanked;

public class DetectorR extends DetectorAbstract {

	public DetectorR(double similarityThreshold) {
		super(similarityThreshold);
	}

	@Override
	public ClonePair evaluatePair(Candidate m1, Candidate m2) {
		Term ast1 = m1.ast;
		Term ast2 = m2.ast;

		FirstOrderRanked au = new FirstOrderRanked(false);
		au.antiunify(ast1, ast2);

		int preservedSize = auUtils
				.pSize1(new Variable("X0"), au.getSubst());

		double largerNodeCount = Math.max(m1.nodeCount,
				m2.nodeCount);
		double similarity = (double) preservedSize
				/ largerNodeCount;

		return new ClonePair(m1, m2, similarity, null);
	}
}
