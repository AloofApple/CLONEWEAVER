package com.thesis.clonedetection;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import com.thesis.clonedetection._models.Candidate;
import com.thesis.clonedetection._models.ClonePair;
import com.thesis.clonedetection._models.cwConfig;

public final class CloneWeaver {

  public List<ClonePair> detect(Path source, cwConfig config
    , boolean hashCons)
  throws IOException {

    List<Candidate> methods = ParserRepo.parse(source, hashCons);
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
