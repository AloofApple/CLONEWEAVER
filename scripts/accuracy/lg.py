from pathlib import Path

import numpy as np
import pandas as pd
from scipy.sparse import csr_matrix, hstack
from sklearn.linear_model import ElasticNet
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
INTERACTIONS = False


################################################################
# HELPERS
################################################################


def parse_counts(series, sizes, ids, scale=1.0):
  rows, cols, vals = [], [], []

  for row_idx, (entry, size) in enumerate(
    zip(series.fillna(""), sizes)
  ):
    if not entry:
      continue

    for nodeType in entry.strip(";").split(";"):
      node_str, count_str = nodeType.split(":")
      col_idx = ids.get(node_str)
      if col_idx is not None:
        rows.append(row_idx)
        cols.append(col_idx)
        vals.append(scale * int(count_str) / size)

  return csr_matrix(
    (vals, (rows, cols)), shape=(len(series), len(ids))
  )


def build_features(df, ids, node_types, interactions=False):
  sizes = (df["size1"] + df["size2"]).to_numpy(dtype=np.float64)

  X_shared = parse_counts(
    df["sharedTypes"], sizes, ids, scale=2.0
  )
  X_diff = parse_counts(
    df["differenceTypes"], sizes, ids, scale=1.0
  )

  if interactions:
    poly = PolynomialFeatures(
      degree=2, interaction_only=True, include_bias=False
    )
    X_shared = poly.fit_transform(X_shared)
    shared_names = [
      f"shared:{n}"
      for n in poly.get_feature_names_out(node_types)
    ]

    X_diff = poly.fit_transform(X_diff)
    diff_names = [
      f"diff:{n}"
      for n in poly.get_feature_names_out(node_types)
    ]
  else:
    shared_names = [f"shared:{n}" for n in node_types]
    diff_names = [f"diff:{n}" for n in node_types]

  # Shared positive diff penalty
  X = hstack([X_shared, -X_diff], format="csr")
  feature_names = shared_names + diff_names
  return X, feature_names


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with ADT.open("r") as f:
    node_types = [line.strip() for line in f if line.strip()]

  node_to_idx = {node: i for i, node in enumerate(node_types)}

  dfs = [pd.read_csv(path) for path in INPUTS]
  df = pd.concat(dfs, ignore_index=True)

  # Regress is_clone = X_shared * w_shared - X_diff * w_diff
  y = df["is_clone"].to_numpy(dtype=np.float64)
  X, feature_names = build_features(
    df, node_to_idx, node_types, interactions=INTERACTIONS
  )
  del df

  reg = ElasticNet(
    alpha=1e-7,
    l1_ratio=0.0,
    fit_intercept=False,
    positive=True,
  )
  reg.fit(X, y)

  signed_coefs = np.where(
    [name.startswith("diff:") for name in feature_names],
    -reg.coef_,
    reg.coef_,
  )

  importance = pd.DataFrame(
    {
      "node_type": feature_names,
      "weight": reg.coef_,
      "signed_effect": signed_coefs,
    }
  ).sort_values("weight", ascending=False)

  importance.to_csv(FILE_COEF, index=False)
