from pathlib import Path

import duckdb
import pandas as pd
import torch
from sentence_transformers import SentenceTransformer
from tqdm import tqdm

################################################################
# CONFIG
################################################################

DB_PATH = Path("../data/_dbs/hpc.duckdb")
FUNCTIONS_DIR = Path("../data/_functions")
BATCH_SIZE = 4
TABLE = "hpc.main.EMBEDDINGS"

################################################################
# SCRIPT
################################################################

device = "cuda" if torch.cuda.is_available() else "cpu"
dtype = torch.bfloat16 if device == "cuda" else torch.float32

con = duckdb.connect(DB_PATH)
db_rows = con.execute(  # sql
  f"""
  SELECT FUNCTIONALITY_ID, FUNCTION_ID
  FROM {TABLE}
"""
).fetchall()

items = []
for functionality_id, function_id in tqdm(
  db_rows, desc="Reading files"
):
  file_path = FUNCTIONS_DIR / f"{function_id}.txt"

  code = file_path.read_text(encoding="utf-8", errors="ignore")
  items.append((functionality_id, function_id, code))

items.sort(key=lambda x: len(x[2]))

model = SentenceTransformer(
  "jinaai/jina-code-embeddings-1.5b",
  model_kwargs={
    "torch_dtype": dtype,
    "attn_implementation": "flash_attention_2",
    "device_map": device,
  },
  processor_kwargs={"padding_side": "left"},
)

print(f"Embedding {len(items)} functions")

codes = [item[2] for item in items]
with torch.inference_mode():
  vectors = model.encode(
    codes,
    batch_size=BATCH_SIZE,
    prompt_name="code2code_document",
    show_progress_bar=True,
  )

rows = [
  (func_id, fid, vec.tolist())
  for (func_id, fid, _), vec in zip(items, vectors)
]

df = pd.DataFrame(
  rows,
  columns=["functionality_id", "function_id", "jina"],
)

print("Updating DuckDB")

con.register("tmp", df)

con.execute(  # sql
  f"ALTER TABLE {TABLE} ADD COLUMN IF NOT EXISTS JINA FLOAT[]"
)

con.execute(  # sql
  f"""
    UPDATE {TABLE} AS target
    SET JINA = tmp.jina
    FROM tmp
    WHERE target.FUNCTIONALITY_ID = tmp.functionality_id
      AND target.FUNCTION_ID = tmp.function_id
  """
)

con.unregister("tmp")

con.close()
