package com.thesis.antiunification.clonedetection;

import com.thesis.antiunification.term.Term;

public record Candidate(
  String folder,
  String filename,
  int startLine,
  int endLine,
  int size,
  Term ast
) {
  public String name() {
    int dotIndex = filename.lastIndexOf('.');
    return dotIndex > 0
      ? filename.substring(0, dotIndex)
      : filename;
  }
}
