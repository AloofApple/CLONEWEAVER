package com.thesis.clonedetection;

import com.thesis.enums.eALIGN;
import com.thesis.enums.eAUT;
import com.thesis.enums.eBEAMMODE;

public class cwConfig {

  private eAUT AUtype = eAUT.R1;
  private double theta = 0.00;
  private eALIGN alignment = eALIGN.STM;
  private int maxBranch = 1;
  private int beamWidth = 1;
  private boolean hashCons = true;
  private eBEAMMODE beamMode = eBEAMMODE.BEST;
  private boolean DEBUG = false;
  private boolean richOutput = false;
  private int outdents = 0;

  /***************************************************************
   * GETTERS
   **************************************************************/

  public int getOutdents() {
    return outdents;
  }

  public boolean getRichOutput() {
    return richOutput;
  }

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

  public int getBeamWidth() {
    return beamWidth;
  }

  public eBEAMMODE getBeamMode() {
    return beamMode;
  }

  public boolean getHashCons() {
    return hashCons;
  }

  public boolean getDEBUG() {
    return DEBUG;
  }

  /***************************************************************
   * SETTERS
   **************************************************************/

  public cwConfig setOutdents(int outdents) {
    this.outdents = outdents;
    return this;
  }

  public cwConfig setRichOutput(boolean richOutput) {
    this.richOutput = richOutput;
    return this;
  }

  public cwConfig setHashCons(boolean hashCons) {
    this.hashCons = hashCons;
    return this;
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

  public cwConfig setBeamWidth(int beamWidth) {
    this.beamWidth = beamWidth;
    return this;
  }

  public cwConfig setBeamMode(eBEAMMODE beamMode) {
    this.beamMode = beamMode;
    return this;
  }

  public cwConfig setDEBUG(boolean debug) {
    this.DEBUG = debug;
    return this;
  }
}
