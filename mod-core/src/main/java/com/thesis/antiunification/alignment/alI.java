package com.thesis.antiunification.alignment;

import java.util.List;
import java.util.Set;

import com.thesis.antiunification.term.Match;
import com.thesis.antiunification.term.Term;

public interface alI {
	List<List<Match>> align(Term[] left, Term[] right, int max);
}
