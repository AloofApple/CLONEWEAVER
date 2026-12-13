package com.thesis.clonedetection;

import com.thesis.antiunification.term.Term;
import java.util.Map;

public record ClonePair(
  Candidate m1,
  Candidate m2,
  double similarity,
  int differences,
  Map<String, Integer> sharedTypes,
  Map<String, Integer> differenceTypes,
  Term generalization
) {}
