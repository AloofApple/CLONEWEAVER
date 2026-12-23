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
OVERLAP = 0.98
TARGET_PRECISIONS = [100, 98]

################################################################
# HELPERS
################################################################


def fmt(val):
  if val is not None and pd.notna(val):
    return f"{val:.3f}"
  return ""


def formatReport(target, thresh, row, metrics):
  bar = "#" * 64
  mAll = fmt(metrics["microAll"])
  micT1 = fmt(metrics["microT1"])
  micT2 = fmt(metrics["microT2"])
  micT3 = fmt(metrics["microT3"])
  macAll = fmt(metrics["macroAll"])
  macT1 = fmt(metrics["macroT1"])
  macT2 = fmt(metrics["macroT2"])
  macT3 = fmt(metrics["macroT3"])
  f1 = fmt(row.f1)

  return (
    f"{bar}\n"
    f"# Precision {target}\n"
    f"{bar}\n\n"
    f"Threshold:            {thresh:.2f}\n\n"
    f"Recall Micro:         {mAll}\n"
    f"T1 Recall Micro:      {micT1}\n"
    f"T2 Recall Micro:      {micT2}\n"
    f"T3 Recall Micro:      {micT3}\n"
    f"Recall Macro:         {macAll}\n"
    f"T1 Recall Macro:      {macT1}\n"
    f"T2 Recall Macro:      {macT2}\n"
    f"T3 Recall Macro:      {macT3}\n"
    f"F1 score:             {f1}\n"
  )


