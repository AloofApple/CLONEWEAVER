package com.thesis._model.term;

import java.util.Arrays;
import java.util.Objects;
import java.util.StringJoiner;

public class Term {
	private String top;
	private Term[] arguments;

	public Term() {
	}

	public Term(String top, Term... arguments) {
		this.top = top;
		this.arguments = arguments;
	}

	public String top() {
		return top;
	}

	public Term[] arguments() {
		return arguments;
	}

	public int size() {
		int count = 1;
		for (Term arg : arguments) {
			count += arg.size();
		}
		return count;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o)
			return true;
		if (!(o instanceof Term other))
			return false;

		return Objects.equals(top, other.top)
				&& Arrays.equals(arguments, other.arguments);
	}

	@Override
	public int hashCode() {
		return Objects.hash(top, Arrays.hashCode(arguments));
	}

	@Override
	public String toString() {
		if (arguments.length == 0) {
			return top;
		}

		StringJoiner joiner = new StringJoiner(", ", top + "(",
				")");
		for (Term arg : arguments) {
			joiner.add(arg.toString());
		}

		return joiner.toString();
	}
}
