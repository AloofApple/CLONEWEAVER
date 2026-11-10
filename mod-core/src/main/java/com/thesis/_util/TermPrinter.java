package com.thesis._util;

import com.thesis._model.term.Term;

public final class TermPrinter {

	private TermPrinter() {
	}

	public static void print(Term term) {
		print(term, Integer.MAX_VALUE);
	}

	public static void print(Term term, int maxDepth) {
		StringBuilder sb = new StringBuilder();

		format(term, sb, "", true, true, 0, maxDepth);

		System.out.println("\n" + sb.toString());
	}

	private static void format(Term term, StringBuilder sb,
			String indent, boolean isLast, boolean isRoot,
			int currentDepth, int maxDepth) {
		if (!isRoot) {
			sb.append(indent).append(isLast ? "--- " : "|-- ");
		}
		sb.append(term.top()).append('\n');

		if (currentDepth >= maxDepth) {
			return;
		}

		Term[] args = term.arguments();
		if (args == null)
			return;

		String childIndent = indent
				+ (isRoot ? "" : (isLast ? "    " : "|   "));
		for (int i = 0; i < args.length; i++) {
			format(args[i], sb, childIndent,
					i == args.length - 1, false,
					currentDepth + 1, maxDepth);
		}
	}
}
