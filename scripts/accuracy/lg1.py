import sys
from pathlib import Path

import numpy as np
import pandas as pd
from scipy.sparse import csr_matrix, hstack
from sklearn.linear_model import ElasticNet, Lasso, Ridge
from sklearn.metrics import (
  average_precision_score,
  f1_score,
  roc_auc_score,
)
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


def parseCounts(df, ids):
  rows, cols, vals = [], [], []

  known = np.zeros(len(df))

  for rowIdx, entry in enumerate(
    df["differenceTypes"].fillna("")
  ):
    for nodeType in entry.strip(";").split(";"):
      nodeStr, countStr = nodeType.rsplit(":", 1)
      colIdx = ids.get(nodeStr)
      if colIdx is not None:
        rows.append(rowIdx)
        cols.append(colIdx)
        vals.append(float(countStr))
        known[rowIdx] += int(countStr)

  counts = csr_matrix(
    (vals, (rows, cols)), shape=(len(df), len(ids))
  )

  rest = df["differences"].to_numpy(dtype=np.float64) - known

  return counts, rest


def loadSplit(paths, nodeToIdx):
  df = pd.concat(
    [pd.read_csv(dirResults / p) for p in paths],
    ignore_index=True,
  )

  y = df["is_clone"].to_numpy(dtype=np.float64)
  sizes = (df["size1"] + df["size2"]).to_numpy(dtype=np.float64)
  counts, rest = parseCounts(df, nodeToIdx)

  inverseSizes = (1.0 / sizes).reshape(-1, 1)
  x = counts.multiply(inverseSizes).tocsr()

  return x, rest / sizes, y


def evaluate(weights, xVal, restVal, yValRaw):
  valSim = 1.0 - restVal - xVal.dot(weights)
  return average_precision_score(yValRaw, valSim)


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  fileCoef = dirResults / sys.argv[1]
  trainInputs = [sys.argv[2], sys.argv[3]]
  valInputs = [sys.argv[4], sys.argv[5]]

  with adt.open("r") as f:
    nodeTypes = [line.strip() for line in f if line.strip()]
  nodeToIdx = {node: i for i, node in enumerate(nodeTypes)}

  xTrain, restTrain, yTrainRaw = loadSplit(
    trainInputs, nodeToIdx
  )
  xVal, restVal, yValRaw = loadSplit(valInputs, nodeToIdx)

  # yTrainRaw = 1 - restTrain - (xTrain  weights)
  # yTrainRaw - 1 + restTrain = (-xTrain)  weights
  regFeatures = -xTrain
  regTarget = yTrainRaw - 1.0 + restTrain

  diffTotals = np.asarray(xTrain.sum(axis=0)).ravel()
  unseen = diffTotals == 0

  alphas = [1e-6, 1e-5, 1e-4, 1e-3, 1e-2]
  l1Ratios = [0.0, 0.25, 0.5, 0.75, 1.0]

  best = {
    "ap": -1.0,
    "alpha": None,
    "l1Ratio": None,
    "weights": None,
  }

  ap = evaluate(np.ones(len(nodeTypes)), xVal, restVal, yValRaw)
  print("untrained", ap)

  for alpha in alphas:
    for l1Ratio in l1Ratios:
      reg = ElasticNet(
        alpha=alpha,
        l1_ratio=l1Ratio,
        fit_intercept=False,
        positive=True,
        max_iter=4000,
      )
      reg.fit(regFeatures, regTarget)
      weights = np.where(unseen, 1.0, reg.coef_)

      ap = evaluate(weights, xVal, restVal, yValRaw)
      nonZero = int(np.sum(weights > 0))
      print(alpha, l1Ratio, ap, nonZero)

      if ap > best["ap"]:
        best.update(
          {
            "ap": ap,
            "alpha": alpha,
            "l1Ratio": l1Ratio,
            "weights": weights,
          }
        )

    print("best:", best["alpha"], best["l1Ratio"], best["ap"])

    importance = pd.DataFrame(
      {
        "node_type": [f"diff:{n}" for n in nodeTypes],
        "weight": best["weights"],
      }
    ).sort_values("weight", ascending=False)
    importance.to_csv(fileCoef, index=False)
    print("saved:", fileCoef)
