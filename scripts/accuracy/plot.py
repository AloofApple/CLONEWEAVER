#!/usr/bin/env python3

import sys
from pathlib import Path

import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
import seaborn as sns

################################################################
# CONFIG
################################################################

DIR_RESULTS = Path("data/output/accuracy")
# TRUEBASELINE = 0.9688
# TRUEBASELINE = 0.5

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  plotName = sys.argv[1]
  yMin = float(sys.argv[2])
  TRUEBASELINE = float(sys.argv[3])
  names = sys.argv[4:]
  FILE_OUT = Path(f"data/plots/{plotName}.png")

  sns.set_theme(style="whitegrid")
  frames = []

  for name in names:
    filePath = DIR_RESULTS / f"{name}_pr.csv"

    df = pd.read_csv(filePath)
    df = df.sort_values("threshold", ascending=False)
    rec = np.concatenate(([0.0], df["recall"].to_numpy()))
    prec = np.concatenate(([1.0], df["precision"].to_numpy()))

    if rec[-1] < 1.0:
      rec = np.append(rec, 1.0)
      prec = np.append(prec, TRUEBASELINE)

    ap = float(np.sum((rec[1:] - rec[:-1]) * prec[1:]))

    print(name, ap)

    frames.append(
      pd.DataFrame(
        {
          "Recall": rec,
          "Precision": prec,
          "Tool": f"{name} (AP = {ap:.3f})",
        }
      )
    )

  plotDf = pd.concat(frames, ignore_index=True)

  fig, ax = plt.subplots(figsize=(7, 5))
  sns.lineplot(
    data=plotDf,
    x="Recall",
    y="Precision",
    hue="Tool",
    estimator=None,
    sort=False,
    drawstyle="steps-pre",
    ax=ax,
  )

  ax.axhline(
    y=TRUEBASELINE,
    color="black",
    linestyle="--",
    linewidth=1.2,
    label=f"Baseline (AP = {TRUEBASELINE:.3f})",
  )

  ax.set(xlim=(0.0, 1.0), ylim=(yMin, 1.00))

  fig.tight_layout()
  fig.savefig(FILE_OUT, dpi=300)
  print(f"Saved PR plot: {FILE_OUT}")
