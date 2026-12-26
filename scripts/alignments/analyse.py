import re
from pathlib import Path

import pandas as pd
import seaborn as sns
from tqdm import tqdm

################################################################
# CONFIG
################################################################

INPUT_DIR = Path("data/output/alignments")
OUTPUT_DIR = Path("data/plots")
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

sns.set_theme(style="whitegrid")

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
  files = []

  for file in tqdm(
    list(INPUT_DIR.glob("*.csv")),
    desc="Loading alignments",
  ):
    match = re.fullmatch(
      r"(.+?)_(.+?)_a(\d+)_k(\d+)", file.stem
    )
    assert match

    strategy, beam_mode, _, k = match.groups()

    csv = pd.read_csv(file, skipinitialspace=True)
    csv.columns = csv.columns.str.strip()

    files.append(
      csv.assign(
        strategy=strategy,
        beam_mode=beam_mode,
        beam_width=int(k),
      )
    )

  df = pd.concat(files, ignore_index=True)

  # create diffferences relative to STM
  stm_baseline = df.loc[
    df["strategy"] == "STM",
    KEY_COLUMNS + ["beam_mode", "beam_width", "differences"],
  ].rename(columns={"differences": "stm_differences"})
  df = df.merge(
    stm_baseline,
    on=KEY_COLUMNS + ["beam_mode", "beam_width"],
    how="left",
  )
  df["diff_vs_stm"] = df["stm_differences"] - df["differences"]
  bestPerPair = df.groupby(KEY_COLUMNS)[
    "differences"
  ].transform("min")  # + ["beam_width"]
  df["diff_vs_best"] = df["differences"] - bestPerPair
  df = df.drop(columns=["stm_differences"])

  df = df.sort_values(
    ["strategy", "beam_mode", "beam_width"],
    ignore_index=True,
  )
  df.to_csv(OUTPUT_DIR / "alignments.csv", index=False)

  best_df = df.loc[df["beam_mode"] == "BEST"]
  max_row = best_df.loc[best_df["diff_vs_stm"].idxmax()]
  print(max_row.to_string())

  # get the best pairs that are the best than all others
  # in some row
  best_df = df.loc[df["beam_mode"] == "BEST"]
  beam_widths = pd.Series(best_df["beam_width"]).unique()

  for k in tqdm(beam_widths, desc="Processing"):
    subset = best_df.loc[best_df["beam_width"] == k]

    pivot = subset.pivot(
      index=KEY_COLUMNS,
      columns="strategy",
      values="differences",
    ).dropna()

    winners = pivot.eq(pivot.min(axis=1), axis=0)
    best = pivot.loc[winners.sum(axis=1) == 1].copy()
    best["best_strategy"] = best.idxmin(axis=1)

    top_per_strategy = [
      best.loc[best["best_strategy"] == strategy].nsmallest(
        3, strategy
      )
      for strategy in pivot.columns
    ]

    result = pd.concat(top_per_strategy).reset_index()
    result.columns.name = None

    result.to_csv(
      OUTPUT_DIR / f"best_alignments_k{k}.csv",
      index=False,
    )
