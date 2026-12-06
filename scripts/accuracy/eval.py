#!/usr/bin/env python3

import sys
from pathlib import Path

import duckdb
import pandas as pd

################################################################
# CONFIG
################################################################

DIR_DB = Path("data/_dbs/hpc.duckdb")
DIR_RESULTS = Path("data/output/accuracy")
DIR_TMP = Path("data/_tmp_duckdb")

TABLE_TRUE = 'hpc.main."CLONESTRUE"'
TABLE_FALSE = 'hpc.main."CLONESFALSE"'
OVERLAP = 0.90
TARGET_PRECISIONS = [100, 95]

DUCKDB_MEMORY_LIMIT = "4GB"

################################################################
# HELPERS
################################################################


def round(val):
  if val is not None and pd.notna(val):
    return f"{val:.3f}"
  return ""


def formatReport(target, thresh, row, metrics):
  bar = "#" * 64
  mAll = round(metrics["microAll"])
  micT1 = round(metrics["microT1"])
  micT2 = round(metrics["microT2"])
  micT3 = round(metrics["microT3"])
  macAll = round(metrics["macroAll"])
  macT1 = round(metrics["macroT1"])
  macT2 = round(metrics["macroT2"])
  macT3 = round(metrics["macroT3"])
  f1 = round(row.f1)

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


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  NAME = sys.argv[1]
  FILE_TRUE = DIR_RESULTS / f"{NAME}true.csv"
  FILE_FALSE = DIR_RESULTS / f"{NAME}false.csv"

  FILE_POINTS = DIR_RESULTS / f"{NAME}_pr.csv"
  FILE_REPORT = DIR_RESULTS / f"{NAME}_report.txt"

  # FILE_TRUE = DIR_RESULTS / "cloneweaver/U1true.csv"
  # FILE_FALSE = DIR_RESULTS / "cloneweaver/U1false.csv"

  DIR_RESULTS.mkdir(parents=True, exist_ok=True)
  DIR_TMP.mkdir(parents=True, exist_ok=True)

  con = duckdb.connect(
    str(DIR_DB),
    config={
      "memory_limit": DUCKDB_MEMORY_LIMIT,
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

      CREATE TEMP TABLE clonesTrue AS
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

      CREATE TEMP TABLE clonesFalse AS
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
      "SELECT COUNT(*) FROM clonesTrue"
    ).fetchone()
    totalClones = int(rowCount[0]) if rowCount else 0

    con.execute(  # SQL
      """
      CREATE TEMP MACRO normPreds(filePath) AS TABLE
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
        SELECT p.similarity, TRUE AS isClone,
          c.funcId, c.truthId, c.synType
        FROM normPreds(?) p
        JOIN clonesTrue c ON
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

      SELECT  p.similarity, FALSE AS isClone,
        NULL::VARCHAR AS funcId,
        NULL::BIGINT AS truthId,
        NULL::INTEGER AS synType
      FROM normPreds(?) p
      WHERE EXISTS (
        SELECT 1 FROM clonesFalse c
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
      valid = pr[pr.precision >= (minPrec - 1e-12)]
      if valid.empty:
        continue

      targetThresh = float(
        valid.index.to_numpy(dtype=float).min()
      )
      row = pr.loc[targetThresh]

      metrics = (
        con.execute(  # SQL
          """
          WITH annotated AS (
            SELECT t.funcId, t.synType,
              (p.truthId IS NOT NULL)::INTEGER AS isFound
            FROM clonesTrue t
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
            FROM annotated
            GROUP BY funcId
          )
          SELECT
            (SELECT AVG(isFound)::DOUBLE FROM annotated)
              AS microAll,
            (SELECT AVG(isFound)::DOUBLE FROM annotated
              WHERE synType = 1) AS microT1,
            (SELECT AVG(isFound)::DOUBLE FROM annotated
              WHERE synType = 2) AS microT2,
            (SELECT AVG(isFound)::DOUBLE FROM annotated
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
    con.execute("DROP TABLE IF EXISTS clonesTrue;")
    con.execute("DROP TABLE IF EXISTS clonesFalse;")
    con.close()

  FILE_REPORT.write_text("\n".join(report), encoding="utf-8")

  print(f"PR points saved: {FILE_POINTS}")
  print(f"Report saved: {FILE_REPORT}")
