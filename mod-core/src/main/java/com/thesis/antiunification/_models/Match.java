package com.thesis.antiunification._models;

public record Match(int pos1, int pos2) {
	@Override
	public String toString() {
		return "(" + pos1 + ", " + pos2 + ")";
	}
}
