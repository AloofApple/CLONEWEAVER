from pathlib import Path

import numpy as np
import pandas as pd
from scipy.sparse import csr_matrix
from sklearn.linear_model import ElasticNet, LinearRegression
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import PolynomialFeatures

################################################################
# CONFIG
################################################################

DIR_RESULTS = Path("data/output/accuracy")
INPUTS = [
  DIR_RESULTS / "CWU1false.csv",
  DIR_RESULTS / "CWU1true.csv",
]
ADT = Path("scripts/accuracy/ADT.txt")
PREFIX = "W2"
FILE_COEF = Path(f"data/output/accuracy/{PREFIX}_coeffs.csv")
INTERACTIONS = True


################################################################
# HELPERS
################################################################


def features(df, ids):
  sizes = (df["size1"] + df["size2"]).to_numpy(dtype=np.float64)
  # X = np.zeros((len(df), len(ids)), dtype=np.float64)

  rows, cols, vals = [], [], []

  for row_idx, (differences, size) in enumerate(
    zip(df["differenceTypes"].fillna(""), sizes)
  ):
    if not differences:
      continue

    for nodeType in differences.strip(";").split(";"):
      node_str, count_str = nodeType.split(":")
      col_idx = ids.get(node_str)
      if col_idx is not None:
        rows.append(row_idx)
        cols.append(col_idx)
        vals.append(int(count_str) / size)
  
  # 0 (node1) 1 (node2) 2 (node3) 3 (node4) 4
  # 4         4         7         7         0
  # 10        10        10        10        10      
  return csr_matrix(
    (vals, (rows, cols)), shape=(len(df), len(ids))
  )


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with ADT.open("r") as f:
    node_types = [line.strip() for line in f if line.strip()]

  node_to_idx = {node: i for i, node in enumerate(node_types)}

  dfs = [pd.read_csv(path) for path in INPUTS]
  df = pd.concat(dfs, ignore_index=True)

  # Regress 1 - is_clone = X * coeffs + ( X^2 * coeffs )
  y = 1.0 - df["is_clone"].to_numpy(dtype=np.float64)
  X = features(df, node_to_idx)
  del df

  steps = []
  if INTERACTIONS:
    steps.append(
      PolynomialFeatures(
        degree=2, interaction_only=True, include_bias=False
      )
    )
  steps.append(
    # LinearRegression(fit_intercept=False, positive=True)
    ElasticNet(
      alpha=1e-7,
      l1_ratio=0.0,
      fit_intercept=False,
      positive=True,
    )
  )

  model = make_pipeline(*steps)

  model.fit(X, y)

  # reg = model.named_steps["linearregression"]
  reg = model.named_steps["elasticnet"]
  if INTERACTIONS:
    feature_names = model.named_steps[
      "polynomialfeatures"
    ].get_feature_names_out(node_types)
  else:
    feature_names = node_types

  importance = pd.DataFrame(
    {
      "node_type": feature_names,
      "coefficient": reg.coef_,
    }
  ).sort_values("coefficient", ascending=False)

  importance.to_csv(FILE_COEF, index=False)

  # Save
  for dirInp, df in zip(INPUTS, dfs):
    X = features(df, node_to_idx)
    dfOut = df.drop(columns=["differenceTypes"]).copy()
    dfOut["similarity"] = np.clip(
      1.0 - model.predict(X), 0.0, 1.0
    )
    dirOut = dirInp.with_name(f"{PREFIX}{dirInp.name}")
    dfOut.to_csv(dirOut, index=False)
    print(f"Saved {dirOut}")
