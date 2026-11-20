package com.thesis.antiunification.alignment;

import java.util.List;
import java.util.Set;

import com.thesis.antiunification._models.Term;
import com.thesis.antiunification._models.Match;

public interface alI {
	Set<List<Match>> align(Term[] left, Term[] right, int max);
}
