package com.thesis.clonedetection;

import java.util.Map;

public record ClonePair(
  Candidate m1,
  Candidate m2,
  double similarity,
  int differences,
  Map<String, Integer> differenceTypes
) {}
