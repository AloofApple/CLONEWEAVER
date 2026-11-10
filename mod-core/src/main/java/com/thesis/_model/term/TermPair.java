package com.thesis._model.term;

import java.util.Arrays;
import java.util.Objects;

public record TermPair(Term[] left, Term[] right) {

	public TermPair(Term left, Term right) {
		this(new Term[] { left }, new Term[] { right });
	}

	@Override
	public boolean equals(Object o) {
		if (this == o)
			return true;
		if (!(o instanceof TermPair other))
			return false;

		return Arrays.equals(left, other.left)
				&& Arrays.equals(right, other.right);
	}

	@Override
	public int hashCode() {
		return Objects.hash(Arrays.hashCode(left),
				Arrays.hashCode(right));
	}

	@Override
	public String toString() {
		return "TermPair{" + "left=" + Arrays.toString(left)
				+ ", right=" + Arrays.toString(right) + '}';
	}
}
