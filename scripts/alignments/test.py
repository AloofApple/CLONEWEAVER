from pathlib import Path

import pandas as pd
from scipy.stats import wilcoxon

################################################################
# CONFIG
################################################################

INPUT_FILE = Path("data/plots/alignments.csv")
OUTPUT_DIR = Path("data/plots/wilcoxon.csv")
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

    # print(pivot.head())

    for strategy in pivot.columns:
      if strategy == BESTSTRAT:
        continue

      stm = pivot[BESTSTRAT]
      other = pivot[strategy]

      statistic, p_value = wilcoxon(
        stm,  # STM
        other,  # - Other
        alternative="less",  # D < 0
      )

      results.append(
        {
          "beam_width": k,
          "strategy": strategy,
          "median_STM": stm.median(),
          "median_strategy": other.median(),
          "p_value": p_value,
        }
      )

  results = pd.DataFrame(results)

  results.to_csv(OUTPUT_DIR, index=False)

  print(results.to_string(index=False))
