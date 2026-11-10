package com.thesis._model.clone;

import com.thesis._model.clone.Candidate;
import com.thesis._model.term.pGenMetrics;

public class ClonePair {
	public final Candidate mi1;
	public final Candidate mi2;
	public final double similarity;
	public final pGenMetrics metrics;

	public ClonePair(Candidate mi1, Candidate mi2,
			double similarity, pGenMetrics metrics) {
		this.mi1 = mi1;
		this.mi2 = mi2;
		this.similarity = similarity;
		this.metrics = metrics;
	}

	public static String getCsvHeader() {
		return "folder1,id1,start1,end1,folder2,id2,start2,end2,similarity,"
				+ pGenMetrics.getCsvHeader();
	}

	public String toRowCSV() {
		String metricsFields = "";

		if (metrics != null) {
			metricsFields = metrics.toCsvFields();
		}

		return String.format("%s,%.4f,%s", mi1.toCsvPair(mi2),
				similarity, metricsFields);
	}
}
