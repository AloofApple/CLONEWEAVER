import csv
from pathlib import Path

import duckdb
import torch
from sentence_transformers import SentenceTransformer

################################################################
# CONFIG
################################################################

DIR_DB = Path("data/_dbs/hpc.duckdb")
FUNCTIONS_DIR = Path("data/_functions")
OUTPUT_CSV = Path("data/jina_embeddings.csv")
MAX_SEQUENCE = 8192
BATCH_SIZE = 1
TABLE = "hpc.main.EMBEDDINGS"

device = "cuda" if torch.cuda.is_available() else "cpu"
dtype = torch.bfloat16 if device == "cuda" else torch.float32

################################################################
# HELPER
################################################################


def read(function_id):
  file_path = FUNCTIONS_DIR / f"{function_id}.txt"
  return file_path.read_text(encoding="utf-8", errors="ignore")


################################################################
# SCRIPT
################################################################

if __name__ == "__main__":
  with duckdb.connect(DIR_DB, read_only=True) as con:
    rows = con.execute(  # SQL
      f"""
        SELECT FUNCTIONALITY_ID, FUNCTION_ID
        FROM {TABLE}
      """
    ).fetchall()

  model = SentenceTransformer(
    "jinaai/jina-code-embeddings-1.5b",
    model_kwargs={
      "torch_dtype": dtype,
      "attn_implementation": "flash_attention_2",
      "device_map": device,
    },
    processor_kwargs={"padding_side": "left"},
  )

  items = []
  for functionality_id, function_id in rows:
    code = read(function_id)
    token_count = len(
      model.tokenizer.encode(code, add_special_tokens=True)
    )
    if token_count <= MAX_SEQUENCE:
      items.append((functionality_id, function_id, code))

  items.sort(key=lambda x: len(x[2]))

  texts = [item[2] for item in items]
  with torch.inference_mode():
    embeddings = model.encode(
      texts,
      batch_size=BATCH_SIZE,
      prompt_name="code2code_document",
      show_progress_bar=False,
    )

  OUTPUT_CSV.parent.mkdir(parents=True, exist_ok=True)
  with OUTPUT_CSV.open("w", newline="", encoding="utf-8") as f:
    writer = csv.writer(f)
    writer.writerow(["FUNCTIONALITY_ID", "FUNCTION_ID", "JINA"])
    for (functionality_id, function_id, _), emb in zip(
      items, embeddings.tolist()
    ):
      writer.writerow([functionality_id, function_id, emb])
