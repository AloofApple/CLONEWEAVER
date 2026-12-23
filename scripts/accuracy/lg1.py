import sys
from pathlib import Path

import numpy as np
import pandas as pd
from scipy.sparse import csr_matrix, hstack
from sklearn.linear_model import ElasticNet, Lasso, Ridge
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

  # unique substitutions counts / T
  xDiff = parseCounts(
    df["differenceTypes"], sizes, ids, scale=1.0
  )

  if interactions:
    poly = PolynomialFeatures(
      degree=2, interaction_only=True, include_bias=False
    )

    xDiff = poly.fit_transform(xDiff)
    featureNames = [
      f"diff:{n}" for n in poly.get_feature_names_out(nodeTypes)
    ]
  else:
    featureNames = [f"diff:{n}" for n in nodeTypes]

  return -xDiff, featureNames


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  fileCoef = dirResults / sys.argv[1]
  inputs = [
    dirResults / sys.argv[2],
    dirResults / sys.argv[3],
  ]

  with adt.open("r") as f:
    nodeTypes = [line.strip() for line in f if line.strip()]

  nodeToIdx = {node: i for i, node in enumerate(nodeTypes)}

  dfs = [pd.read_csv(path) for path in inputs]
  df = pd.concat(dfs, ignore_index=True)

  y = df["is_clone"].to_numpy(dtype=np.float64)
  x, featureNames = buildFeatures(df, nodeToIdx, nodeTypes)
  # y = 1 - differences
  # y = is_clone - 1
  yTrain = y - 1.0

  del df

  # reg = ElasticNet(
  #   alpha=1e-7,
  #   l1_ratio=0.0,
  #   fit_intercept=False,
  #   positive=True,
  # )

  reg = ElasticNet(
    alpha=1e-4,
    l1_ratio=0.5,
    fit_intercept=False,
    positive=True,
    max_iter=4000,
  )

  reg.fit(x, yTrain)

  importance = pd.DataFrame(
    {
      "node_type": featureNames,
      "weight": reg.coef_,
    }
  ).sort_values("weight", ascending=False)
  importance.to_csv(fileCoef, index=False)

  print(f"Saved coefficients to {fileCoef}")
