import sys
from pathlib import Path

import pandas as pd

################################################################
# CONFIG
################################################################

dirResults = Path("data/output/accuracy")

################################################################
# HELPERS
################################################################


def rowScore(entry, differences, size, coefMap, prefix):
  total = float(differences)

  if entry:
    for nodeType in entry.strip(";").split(";"):
      nodeStr, countStr = nodeType.rsplit(":", 1)
      weight = coefMap.get(f"{prefix}:{nodeStr}")

      if weight is not None:
        total += int(countStr) * (weight - 1.0)

  return total / size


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
  targetCsv = dirResults / sys.argv[1]
  fileCoef = dirResults / sys.argv[2]
  outputPath = dirResults / sys.argv[3]

  coefDf = pd.read_csv(fileCoef)

  coefMap = dict(zip(coefDf["node_type"], coefDf["weight"]))

  df = pd.read_csv(targetCsv)
  sizes = (df["size1"] + df["size2"]).astype(float)

  # Weighted unique difference penalty: Wd / T
  diffScores = [
    rowScore(entry, differences, size, coefMap, "diff")
    for entry, differences, size in zip(
      df["differenceTypes"].fillna(""), df["differences"], sizes
    )
  ]

  # sim = 1 - wd / T
  df["similarity"] = [
    round(1.0 - d, 4) if size > 0 else 0.0
    for d, size in zip(diffScores, sizes)
  ]

  df = df.drop(columns=["differenceTypes"])

  df.to_csv(outputPath, index=False)

  print(f"Saved to {outputPath}")
