from pathlib import Path

import numpy as np
import pandas as pd
from scipy.stats import binomtest

################################################################
# CONFIG
################################################################

INPUT_FILE = Path("data/plots/alignments.csv")
OUTPUT_FILE = Path("data/plots/signtest.csv")
BESTSTRAT = "STM"

KEY_COLUMNS = [
  "folder1",
  "id1",
  "start1",
  "end1",
  "folder2",
  "id2",
  "start2",
  "end2",
]

################################################################
# HELPERS
################################################################


def sign_test(stm, other):
  diff = (stm - other).to_numpy()
  wins = int(np.sum(diff < 0))
  losses = int(np.sum(diff > 0))
  ties = int(np.sum(diff == 0))
  n = wins + losses

  if n == 0:
    return np.nan, np.nan, wins, losses, ties, n

  res = binomtest(wins, n=n, p=0.5, alternative="greater")
  win_ratio = wins / n

  return (
    float(res.pvalue),
    float(win_ratio),
    wins,
    losses,
    ties,
    n,
  )


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  df = pd.read_csv(INPUT_FILE)
  df = df.loc[df["beam_mode"] == "BEST"]
  beam_widths = df["beam_width"].unique()
  results = []

  for k in beam_widths:
    subset = df.loc[df["beam_width"] == k]

    pivot = subset.pivot(
      index=KEY_COLUMNS,
      columns="strategy",
      values="differences",
    ).dropna()

    for strategy in pivot.columns:
      if strategy == BESTSTRAT:
        continue

      stm = pivot[BESTSTRAT]
      other = pivot[strategy]

      p_value, win_ratio, wins, losses, ties, n = sign_test(
        stm,
        other,
      )

      results.append(
        {
          "beam_width": k,
          "strategy": strategy,
          "median_STM": stm.median(),
          "median_strategy": other.median(),
          "p_value": p_value,
          "win_ratio": win_ratio,
          "wins": wins,
          "losses": losses,
          "ties": ties,
          "n_nonzero": n,
        }
      )

  results = pd.DataFrame(results)
  results.to_csv(OUTPUT_FILE, index=False)
  print(results.to_string(index=False))
