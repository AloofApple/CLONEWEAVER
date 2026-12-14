import sys
from pathlib import Path

import pandas as pd

################################################################
# CONFIG
################################################################

prefix = "W1"
fileCoef = Path(f"data/output/accuracy/{prefix}_coeffs.csv")

################################################################
# HELPERS
################################################################


def rowScore(entry, size, coefMap, prefix, scale):
  if not entry or size == 0:
    return 0.0

  total = 0.0

  for nodeType in entry.strip(";").split(";"):
    nodeStr, countStr = nodeType.rsplit(":", 1)
    weight = coefMap.get(f"{prefix}:{nodeStr}", 0.0)

    total += int(countStr) * weight

  return (scale * total) / size


def rowSize(entry):
  if not entry:
    return 0

  return sum(
    int(nodeType.rsplit(":", 1)[1])
    for nodeType in entry.strip(";").split(";")
  )


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  targetCsv = Path(sys.argv[1])

  coefDf = pd.read_csv(fileCoef)

  coefMap = dict(
    zip(coefDf["node_type"], coefDf["signed_effect"])
  )

  df = pd.read_csv(targetCsv)
  sizes = (df["size1"] + df["size2"]).astype(float)

  # Weighted shared contribution: 2 * Ws / T
  sharedScores = [
    rowScore(entry, size, coefMap, "shared", 2.0)
    for entry, size in zip(df["sharedTypes"].fillna(""), sizes)
  ]

  # Weighted unique difference penalty: Wd / T
  diffScores = [
    rowScore(entry, size, coefMap, "diff", 1.0)
    for entry, size in zip(
      df["differenceTypes"].fillna(""), sizes
    )
  ]

  sharedSizes = [
    rowSize(entry) for entry in df["sharedTypes"].fillna("")
  ]

  # sim = 1 + (2 * Ws - 2 * g - Wd) / T
  df["similarity"] = [
    round(1.0 + s - (2.0 * g / size) - d, 4)
    if size > 0
    else 0.0
    for s, d, g, size in zip(
      sharedScores, diffScores, sharedSizes, sizes
    )
  ]

  outputPath = targetCsv.with_name(f"W{targetCsv.name}")

  df.to_csv(outputPath, index=False)

  print(f"Saved similarities to {outputPath}")
