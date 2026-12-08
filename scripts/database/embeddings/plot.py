#!/usr/bin/env python3

import json
from pathlib import Path

import duckdb as db
import matplotlib.pyplot as plt
import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics import roc_auc_score, roc_curve
from sklearn.preprocessing import normalize

################################################################
# CONFIG
################################################################

DIR_DB = Path("data/_dbs/hpc.duckdb")
DIR_JSON = Path("data/functions.json")
DIR_PLOT = Path("data/plots/roc.png")

################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with open(DIR_JSON, encoding="utf-8") as f:
    codeById = json.load(f)

  with db.connect(str(DIR_DB), read_only=True) as con:
    data = con.execute(  # SQL
      """
        SELECT FUNCTION_ID, FUNCTIONALITY_ID,
          CODERANKEMBED, CODESAGE, JINA
        FROM hpc.main.EMBEDDINGS
        WHERE
          CODERANKEMBED IS NOT NULL AND CODESAGE IS NOT NULL
          AND JINA IS NOT NULL
      """
    ).fetchnumpy()

  texts = [codeById[str(fid)] for fid in data["FUNCTION_ID"]]
  funcGroups = data["FUNCTIONALITY_ID"]
  print(funcGroups[:5])

  embeddings = {
    "TF-IDF": TfidfVectorizer().fit_transform(texts),
    "CODERANKEMBED": normalize(
      np.vstack(data["CODERANKEMBED"].tolist())
    ),
    "CODESAGE": normalize(np.vstack(data["CODESAGE"].tolist())),
    "JINA": normalize(np.vstack(data["JINA"].tolist())),
  }

  # upper triangle each method
  triuI, triuJ = np.triu_indices(len(funcGroups), k=1)
  yTrue = funcGroups[triuI] == funcGroups[triuJ]

  fig, ax = plt.subplots(figsize=(8, 6))

  for name, mat in embeddings.items():
    sim = mat @ mat.T
    if name == "TF-IDF":
      sim = sim.toarray()

    yScores = sim[triuI, triuJ]
    fpr, tpr, _ = roc_curve(yTrue, yScores)
    rocAuc = roc_auc_score(yTrue, yScores)

    print(f"{name}: {rocAuc:.4f}")
    ax.plot(fpr, tpr, label=f"{name} (AUC = {rocAuc:.4f})")

  ax.set_title("ROC Curve")
  ax.set_xlabel("False Positive Rate")
  ax.set_ylabel("True Positive Rate")
  ax.set_xlim(0.0, 1.0)
  ax.set_ylim(0.0, 1.02)
  ax.grid(True, alpha=0.25)
  ax.legend(loc="lower right")
  fig.tight_layout()
  fig.savefig(DIR_PLOT, dpi=300)

  print(f"Saved {DIR_PLOT}")
