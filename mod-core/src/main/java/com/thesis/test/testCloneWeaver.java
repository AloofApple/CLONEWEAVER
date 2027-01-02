package com.thesis.test;

import com.thesis.antiunification.term.TermPrinter;
import com.thesis.clonedetection.ClonePair;
import com.thesis.clonedetection.CloneWeaver;
import com.thesis.clonedetection.cwConfig;
import com.thesis.enums.*;
import java.nio.file.Path;

public class testCloneWeaver {

  public static void main(String[] args) throws Exception {
    cwConfig config = new cwConfig();
    config.setAUtype(eAUT.U1);
    config.setAlignment(eALIGN.LCSQ);
    config.setMaxBranch(10);
    config.setBeamWidth(4);
    config.setTheta(0.0);
    config.setOutdents(0);
    config.setDEBUG(true);

    CloneWeaver weaver = new CloneWeaver(config);
    ClonePair pair = weaver
      .detect(Path.of("../data/test/testC.java"), config)
      .getFirst();

    System.out.println(pair.similarity());
    TermPrinter.print(pair.generalization());
  }
}
