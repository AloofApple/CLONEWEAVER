package com.thesis.clonedetection;

import com.thesis._model.cwConfig;
import com.thesis._model.clone.Candidate;
import com.thesis._model.clone.ClonePair;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public final class CloneWeaver {

  public List<ClonePair> detect(Path source, cwConfig config)
  throws IOException {

    List<Candidate> methods = ParserRepo.parse(source);
    dtA detector = createDetector(config);
    List<ClonePair> clones = detector.findClones(methods);

    return clones;
  }

  private dtA createDetector(cwConfig config) {
    return switch (config.getAUtype()) {
      case R1 -> new dtRanked1(
        config.getTheta()
      );
      default -> new dtUnranked1(
        config.getMaxBranch(),
        config.getTheta(),
        config.getAlignment()
      );
    };
  }
}
