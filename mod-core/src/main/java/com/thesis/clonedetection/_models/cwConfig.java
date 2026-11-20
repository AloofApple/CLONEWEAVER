package com.thesis.clonedetection._models;

import com.thesis._enum.eALIGN;
import com.thesis._enum.eAUT;

public class cwConfig {
  private eAUT AUtype = eAUT.R1;
  private double theta = 0.70;
  private eALIGN alignment = eALIGN.LCSQ;
  private int maxBranch = 1;

  public eAUT getAUtype() {
    return AUtype;
  }

  public double getTheta() {
    return theta;
  }

  public eALIGN getAlignment() {
    return alignment;
  }

  public int getMaxBranch() {
    return maxBranch;
  }

  public cwConfig setAUtype(eAUT AUtype) {
    this.AUtype = AUtype;
    return this;
  }

  public cwConfig setTheta(double theta) {
    this.theta = theta;
    return this;
  }

  public cwConfig setAlignment(eALIGN alignment) {
    this.alignment = alignment;
    return this;
  }

  public cwConfig setMaxBranch(int maxBranch) {
    this.maxBranch = maxBranch;
    return this;
  }
}
