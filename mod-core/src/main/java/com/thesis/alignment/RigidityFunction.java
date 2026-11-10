package com.thesis.alignment;

import java.util.List;
import java.util.Set;

import com.thesis._model.term.Term;
import com.thesis._model.term.Match1;

public interface RigidityFunction {
	Set<List<Match1>> align(Term[] left, Term[] right, int max);
}
