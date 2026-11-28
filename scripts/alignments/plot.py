from pathlib import Path

import matplotlib.pyplot as plt
import pandas as pd
import seaborn as sns
from natsort import natsorted

################################################################
# CONFIG
################################################################

OUTPUT_DIR = Path("data/plots")
INPUT_DIR = Path("data/output/alignments")
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

PAIR_COLS = [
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


def save_boxplot(
  frame: pd.DataFrame,
  value_col: str,
  title: str,
  filename: str,
) -> None:
  plot_data = frame.melt(
    var_name="Strategy",
    value_name=value_col,
  )
  plot_data["Family"] = plot_data["Strategy"].str.extract(
    r"([a-zA-Z]+)"
  )

  plt.figure(figsize=(10, 16))
  sns.boxplot(
    data=plot_data,
    x=value_col,
    y="Strategy",
    hue="Family",
    dodge=False,
    showfliers=False,
  )
  plt.title(title)
  plt.xlabel(value_col)
  plt.ylabel("Alignment strategy")
  plt.legend(title="Alignment strategy")
  plt.tight_layout()
  plt.savefig(OUTPUT_DIR / filename)
  plt.close()


################################################################
# SCRIPT
################################################################

data = {}

for file in natsorted(INPUT_DIR.glob("*.csv")):
  data[file.stem] = (
    pd.read_csv(file)
    .rename(columns=str.strip)
    .set_index(PAIR_COLS)["differences"]
  )

df = pd.DataFrame(data)

means = df.mean()
best = means.idxmin()

print(f"{best} (mean={means[best]:.4f})")

save_boxplot(
  frame=df,
  value_col="Substitution size",
  title="Substitution size across alignment strategies",
  filename="boxplot_raw.png",
)

differences = df.subtract(df[best], axis=0)
save_boxplot(
  frame=differences,
  value_col="Difference in substitution size",
  title=f"Substitution size difference relative to {best}",
  filename="boxplot_diff.png",
)
