from pathlib import Path

import numpy as np
import pandas as pd
from scipy.sparse import csr_matrix, hstack
from sklearn.linear_model import ElasticNet
from sklearn.preprocessing import PolynomialFeatures

################################################################
# CONFIG
################################################################

dirResults = Path("data/output/accuracy")
inputs = [
  dirResults / "U1trainfalse.csv",
  dirResults / "U1traintrue.csv",
]
adt = Path("scripts/accuracy/ADT.txt")
prefix = "W1"
fileCoef = Path(f"data/output/accuracy/{prefix}_coeffs.csv")
interactions = False


################################################################
# HELPERS
################################################################


def parseCounts(series, sizes, ids, scale=1.0):
  rows, cols, vals = [], [], []

  for rowIdx, (entry, size) in enumerate(
    zip(series.fillna(""), sizes)
  ):
    if not entry:
      continue

    for nodeType in entry.strip(";").split(";"):
      nodeStr, countStr = nodeType.split(":")
      colIdx = ids.get(nodeStr)

      if colIdx is not None:
        rows.append(rowIdx)
        cols.append(colIdx)
        vals.append(scale * int(countStr) / size)

  return csr_matrix(
    (vals, (rows, cols)), shape=(len(series), len(ids))
  )


def buildFeatures(df, ids, nodeTypes, interactions=False):
  sizes = (df["size1"] + df["size2"]).to_numpy(dtype=np.float64)

  # Shared nodes: 2 * counts / T
  xShared = parseCounts(
    df["sharedTypes"], sizes, ids, scale=2.0
  )

  # Unique substitutions: counts / T
  xDiff = parseCounts(
    df["differenceTypes"], sizes, ids, scale=1.0
  )

  # Unweighted generalized size: g / T
  gOverT = np.asarray(xShared.sum(axis=1)).ravel() / 2.0

  if interactions:
    poly = PolynomialFeatures(
      degree=2, interaction_only=True, include_bias=False
    )

    xShared = poly.fit_transform(xShared)
    sharedNames = [
      f"shared:{n}"
      for n in poly.get_feature_names_out(nodeTypes)
    ]

    xDiff = poly.fit_transform(xDiff)
    diffNames = [
      f"diff:{n}" for n in poly.get_feature_names_out(nodeTypes)
    ]
  else:
    sharedNames = [f"shared:{n}" for n in nodeTypes]
    diffNames = [f"diff:{n}" for n in nodeTypes]

  # Shared positive contribution, negative difference contribution.
  x = hstack([xShared, -xDiff], format="csr")

  featureNames = sharedNames + diffNames

  return x, featureNames, gOverT


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with adt.open("r") as f:
    nodeTypes = [line.strip() for line in f if line.strip()]

  nodeToIdx = {node: i for i, node in enumerate(nodeTypes)}

  for path in inputs:
    print(f"\nReading: {path.resolve()}")
    temp = pd.read_csv(path)
    print(temp.columns.tolist())

  dfs = [pd.read_csv(path) for path in inputs]
  df = pd.concat(dfs, ignore_index=True)

  # Original clone labels.
  y = df["is_clone"].to_numpy(dtype=np.float64)

  # Build features and obtain g/T.
  x, featureNames, gOverT = buildFeatures(
    df, nodeToIdx, nodeTypes, interactions=interactions
  )

  # yTrain = is_clone - 1 + 2g/T
  yTrain = y - 1.0 + 2.0 * gOverT

  del df

  reg = ElasticNet(
    alpha=1e-7,
    l1_ratio=0.0,
    fit_intercept=False,
    positive=True,
  )

  reg.fit(x, yTrain)

  # Restore negative signs for difference weights.
  signedCoefs = np.where(
    [name.startswith("diff:") for name in featureNames],
    -reg.coef_,
    reg.coef_,
  )

  importance = pd.DataFrame(
    {
      "node_type": featureNames,
      "weight": reg.coef_,
      "signed_effect": signedCoefs,
    }
  ).sort_values("weight", ascending=False)

  importance.to_csv(fileCoef, index=False)

  print(f"Saved coefficients to {fileCoef}")
