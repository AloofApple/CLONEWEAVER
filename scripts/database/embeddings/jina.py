from pathlib import Path

import duckdb
import pyarrow as pa
import torch
from sentence_transformers import SentenceTransformer
from tqdm import tqdm

################################################################
# CONFIG
################################################################

DB_PATH = Path("data/_dbs/hpc.duckdb")
FUNCTIONS_DIR = Path("data/_functions")
BATCH_SIZE = 4
TABLE = "hpc.main.EMBEDDINGS"

device = "cuda" if torch.cuda.is_available() else "cpu"
dtype = torch.bfloat16 if device == "cuda" else torch.float32

################################################################
# HELPER
################################################################


def read(function_id):
  file_path = FUNCTIONS_DIR / f"{function_id}.txt"
  code = file_path.read_text(encoding="utf-8", errors="ignore")

  return code


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with duckdb.connect(DB_PATH) as con:
    rows = con.execute(  # SQL
      f"""
        SELECT FUNCTIONALITY_ID, FUNCTION_ID
        FROM {TABLE}
      """
    ).fetchall()

    items = [
      (functionality_id, function_id, read(function_id))
      for functionality_id, function_id in rows
    ]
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
      embeddings = model.encode(
        codes,
        batch_size=BATCH_SIZE,
        prompt_name="code2code_document",
      )

    tmp = pa.table(
      {
        "functionality_id": [item[0] for item in items],
        "function_id": [item[1] for item in items],
        "jina": embeddings.tolist(),
      }
    )

    con.execute(  # SQL
      f"""
        ALTER TABLE {TABLE} ADD COLUMN IF NOT EXISTS JINA FLOAT[];

        UPDATE {TABLE} AS t
        SET JINA = tmp.jina
        FROM tmp
        WHERE t.FUNCTIONALITY_ID = tmp.functionality_id
          AND t.FUNCTION_ID = tmp.function_id
      """
    )
