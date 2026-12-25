#!/usr/bin/env python3

import sys
from pathlib import Path

import duckdb
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
import seaborn as sns

################################################################
# CONFIG
################################################################

DIR_DB = Path("data/_dbs/hpc.duckdb")
DIR_RESULTS = Path("data/output/accuracy")
DIR_PLOTS = Path("data/plots")
DIR_TMP = Path("data/_tmp_duckdb")

TABLE_TRUE = 'hpc.main."CLONESTRUE"'
TABLE_FALSE = 'hpc.main."CLONESFALSE"'
TABLE_CONS_FALSE = 'hpc.main."CLONESCONSFALSE"'

MAX_LINES_OFF = 2  # NiCad has a differnet way annotations
TARGET_PRECISIONS = [100, 98]


################################################################
# HELPERS
################################################################


def loadTruth(con, consistent):
  con.execute(  # SQL
    """
    CREATE TEMP TABLE trueclones AS
    SELECT
      ROW_NUMBER() OVER () AS truthId,
      FUNCTION_ID_ONE AS idOne,
      START_ONE AS startOne, END_ONE AS endOne,
      FUNCTION_ID_TWO AS idTwo,
      START_TWO AS startTwo, END_TWO AS endTwo,
      FUNCTIONALITY_ID::VARCHAR AS funcId,
      SYNTACTIC_TYPE::INTEGER AS synType
    FROM hpc.main.CLONESTRUE
    WHERE REDUNDANT IS FALSE
    """
  )

  if consistent:
    source = "hpc.main.CLONESCONSFALSE"
  else:
    source = "hpc.main.CLONESFALSE WHERE REDUNDANT IS FALSE"

  con.execute(  # SQL
    f"""
    CREATE TEMP TABLE falseclones AS
    SELECT
      FUNCTION_ID_ONE AS idOne,
      START_ONE AS startOne, END_ONE AS endOne,
      FUNCTION_ID_TWO AS idTwo,
      START_TWO AS startTwo, END_TWO AS endTwo
    FROM {source}
    """
  )


def loadPredictions(con, table, file, truth):
  if file.suffix.lower() == ".tsv":
    con.execute(  # SQL
      f"""
      CREATE TEMP TABLE {table} AS
      WITH preds AS (
        SELECT
          LEAST(column0::BIGINT, column1::BIGINT) AS idOne,
          GREATEST(column0::BIGINT, column1::BIGINT) AS idTwo,
          ROUND(column2::DOUBLE, 2) AS similarity
        FROM read_csv(?, delim='\t', header=false)
      ),
      lines AS (
        SELECT DISTINCT
          idOne, startOne, endOne, idTwo, startTwo, endTwo
        FROM {truth}
      )
      SELECT
        idOne, startOne, endOne, idTwo, startTwo, endTwo,
        similarity
      FROM preds JOIN lines USING (idOne, idTwo)
      """,
      [str(file)],
    )
  else:
    con.execute(  # SQL
      f"""
      CREATE TEMP TABLE {table} AS
      SELECT
        LEAST(id1, id2) AS idOne,
        IF(id1 <= id2, start1, start2) AS startOne,
        IF(id1 <= id2, end1, end2) AS endOne,
        GREATEST(id1, id2) AS idTwo,
        IF(id1 <= id2, start2, start1) AS startTwo,
        IF(id1 <= id2, end2, end1) AS endTwo,
        ROUND(similarity::DOUBLE, 2) AS similarity
      FROM read_csv(?)
      """,
      [str(file)],
    )


