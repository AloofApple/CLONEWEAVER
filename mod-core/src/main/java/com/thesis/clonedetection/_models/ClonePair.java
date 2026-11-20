package com.thesis.clonedetection._models;

import com.thesis.clonedetection._models.Candidate;

public class ClonePair {
	public final Candidate mi1;
	public final Candidate mi2;
	public final double similarity;
	public final int differences;

	public ClonePair(Candidate mi1, Candidate mi2,
			double similarity, int differences) {
		this.mi1 = mi1;
		this.mi2 = mi2;
		this.similarity = similarity;
		this.differences = differences;
	}

	public static String getCsvHeader() {
		return "folder1,id1,start1,end1," +
		       "folder2,id2,start2,end2," +
					 "similarity,differences";
	}

	public String toRowCSV() {
		return String.format(
		  "%s,%.4f,%s",
			mi1.toCsvPair(mi2), similarity, differences);
	}
}
