package com.thesis.clonedetection;

import java.util.ArrayList;
import java.util.List;
import com.thesis._model.clone.ClonePair;
import com.thesis._model.clone.Candidate;

public abstract class DetectorAbstract {
	protected final double similarityThreshold;

	public DetectorAbstract(double similarityThreshold) {
		this.similarityThreshold = similarityThreshold;
	}

	public List<ClonePair> findClones(List<Candidate> methods) {
		List<ClonePair> clones = new ArrayList<>();

		int n = methods.size();
		for (int i = 0; i < n; i++) {
			for (int j = i + 1; j < n; j++) {
				Candidate m1 = methods.get(i);
				Candidate m2 = methods.get(j);

				ClonePair clonePair = evaluatePair(m1, m2);

				if (clonePair.similarity >= similarityThreshold) {
					clones.add(clonePair);
				}
			}
		}

		return clones;
	}

	public abstract ClonePair evaluatePair(Candidate m1,
			Candidate m2);
}
