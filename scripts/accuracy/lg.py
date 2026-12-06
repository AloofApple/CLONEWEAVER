from pathlib import Path

import numpy as np
import pandas as pd
from sklearn.linear_model import LinearRegression
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import PolynomialFeatures

################################################################
# CONFIG
################################################################

DIR_RESULTS = Path("data/output/accuracy")
INPUTS = [
  DIR_RESULTS / "U1false.csv",
  DIR_RESULTS / "U1true.csv",
]
ADT = Path("scripts/accuracy/ADT.txt")
FILE_COEF = Path("data/output/accuracy/coefficients.csv")
INTERACTIONS = True
PREFIX = "W2"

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

  steps = []
  if INTERACTIONS:
    steps.append(
      PolynomialFeatures(
        degree=2, interaction_only=True, include_bias=False
      )
    )
  steps.append(
    LinearRegression(fit_intercept=False, positive=True)
  )

  model = make_pipeline(*steps)
  model.fit(X, y)

  reg = model.named_steps["linearregression"]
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
