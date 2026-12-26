from pathlib import Path

import pandas as pd
import seaborn as sns
from matplotlib.lines import Line2D

################################################################
# CONFIG
################################################################

DIR_DATA = Path("data/plots/alignments.csv")
DIR_OUT = Path("data/plots")
DIR_OUT.mkdir(parents=True, exist_ok=True)

sns.set_theme(style="whitegrid")

################################################################
# HELPERS
################################################################


def makePlot(
  df,
  yCol,
  yLabel,
  strats,
  pal,
  markerSizes,
  dirOut,
  errorBar=None,
):
  plot = sns.relplot(
    data=df,
    x="beam_width_str",
    y=yCol,
    hue="strategy",
    hue_order=strats,
    palette=pal,
    col="beam_mode",
    kind="line",
    estimator="median",
    errorbar=errorBar,
    marker="o",
  )

  for ax in plot.axes.flat:
    lines = [l for l in ax.lines if l.get_linestyle() != "--"]
    for i, (line, s) in enumerate(zip(lines, strats)):
      line.set_markersize(markerSizes[s])
      line.set_markerfacecolor("none")
      line.set_markeredgecolor(line.get_color())
      line.set_markeredgewidth(1.5)
      line.set_zorder(2 + i)

  if "RANDOM" in plot.axes_dict:
    for line in plot.axes_dict["RANDOM"].lines:
      if line.get_linestyle() != "--":
        line.set_linestyle(":")

  assert plot.legend is not None
  for h, s in zip(plot.legend.legend_handles, strats):
    if isinstance(h, Line2D):
      h.set_marker("o")
      h.set_markersize(markerSizes[s] * 0.7)
      h.set_markerfacecolor("none")
      h.set_markeredgecolor(h.get_color())
      h.set_markeredgewidth(1.5)

  plot.set(
    xlabel="Beam Width",
    ylabel=yLabel,
  )
  plot.set_titles("{col_name}")
  plot.savefig(dirOut)


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  df = pd.read_csv(DIR_DATA)
  df["beam_width_str"] = df["beam_width"].astype(str)

  df["differences_norm"] = df["differences"]
  df["diff_vs_stm_norm"] = df["diff_vs_best"]

  strats = ["LCSS", "LCSQ", "NW11", "NW01", "STM"]
  othStrategies = [s for s in strats if s != "STM"]

  palette = dict(
    zip(strats, sns.color_palette(n_colors=len(strats)))
  )

  markerSizes = {
    "LCSS": 8,
    "LCSQ": 8,
    "NW11": 8,
    "NW01": 8,
    "STM": 8,
  }

  makePlot(
    df=df,
    yCol="differences",
    yLabel="Substitution size",
    strats=strats,
    pal=palette,
    markerSizes=markerSizes,
    # errorBar=("pi", 50),
    dirOut=DIR_OUT / "alignments.png",
  )

  makePlot(
    df=df.loc[df["strategy"] != "STM"],
    yCol="diff_vs_stm",
    yLabel="Substitution size difference (STM − other)",
    strats=othStrategies,
    pal=palette,
    markerSizes=markerSizes,
    dirOut=DIR_OUT / "alignments_stm.png",
    errorBar=("pi", 50),
  )
