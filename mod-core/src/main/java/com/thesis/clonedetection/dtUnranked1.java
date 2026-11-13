package com.thesis.clonedetection;

import com.thesis._enum.eALIGN;
import com.thesis._model.clone.Candidate;
import com.thesis._model.term.Term;
import com.thesis._model.term.Variable;
import com.thesis._model.term.pGen;
import com.thesis._model.term.pGenMetrics;
import com.thesis.antiunification.Unranked1;
import com.thesis._model.clone.ClonePair;
import com.thesis._util.auUtils;
import com.thesis.alignment.*;

public class dtUnranked1 extends dtA {
	private final int maxBranch;
	private final eALIGN rigidity;

	public dtUnranked1(int maxBranch, double theta, eALIGN strategy) {

		super(theta);
		this.maxBranch = maxBranch;
		this.rigidity = strategy;
	}

	@Override
	public ClonePair evaluatePair(Candidate m1, Candidate m2) {
		Term ast1 = m1.ast;
		Term ast2 = m2.ast;

		Unranked1 au = new Unranked1(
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

	private alI getRigidityStrategy(eALIGN strategy) {
		return switch (strategy) {
			case LCSQ -> new alLCSQ();
			case LCSS -> new alLCSS();
			case NW -> new alNW();
			case NWD -> new alNWh();
			case STM -> new alNWh();
		};
	}
}
