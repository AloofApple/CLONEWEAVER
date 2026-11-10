package com.thesis.clonedetection;

import com.thesis._enum.Rigidity;
import com.thesis._model.clone.Candidate;
import com.thesis._model.term.Term;
import com.thesis._model.term.Variable;
import com.thesis._model.term.pGen;
import com.thesis._model.term.pGenMetrics;
import com.thesis.antiunification.FirstOrderUnranked;
import com.thesis._model.clone.ClonePair;
import com.thesis._util.auUtils;
import com.thesis.alignment.*;

public class DetectorU extends DetectorAbstract {
	private final int maxBranch;
	private final Rigidity rigidity;

	public DetectorU(int maxBranch, double similarityThreshold,
			Rigidity strategy) {
		super(similarityThreshold);
		this.maxBranch = maxBranch;
		this.rigidity = strategy;
	}

	@Override
	public ClonePair evaluatePair(Candidate m1, Candidate m2) {
		Term ast1 = m1.ast;
		Term ast2 = m2.ast;

		FirstOrderUnranked au = new FirstOrderUnranked(false,
				getRigidityStrategy(this.rigidity));
		au.antiunify(ast1, ast2, maxBranch);

		pGen generalization = auUtils.pickBest(auUtils
				.pGens(new Variable("X0"), au.getSubst()),
				au.getStore());

		pGenMetrics metrics = generalization
				.metrics(au.getStore());
		int differences = metrics.differences();

		double similarity = (double) 1
				- (differences / (m1.nodeCount + m2.nodeCount));

		return new ClonePair(m1, m2, similarity, metrics);
	}

	private RigidityFunction getRigidityStrategy(
			Rigidity strategy) {
		return switch (strategy) {
			case LCSubsequence ->
				new LongestCommonSubsequence();
			case LCSubstring -> new LongestCommonSubstring();
			case NeedleManWunsch -> new NeedleManWunsch();
			case NWheuristic -> new NWheurstic();
		};
	}
}
