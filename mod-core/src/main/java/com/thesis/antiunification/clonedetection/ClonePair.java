package com.thesis.antiunification.clonedetection;

import java.util.Map;
import java.util.Set;

public record ClonePair(
  Candidate m1,
  Candidate m2,
  double similarity,
  int differences,
  Map<String, Integer> differenceTypes
) {}