def matchPredictions(con):
  con.execute(  # SQL
    f"""
    CREATE TEMP MACRO isClose(a, b) AS
      ABS(a - b) <= {MAX_LINES_OFF};

    CREATE TEMP TABLE matches AS
    SELECT p.*, TRUE AS isClone, c.funcId, c.truthId, c.synType
    FROM predstrue p
    JOIN trueclones c ON
      p.idOne = c.idOne AND p.idTwo = c.idTwo AND
      isClose(p.startOne, c.startOne) AND
      isClose(p.endOne, c.endOne) AND
      isClose(p.startTwo, c.startTwo) AND
      isClose(p.endTwo, c.endTwo)
    QUALIFY ROW_NUMBER() OVER (
      PARTITION BY c.truthId
      ORDER BY
        ABS(p.startOne - c.startOne) +
        ABS(p.endOne - c.endOne) +
        ABS(p.startTwo - c.startTwo) +
        ABS(p.endTwo - c.endTwo),
        p.similarity DESC
    ) = 1

    UNION ALL

    SELECT p.*, FALSE AS isClone, NULL, NULL, NULL
    FROM predsfalse p
    WHERE EXISTS (
      SELECT 1 FROM falseclones c
      WHERE
        p.idOne = c.idOne AND p.idTwo = c.idTwo AND
        isClose(p.startOne, c.startOne) AND
        isClose(p.endOne, c.endOne) AND
        isClose(p.startTwo, c.startTwo) AND
        isClose(p.endTwo, c.endTwo)
    );
    """
  )


def printMatched(con):
  for table, isClone in [
    ("trueclones", True),
    ("falseclones", False),
  ]:
    total = con.execute(
      f"SELECT COUNT(*) FROM {table}"
    ).fetchone()[0]
    matched = con.execute(
      "SELECT COUNT(*) FROM matches WHERE isClone = ?",
      [isClone],
    ).fetchone()[0]
    print(f"Matched {matched} of {total} {table}")


def precisionRecall(con):
  totalClones = con.execute(
    "SELECT COUNT(*) FROM trueclones"
  ).fetchone()[0]

  pr = (
    con.execute(  # SQL
      """
      SELECT
        similarity AS threshold,
        COUNT(*) FILTER (WHERE isClone) AS tpStep,
        COUNT(*) FILTER (WHERE NOT isClone) AS fpStep
      FROM matches
      GROUP BY similarity
      ORDER BY threshold DESC
      """
    )
    .df()
    .set_index("threshold")
  )

  pr["tp"] = pr["tpStep"].cumsum()
  pr["fp"] = pr["fpStep"].cumsum()
  pr["precision"] = pr["tp"] / (pr["tp"] + pr["fp"])
  pr["recall"] = pr["tp"] / totalClones
  pr["f1"] = (
    2
    * pr["precision"]
    * pr["recall"]
    / (pr["precision"] + pr["recall"])
  ).fillna(0)
  return pr


def recallPerType(con, threshold):
  return (
    con.execute(  # SQL
      """
      WITH detected AS (
        SELECT
          t.funcId,
          t.synType,
          (m.truthId IS NOT NULL)::INTEGER AS found
        FROM trueclones t
        LEFT JOIN matches m ON
          t.truthId = m.truthId AND m.similarity >= ?
      ),
      micro AS (
        SELECT
          AVG(found) AS total,
          AVG(found) FILTER (WHERE synType = 1) AS t1,
          AVG(found) FILTER (WHERE synType = 2) AS t2,
          AVG(found) FILTER (WHERE synType = 3) AS t3
        FROM detected
      ),
      perFunc AS (
        SELECT
          AVG(found) AS total,
          AVG(found) FILTER (WHERE synType = 1) AS t1,
          AVG(found) FILTER (WHERE synType = 2) AS t2,
          AVG(found) FILTER (WHERE synType = 3) AS t3
        FROM detected
        GROUP BY funcId
      ),
      macro AS (
        SELECT
          AVG(total) AS total,
          AVG(t1) AS t1,
          AVG(t2) AS t2,
          AVG(t3) AS t3
        FROM perFunc
      )
      SELECT
        micro.total AS "Recall Micro",
        micro.t1 AS "T1 Recall Micro",
        micro.t2 AS "T2 Recall Micro",
        micro.t3 AS "T3 Recall Micro",
        macro.total AS "Recall Macro",
        macro.t1 AS "T1 Recall Macro",
        macro.t2 AS "T2 Recall Macro",
        macro.t3 AS "T3 Recall Macro"
      FROM micro, macro
      """,
      [threshold],
    )
    .df()
    .iloc[0]
    .to_dict()
  )


def fmt(val):
  if val is not None and pd.notna(val):
    return f"{val:.3f}"
  return ""


