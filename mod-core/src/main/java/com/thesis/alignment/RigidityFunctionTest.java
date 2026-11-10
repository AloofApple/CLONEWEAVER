package com.thesis.alignment;

import java.util.List;
import java.util.Set;

import com.thesis._model.term.Term;
import com.thesis._model.term.Match1;

public class RigidityFunctionTest {

	public static void main(String[] args) {
		RigidityFunction[] algorithms = {
				new LongestCommonSubsequence(),
				new LongestCommonSubstring(),
				new NeedleManWunsch() };

		Term[] s1 = terms("A", "B", "A",
				"C");
		Term[] s2 = terms("B", "A", "C",
				"C");

		test(s1, s2, algorithms, 100);
	}

	private static Term[] terms(String... names) {
		Term[] result = new Term[names.length];

		for (int i = 0; i < names.length; i++) {
			result[i] = new Term(names[i]);
		}

		return result;
	}

	private static void test(Term[] s1, Term[] s2,
			RigidityFunction[] algorithms, int maxbranch) {

		System.out.println(
				"s1: " + java.util.Arrays.toString(s1));
		System.out.println(
				"s2: " + java.util.Arrays.toString(s2));

		for (RigidityFunction algorithm : algorithms) {
			Set<List<Match1>> results = algorithm.align(s1, s2,
					maxbranch);

			System.out.println(
					"\n" + algorithm.getClass().getSimpleName()
							+ "");
			System.out.println(
					"Number of alignments: " + results.size());

			for (List<Match1> alignment : results) {
				System.out.println(alignment);
			}
		}
	}
}
