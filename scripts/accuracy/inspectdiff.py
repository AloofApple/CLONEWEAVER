from pathlib import Path
import duckdb

def read_lines(fid, start, end):
  files = list(Path("data/_functions").glob(f"{fid}*"))
  return "".join(files[0].read_text(errors="replace").splitlines(True)[start - 1 : end])

if __name__ == "__main__":
  PATHA = "data/output/accuracy/NICADB_matches.csv"
  PATHB = "data/output/accuracy/SOURCERERCC_matches.csv"
  OUT_DIR = Path("data/test")
  OUT_DIR.mkdir(parents=True, exist_ok=True)
  LMT = 3

  df = duckdb.execute( # SQL
    f"""
    (
      SELECT
        a.idOne, a.startOne, a.endOne,
        a.idTwo, a.startTwo, a.endTwo,
        a.isClone,
        ROUND(a.similarity::DOUBLE, 4) AS simA,
        ROUND(b.similarity::DOUBLE, 4) AS simB,
        ROUND(b.similarity::DOUBLE - a.similarity::DOUBLE, 4) AS diff
      FROM read_csv(?) a
      JOIN read_csv(?) b USING (idOne, startOne, endOne, idTwo, startTwo, endTwo)
      WHERE a.isClone = TRUE
      ORDER BY diff DESC
      LIMIT {LMT}
    )
    UNION ALL
    (
      SELECT
        a.idOne, a.startOne, a.endOne,
        a.idTwo, a.startTwo, a.endTwo,
        a.isClone,
        ROUND(a.similarity::DOUBLE, 4) AS simA,
        ROUND(b.similarity::DOUBLE, 4) AS simB,
        ROUND(a.similarity::DOUBLE - b.similarity::DOUBLE, 4) AS diff
      FROM read_csv(?) a
      JOIN read_csv(?) b USING (idOne, startOne, endOne, idTwo, startTwo, endTwo)
      WHERE a.isClone = FALSE
        AND a.similarity::DOUBLE > b.similarity::DOUBLE
      ORDER BY diff DESC
      LIMIT {LMT}
    );
    """,
    [PATHA, PATHB, PATHA, PATHB],
  ).df()

  print(df.to_string(index=False))


  # SAVE
  for i, r in enumerate(df.to_dict("records")):
    name = f"test{(i % LMT) + 1}{'T' if r['isClone'] else 'F'}"
    code1 = read_lines(r["idOne"], r["startOne"], r["endOne"])
    code2 = read_lines(r["idTwo"], r["startTwo"], r["endTwo"])

    comment = (
      f"// isClone={r['isClone']} simA={r['simA']} simB={r['simB']} \n"
      f"// func1: {r['idOne']} \n"
      f"// func2: {r['idTwo']} \n"
    )

    content = f"{comment}public class {name} {{\n\n{code1}\n\n{code2}\n}}\n"
    (OUT_DIR / f"{name}.java").write_text(content)
