package com.thesis._model.term;

public record pGenMetrics(int differences) {
	public static String getCsvHeader() {
		return "differences";
	}

	public String toCsvFields() {
		return String.format("%d", differences);
	}

	@Override
	public String toString() {
		return "pGenMetrics(differences=" + differences + ")";
	}
}
