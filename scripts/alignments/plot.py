from pathlib import Path

import pandas as pd
import seaborn as sns
from matplotlib.lines import Line2D

################################################################
# CONFIG
################################################################

DATA_PATH = Path("data/plots/alignments.csv")
OUTPUT_DIR = Path("data/plots")
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

sns.set_theme(style="whitegrid")

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  df = pd.read_csv(DATA_PATH)
  df["beam_width_str"] = df["beam_width"].astype(str)

  strategies = ["LCSS", "LCSQ", "NWnogap", "NWnomis", "STM"]
  marker_sizes = {
    "LCSS": 8,
    "LCSQ": 8,
    "NWnogap": 8,
    "NWnomis": 16,
    "STM": 8,
  }

  grid = sns.relplot(
    data=df,
    x="beam_width_str",
    y="differences",
    hue="strategy",
    hue_order=strategies,
    col="beam_mode",
    kind="line",
    estimator="mean",
    errorbar=None,
    marker="o",
  )

  for ax in grid.axes.flat:
    for i, (line, strategy) in enumerate(
      zip(ax.lines, strategies)
    ):
      line.set_markersize(marker_sizes[strategy])
      line.set_markerfacecolor("none")
      line.set_markeredgecolor(line.get_color())
      line.set_markeredgewidth(1.5)
      line.set_zorder(2 + i)

  if "RANDOM" in grid.axes_dict:
    for line in grid.axes_dict["RANDOM"].lines:
      line.set_linestyle(":")

  assert grid.legend is not None
  for handle, strategy in zip(
    grid.legend.legend_handles, strategies
  ):
    if isinstance(handle, Line2D):
      handle.set_marker("o")
      handle.set_markersize(marker_sizes[strategy] * 0.7)
      handle.set_markerfacecolor("none")
      handle.set_markeredgecolor(handle.get_color())
      handle.set_markeredgewidth(1.5)

  grid.set(
    xlabel="Beam width",
    ylabel="Substitution size",
  )
  grid.set_titles("{col_name}")
  grid.savefig(OUTPUT_DIR / "alignments.png")
