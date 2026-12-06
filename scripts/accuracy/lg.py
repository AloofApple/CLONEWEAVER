from pathlib import Path

import numpy as np
import pandas as pd
from sklearn.linear_model import LinearRegression

################################################################
# CONFIG
################################################################

INPUTS = [
  Path("data/output/accuracy/cloneweaver/U1false.csv"),
  Path("data/output/accuracy/cloneweaver/U1true.csv"),
]
ADT = Path("scripts/accuracy/ADT.txt")
FILE_COEF = Path("data/output/accuracy/coefficients.csv")

################################################################
# HELPERS
################################################################


def features(df, ids):
  sizes = (df["size1"] + df["size2"]).to_numpy(dtype=np.float64)
  X = np.zeros((len(df), len(ids)), dtype=np.float64)

  for row_idx, (differences, size) in enumerate(
    zip(df["differenceTypes"].fillna(""), sizes)
  ):
    if not differences:
      continue

    for nodeType in differences.strip(";").split(";"):
      node_str, count_str = nodeType.split(":")
      X[row_idx, ids.get(node_str)] = int(count_str) / size

  return X 


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with ADT.open("r") as f:
    node_types = [line.strip() for line in f if line.strip()]

  node_to_idx = {node: i for i, node in enumerate(node_types)}

  dfs = [pd.read_csv(path) for path in INPUTS]
  df = pd.concat(dfs, ignore_index=True)

  # Regress 1 - is_clone = X * coeffs
  y = 1.0 - df["is_clone"].to_numpy(dtype=np.float64)
  X = features(df, node_to_idx)

  model = LinearRegression(fit_intercept=False, positive=True)
  model.fit(X, y)
  coeffs = model.coef_

  importance = pd.DataFrame(
    {
      "node_type": node_types,
      "coefficient": coeffs,
    }
  ).sort_values("coefficient", ascending=False)

  print(importance.to_string(index=False))
  importance.to_csv(FILE_COEF, index=False)

  # Save
  for dirInp, df in zip(INPUTS, dfs):
    X = features(df, node_to_idx)
    dfOut = df.drop(columns=["differenceTypes"]).copy()
    dfOut["similarity"] = np.clip(1.0 - (X @ coeffs), 0.0, 1.0)
    dirOut = dirInp.with_name(f"W1{dirInp.name}")
    dfOut.to_csv(dirOut, index=False)
    print(f"Saved {dirOut}")