def makeReport(con, pr):
  bar = "#" * 64
  report = []

  for target in TARGET_PRECISIONS:
    valid = pr[pr["precision"] >= target / 100]
    if valid.empty:
      continue

    threshold = float(valid.index.min())
    scores = recallPerType(con, threshold)
    scores["F1 score"] = pr.loc[threshold, "f1"]

    lines = [bar, f"# Precision {target}", bar, ""]
    lines.append(f"{'Threshold:':<22}{threshold:.2f}\n")
    for name, value in scores.items():
      lines.append(f"{name + ':':<22}{fmt(value)}")
    report.append("\n".join(lines) + "\n")

  return "\n".join(report)


def plotSimilarities(sims, name, fileOut):
  sns.set_theme(style="whitegrid")
  fig, ax = plt.subplots(figsize=(7, 5))

  sns.histplot(
    data=sims.dropna(subset=["similarity"]),
    x="similarity",
    hue="isClone",
    bins=np.linspace(-0.005, 1.005, 102),
    stat="probability",
    common_norm=False,
    element="step",
    fill=False,
    linewidth=1.5,
    ax=ax,
  )
  ax.set(
    title=f"Similarity Distribution {name}",
    xlabel="Similarity",
    ylabel="Probability",
  )

  fig.tight_layout()
  fig.savefig(fileOut, dpi=300)
  plt.close(fig)


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  NAME = sys.argv[1]
  TRUE_NAME = (
    sys.argv[2] if len(sys.argv) > 2 else f"{NAME}true.csv"
  )
  FALSE_NAME = (
    sys.argv[3] if len(sys.argv) > 3 else f"{NAME}false.csv"
  )
  CONS = (
    sys.argv[4].lower() == "true"
    if len(sys.argv) > 4
    else False
  )

  FILE_TRUE = DIR_RESULTS / TRUE_NAME
  FILE_FALSE = DIR_RESULTS / FALSE_NAME

  IS_TSV = FILE_TRUE.suffix.lower() == ".tsv"

  FILE_POINTS = DIR_RESULTS / f"{NAME}_pr.csv"
  FILE_REPORT = DIR_RESULTS / f"{NAME}_report.txt"
  # CHECK IF MATCHES IS ALWAYS 1.6... otherwise something si wrong
  FILE_MATCHES = DIR_RESULTS / f"{NAME}_matches.csv"
  FILE_PLOT = DIR_PLOTS / f"{NAME}_sims.png"

  # FILE_TRUE = DIR_RESULTS / "cloneweaver/U1true.csv"
  # FILE_FALSE = DIR_RESULTS / "cloneweaver/U1false.csv"

  DIR_RESULTS.mkdir(parents=True, exist_ok=True)
  DIR_PLOTS.mkdir(parents=True, exist_ok=True)
  DIR_TMP.mkdir(parents=True, exist_ok=True)

  config = {
    "memory_limit": "4GB",
    "temp_directory": str(DIR_TMP.resolve()),
    "preserve_insertion_order": False,
  }
  with duckdb.connect(str(DIR_DB), config=config) as con:
    loadTruth(con, CONS)
    loadPredictions(con, "predstrue", FILE_TRUE, "trueclones")
    loadPredictions(
      con, "predsfalse", FILE_FALSE, "falseclones"
    )
    matchPredictions(con)
    printMatched(con)

    con.execute(f"COPY matches TO '{FILE_MATCHES}' (HEADER)")
    sims = con.execute(
      "SELECT similarity, isClone FROM matches"
    ).df()
    pr = precisionRecall(con)
    report = makeReport(con, pr)

  pr.to_csv(FILE_POINTS)
  FILE_REPORT.write_text(report, encoding="utf-8")
  plotSimilarities(sims, NAME, FILE_PLOT)

  isClone = sims["isClone"]
  print(f"PR points saved: {FILE_POINTS}")
  print(f"Report saved: {FILE_REPORT}")
  print(f"Avg Similarity: {fmt(sims['similarity'].mean())}")
  print(f"Avg T : {fmt(sims[isClone]['similarity'].mean())}")
  print(f"Avg F : {fmt(sims[~isClone]['similarity'].mean())}")
