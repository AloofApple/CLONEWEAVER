#!/usr/bin/env python3

import os
import sys
from collections import defaultdict

import duckdb
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
from sklearn.metrics import average_precision_score, precision_recall_curve

################################################################
#
################################################################

DB_PATH = "data/_dbs/hpc.duckdb"
# OVERALLMETRICS = [
#     "Recall",
#     "T1",
#     "T2",
#     "VST3",
#     "ST3",
#     "MT3",
#     "WT3",
#     "Recall Macro",
#     "T1 Macro",
#     "T2 Macro",
#     "VST3 Macro",
#     "ST3 Macro",
#     "MT3 Macro",
#     "WT3 Macro",
#     "Precision",
# ]
# METRICS = ["Recall", "T1", "T2", "VST3", "ST3", "MT3", "WT3", "Precision"]

METRICS = ["Recall", "T1", "T2", "T3", "Precision"]
OVERALLMETRICS = [
    "Recall",
    "T1",
    "T2",
    "T3",
    "Recall Macro",
    "T1 Macro",
    "T2 Macro",
    "T3 Macro",
    "Precision",
]


def evaluate(db_path, csv_path):
    name, _ = os.path.splitext(csv_path)
    report_path = f"{name}.txt"
    lines = []

    con = duckdb.connect(db_path)

    with open("mod-evaluation/readcsv.sql", "r") as f:
        sql = f.read()
    con.execute(sql, {"csv_path": str(csv_path)})

    with open("mod-evaluation/creatematched.sql", "r") as f:
        sql = f.read()
    con.execute(sql)

    # scope, functionality_id, metric, matched_count, total_count, ratio
    with open("mod-evaluation/evaluate.sql", "r") as f:
        sql = f.read()

    rows = con.execute(sql).fetchall()
    overall = {}
    per_functionality = defaultdict(dict)

    for scope, functionality_id, metric, matched, total, ratio in rows:
        if scope == "Overall":
            overall[metric] = (matched, total, ratio)
        else:
            per_functionality[functionality_id][metric] = (
                matched,
                total,
                ratio,
            )

    # Overall
    lines.append("==== Overall \n")
    write_metrics(lines, overall, OVERALLMETRICS)
    lines.append("\n")

    # Per functionality
    for functionality_id in sorted(per_functionality):
        lines.append(f"==== Functionality {functionality_id}\n")
        write_metrics(lines, per_functionality[functionality_id], METRICS)
        lines.append("\n")

    # Save at the same location as the input csv
    report_content = "".join(lines)

    with open(report_path, "w") as f:
        f.write(report_content)

    print(f"Saved to {report_path}")


###
### Helpers
###


def write_metrics(lines, metrics, metric_list):
    for metric in metric_list:
        if metric in metrics:
            lines.append(format_metric(metric, metrics[metric]))

    lines.append(format_latex(metrics, metric_list))


def format_metric(label, value):
    matched, total, ratio = value
    if matched is None:
        return f"{label:<14}{'—':>8}{'':<8}  ({ratio:.3f})  n={total}\n"

    return f"{label:<14}{matched:>8}/{total:<8}  ({ratio:.3f})\n"


def format_latex(metrics, metric_list):
    values = []

    for metric in metric_list:
        if metric in metrics:
            _, _, ratio = metrics[metric]
            values.append(f"{ratio:.3f}")
        else:
            values.append("--")

    return " & ".join(values) + r" \\" + "\n"


###
###
###

if __name__ == "__main__":
    db_path = DB_PATH
    csv_path = sys.argv[1]

    evaluate(db_path, csv_path)

    # python mod-evaluation/evaluate.py data/clones/nicad/clones.csv
