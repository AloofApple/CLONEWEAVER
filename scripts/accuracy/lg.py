import re
from pathlib import Path

import numpy as np
import pandas as pd
from scipy.optimize import lsq_linear

INPUTS = [
  Path("data/output/accuracy/U1false.csv"),
  Path("data/output/accuracy/U1true.csv"),
]
ADT = Path("scripts/accuracy/ADT.txt")
OUTPUT = Path("data/output/accuracy/coefficients.csv")
PATTERN = re.compile(r"([^;:]+):(\d+)")

if __name__ == "__main__":
  df = pd.concat(
    (pd.read_csv(path) for path in INPUTS), ignore_index=True
  )

  with ADT.open("r") as f:
    node_types = [line.strip() for line in f if line.strip()]

  node_to_idx = {node: i for i, node in enumerate(node_types)}

  # Target 1 - is_clone
  y = 1 - df["is_clone"].to_numpy(dtype=np.float64)

  # Features count / (size1 + size2)
  sizes = (df["size1"] + df["size2"]).to_numpy(dtype=np.float64)
  X = np.zeros((len(df), len(node_types)), dtype=np.float64)
  for row_idx, (value, size) in enumerate(
    zip(df["differenceTypes"].fillna(""), sizes)
  ):
    if value:
      for node, count in PATTERN.findall(value):
        idx = node_to_idx.get(node)
        if idx is not None:
          X[row_idx, idx] = int(count) / size

  result = lsq_linear(X, y, bounds=(0.0, 1.0))

  importance = pd.DataFrame(
    {
      "node_type": node_types,
      "coefficient": result.x,
    }
  ).sort_values("coefficient", ascending=False)

  print(importance.to_string(index=False))
  importance.to_csv(OUTPUT, index=False)
