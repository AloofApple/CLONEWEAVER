package com.thesis._model.term;

public record Match1(int pos1, int pos2) {
	@Override
	public String toString() {
		return "(" + pos1 + ", " + pos2 + ")";
	}
}
