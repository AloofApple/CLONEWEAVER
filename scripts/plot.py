from pathlib import Path

import matplotlib.pyplot as plt
import pandas as pd
import seaborn as sns

################################################################
# CONFIG
################################################################

OUTPUT_DIR = Path(__file__).resolve().parent
INPUT_DIR = Path("data/output/alignments")
PLOTS_DIR = OUTPUT_DIR / "plots"
PLOTS_DIR.mkdir(parents=True, exist_ok=True)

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
# SCRIPT
################################################################

data = {}

for file in sorted(INPUT_DIR.glob("*.csv")):
    data[file.stem] = pd.read_csv(file).set_index(PAIR_COLS)["differences"]

df = pd.DataFrame(data)

means = df.mean()
best = means.idxmin()

print(f"{best} (mean={means[best]:.4f})")

differences = df.subtract(df[best], axis=0)
plot_data = differences.melt(
  var_name="Strategy",
  value_name="Difference in substitution size",
)

plot_data["Family"] = plot_data["Strategy"].str.extract(
  r"([a-zA-Z]+)"
)

plt.figure(figsize=(10, 6))
sns.boxplot(
  data=plot_data,
  x="Difference in substitution size",
  y="Strategy",
  hue="Family",
  dodge=False,
  showfliers=False,
)

plt.title(f"Substitution size difference relative to {best}")
plt.xlabel("Difference in substitution size")
plt.ylabel("Alignment strategy")
plt.legend(title="Alignment strategy")
plt.tight_layout()

plt.savefig(PLOTS_DIR / "boxplot.png")
