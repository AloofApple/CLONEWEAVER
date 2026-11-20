package com.thesis.antiunification.alignment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import com.thesis.antiunification._models.Term;
import com.thesis.antiunification._models.Match;

public class alNWh implements alI {
  static final boolean DEBUG = false;
  
	private int MATCH = 1;
	private int MISMATCH = 0;
	private int GAP = 0;

	public alNWh() {
	}

	// 0 based index
	public Set<List<Match>> align(Term[] s1, Term[] s2,
			int max) {
		int m = s1.length;
		int n = s2.length;
		int[][] dp = new int[m + 1][n + 1];

		// Initialize
		for (int i = 1; i <= m; i++) {
			dp[i][0] = dp[i - 1][0] + GAP;
		}

		for (int j = 1; j <= n; j++) {
			dp[0][j] = dp[0][j - 1] + GAP;
		}

		// Fill in dp
		for (int i = 1; i <= m; i++) {
			for (int j = 1; j <= n; j++) {

				int top = dp[i - 1][j] + GAP;
				int left = dp[i][j - 1] + GAP;
				int diagonal = dp[i - 1][j - 1]
						+ H(s1[i - 1], s2[j - 1]);

				dp[i][j] = Math.max(diagonal,
						Math.max(top, left));
			}
		}

		Set<List<Match>> results = new LinkedHashSet<>(); // NEEDS TO BE
																												// LINKEDHASHSET TO
																												// PRESERVE ORDER

		backtrack(dp, s1, s2, m, n, new ArrayList<>(), results,
				max);

		return results;
	}

	private void backtrack(int[][] dp, Term[] s1, Term[] s2,
			int i, int j, List<Match> current,
			Set<List<Match>> results, int max) {
		if (results.size() >= max) {
			return;
		}

		// Reached the beginning
		if (i == 0 && j == 0) {
			List<Match> solution = new ArrayList<>(current);
			Collections.reverse(solution);
			results.add(solution);
			return;
		}

		// Match diagonal
		if (i > 0 && j > 0) {
			boolean matches = s1[i - 1].top()
					.equals(s2[j - 1].top());

			int diagonal = dp[i - 1][j - 1]
					+ H(s1[i - 1], s2[j - 1]);

			if (dp[i][j] == diagonal) {

				if (matches) {
					current.add(new Match(i - 1, j - 1));
				}

				backtrack(dp, s1, s2, i - 1, j - 1, current,
						results, max);

				if (matches) {
					current.remove(current.size() - 1);
				}
			}
		}

		// Explore left
		if (i > 0 && dp[i - 1][j] + GAP == dp[i][j]) {
			backtrack(dp, s1, s2, i - 1, j, current, results,
					max);
			if (results.size() >= max)
				return;
		}

		// Explore up
		if (j > 0 && dp[i][j - 1] + GAP == dp[i][j]) {
			backtrack(dp, s1, s2, i, j - 1, current, results,
					max);
		}
	}

	private int H(Term t1, Term t2) {
		if (!t1.top().equals(t2.top())) {
			return 0;
		}

		// For now just a set but not bags of tokens maybe better...
		Set<Object> tops1 = new HashSet<>();
		Set<Object> tops2 = new HashSet<>();

		for (Term arg : t1.args()) {
			tops1.add(arg.top());
		}

		for (Term arg : t2.args()) {
			tops2.add(arg.top());
		}

		tops1.retainAll(tops2);

		return 1 + tops1.size();
	}
}
