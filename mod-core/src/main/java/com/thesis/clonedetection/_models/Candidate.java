package com.thesis.clonedetection._models;

import com.thesis.antiunification._models.Term;

public class Candidate {
	public String folder;
	public String filename;
	public int startLine;
	public int endLine;
	public double size;
	public Term ast;

	public Candidate() {
	}

	public Candidate(String folder, String filename,
			int startLine, int endLine, double nodeCount,
			Term ast) {
		this.folder = folder;
		this.filename = filename;
		this.startLine = startLine;
		this.endLine = endLine;
		this.size = nodeCount;
		this.ast = ast;
	}

	public String toCsvPair(Candidate other) {
		String file1 = filename.substring(0,
				filename.length() - 5);
		String file2 = other.filename.substring(0,
				other.filename.length() - 5);

		return String.format("%s,%s,%d,%d,%s,%s,%d,%d",
				this.folder, file1, this.startLine,
				this.endLine, other.folder, file2,
				other.startLine, other.endLine);
	}
}