def plotMatchedSims(df, name, fileOut):
  plot_df = df.dropna(subset=["similarity"])
  bins = np.linspace(-0.005, 1.005, 102)

  sns.set_theme(style="whitegrid")
  fig, ax = plt.subplots(figsize=(7, 5))

  sns.histplot(
    data=plot_df,
    x="similarity",
    hue="isClone",
    bins=bins,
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

  con = duckdb.connect(
    str(DIR_DB),
    config={
      "memory_limit": "4GB",
      "temp_directory": str(DIR_TMP.resolve()),
      "preserve_insertion_order": False,
    },
  )

  try:
    con.execute(  # SQL
      f"""
      CREATE TEMP MACRO ov(ps, pe, cs, ce) AS
        GREATEST(0, LEAST(pe, ce) - GREATEST(ps, cs) + 1)
        ::DOUBLE / NULLIF(
          GREATEST(pe, ce) - LEAST(ps, cs) + 1, 0
        );

      CREATE TEMP TABLE trueclones AS
      SELECT
        ROW_NUMBER() OVER () AS truthId,
        FUNCTION_ID_ONE AS idOne,
        START_ONE AS startOne, END_ONE AS endOne,
        FUNCTION_ID_TWO AS idTwo,
        START_TWO AS startTwo, END_TWO AS endTwo,
        FUNCTIONALITY_ID::VARCHAR AS funcId,
        SYNTACTIC_TYPE::INTEGER AS synType
      FROM {TABLE_TRUE}
      WHERE REDUNDANT IS FALSE;
      """
    )

    if CONS:
      con.execute(  # SQL
        f"""
        CREATE TEMP TABLE falseclones AS
        SELECT
          FUNCTION_ID_ONE AS idOne,
          START_ONE AS startOne,
          END_ONE AS endOne,
          FUNCTION_ID_TWO AS idTwo,
          START_TWO AS startTwo,
          END_TWO AS endTwo
        FROM {TABLE_CONS_FALSE};
        """
      )
    else:
      con.execute(  # SQL
        f"""
        CREATE TEMP TABLE falseclones AS
        SELECT
          FUNCTION_ID_ONE AS idOne,
          START_ONE AS startOne,
          END_ONE AS endOne,
          FUNCTION_ID_TWO AS idTwo,
          START_TWO AS startTwo,
          END_TWO AS endTwo
        FROM {TABLE_FALSE}
        WHERE REDUNDANT IS FALSE;
        """
      )

    rowCount = con.execute(
      "SELECT COUNT(*) FROM trueclones"
    ).fetchone()
    totalClones = int(rowCount[0]) if rowCount else 0

    if IS_TSV:
      con.execute(  # SQL
        """
          CREATE TEMP MACRO predsTsv(filePath) AS TABLE
          SELECT
            LEAST(column0::BIGINT, column1::BIGINT) AS idOne,
            GREATEST(column0::BIGINT, column1::BIGINT) AS idTwo,
            ROUND(column2::DOUBLE, 2) AS similarity
          FROM read_csv(filePath, delim='\t', header=false);

          CREATE TEMP TABLE matches AS
          SELECT
            c.idOne, c.startOne, c.endOne,
            c.idTwo, c.startTwo, c.endTwo,
            p.similarity, TRUE AS isClone,
            c.funcId, c.truthId, c.synType
          FROM predsTsv(?) p
          JOIN trueclones c ON
            p.idOne = c.idOne AND p.idTwo = c.idTwo
          QUALIFY ROW_NUMBER() OVER (
            PARTITION BY c.truthId
            ORDER BY p.similarity DESC
          ) = 1

          UNION ALL

          SELECT
            c.idOne, c.startOne, c.endOne,
            c.idTwo, c.startTwo, c.endTwo,
            p.similarity, FALSE AS isClone,
            NULL::VARCHAR AS funcId,
            NULL::BIGINT AS truthId,
            NULL::INTEGER AS synType
          FROM predsTsv(?) p
          JOIN falseclones c ON
            p.idOne = c.idOne AND p.idTwo = c.idTwo;
        """,
        [
          str(FILE_TRUE.resolve()),
          str(FILE_FALSE.resolve()),
        ],
      )
    else:
      con.execute(  # SQL
        """
        CREATE TEMP MACRO preds(filePath) AS TABLE
        SELECT
          LEAST(id1::BIGINT, id2::BIGINT) AS idOne,
          IF(id1::BIGINT <= id2::BIGINT, start1, start2
          )::BIGINT AS startOne,
          IF(id1::BIGINT <= id2::BIGINT, end1, end2
          )::BIGINT AS endOne,
          GREATEST(id1::BIGINT, id2::BIGINT) AS idTwo,
          IF(id1::BIGINT <= id2::BIGINT, start2, start1
          )::BIGINT AS startTwo,
          IF(id1::BIGINT <= id2::BIGINT, end2, end1
          )::BIGINT AS endTwo,
          ROUND(similarity::DOUBLE, 2) AS similarity
        FROM read_csv(filePath);

        CREATE TEMP TABLE matches AS
        WITH matchesTrue AS (
          SELECT
            p.idOne, p.startOne, p.endOne,
            p.idTwo, p.startTwo, p.endTwo,
            p.similarity, TRUE AS isClone,
            c.funcId, c.truthId, c.synType
          FROM preds(?) p
          JOIN trueclones c ON
            p.idOne = c.idOne AND p.idTwo = c.idTwo AND
            ov(p.startOne, p.endOne, c.startOne, c.endOne) >= ?
            AND
            ov(p.startTwo, p.endTwo, c.startTwo, c.endTwo) >= ?
          QUALIFY ROW_NUMBER() OVER (
            PARTITION BY c.truthId
            ORDER BY
              ov(p.startOne, p.endOne, c.startOne, c.endOne) +
              ov(p.startTwo, p.endTwo, c.startTwo, c.endTwo) DESC,
              p.similarity DESC
          ) = 1
        )
        SELECT * FROM matchesTrue

        UNION ALL

        SELECT
          p.idOne, p.startOne, p.endOne,
          p.idTwo, p.startTwo, p.endTwo,
          p.similarity, FALSE AS isClone,
          NULL::VARCHAR AS funcId,
          NULL::BIGINT AS truthId,
          NULL::INTEGER AS synType
        FROM preds(?) p
        WHERE EXISTS (
          SELECT 1 FROM falseclones c
          WHERE p.idOne = c.idOne AND p.idTwo = c.idTwo AND
            ov(p.startOne, p.endOne, c.startOne, c.endOne) >= ?
            AND
            ov(p.startTwo, p.endTwo, c.startTwo, c.endTwo) >= ?
        );
      """,
        [
          str(FILE_TRUE.resolve()),
          OVERLAP,
          OVERLAP,
          str(FILE_FALSE.resolve()),
          OVERLAP,
          OVERLAP,
        ],
      )

    con.execute(  # SQL
      f"""
        COPY matches
        TO '{FILE_MATCHES.resolve()}' (HEADER, DELIMITER ',');
      """
    )

    # Similarity Distribution
    matchedSimsDf = con.execute(  # SQL
      """
      SELECT similarity, isClone
      FROM matches
      """
    ).df()
    plotMatchedSims(matchedSimsDf, NAME, FILE_PLOT)

    avg_all = matchedSimsDf["similarity"].mean()
    avg_true = matchedSimsDf.loc[
      matchedSimsDf["isClone"], "similarity"
    ].mean()
    avg_false = matchedSimsDf.loc[
      ~matchedSimsDf["isClone"], "similarity"
    ].mean()

    # Precision Calculation
    pr = (
      con.execute(  # SQL
        """
        SELECT
          similarity AS threshold,
          COUNT(*) FILTER (WHERE isClone) AS tpStep,
          COUNT(*) FILTER (WHERE NOT isClone) AS fpStep
        FROM matches
        GROUP BY similarity
        ORDER BY threshold DESC;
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
    pr.to_csv(FILE_POINTS)

    report = []
    for p in TARGET_PRECISIONS:
      minPrec = p / 100.0
      valid = pr[pr.precision >= (minPrec)]
      if valid.empty:
        continue

      targetThresh = float(
        valid.index.to_numpy(dtype=float).min()
      )
      row = pr.loc[targetThresh]

      metrics = (
        con.execute(  # SQL
          """
          WITH detected AS (
            SELECT t.funcId, t.synType,
              (p.truthId IS NOT NULL)::INTEGER AS isFound
            FROM trueclones t
            LEFT JOIN matches p ON
              t.truthId = p.truthId AND p.similarity >= ?
          ),
          perFunc AS (
            SELECT funcId,
              AVG(isFound)
                ::DOUBLE AS fAll,
              AVG(isFound) FILTER (WHERE synType = 1)
                ::DOUBLE AS fT1,
              AVG(isFound) FILTER (WHERE synType = 2)
                ::DOUBLE AS fT2,
              AVG(isFound) FILTER (WHERE synType = 3)
                ::DOUBLE AS fT3
            FROM detected
            GROUP BY funcId
          )
          SELECT
            (SELECT AVG(isFound)::DOUBLE FROM detected)
              AS microAll,
            (SELECT AVG(isFound)::DOUBLE FROM detected
              WHERE synType = 1) AS microT1,
            (SELECT AVG(isFound)::DOUBLE FROM detected
              WHERE synType = 2) AS microT2,
            (SELECT AVG(isFound)::DOUBLE FROM detected
              WHERE synType = 3) AS microT3,
            AVG(fAll)::DOUBLE AS macroAll,
            AVG(fT1)::DOUBLE AS macroT1,
            AVG(fT2)::DOUBLE AS macroT2,
            AVG(fT3)::DOUBLE AS macroT3
          FROM perFunc;
          """,
          [targetThresh],
        )
        .df()
        .iloc[0]
        .to_dict()
      )
      report.append(formatReport(p, targetThresh, row, metrics))

  finally:
    con.execute("DROP TABLE IF EXISTS matches;")
    con.execute("DROP TABLE IF EXISTS trueclones;")
    con.execute("DROP TABLE IF EXISTS falseclones;")
    con.close()

  FILE_REPORT.write_text("\n".join(report), encoding="utf-8")

  print(f"PR points saved: {FILE_POINTS}")
  print(f"Report saved: {FILE_REPORT}")
  print(f"Avg Similarity:   {fmt(avg_all)}")
  print(f"Avg True Similarity:  {fmt(avg_true)}")
  print(f"Avg False Similarity: {fmt(avg_false)}")
