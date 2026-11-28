WITH thresholds AS (
    SELECT DISTINCT MEASURED_SIMILARITY AS threshold
    FROM pr_predictions
    WHERE MEASURED_SIMILARITY IS NOT NULL
),

points AS (
    SELECT
        t.threshold,

        ---- TP
        COUNT(*) FILTER (
            WHERE p.is_true_positive
              AND p.MEASURED_SIMILARITY >= t.threshold
        ) AS true_positives,

        ---- FP
        COUNT(*) FILTER (
            WHERE p.FOLDER1 != p.FOLDER2
              AND p.MEASURED_SIMILARITY >= t.threshold
        ) AS false_positives,

        -- TOTAL TP
        (
            SELECT COUNT(*)
            FROM TRUE_POSITIVES
            WHERE IS_CLONE
        ) AS total_clones

    FROM thresholds t
    CROSS JOIN pr_predictions p
    GROUP BY t.threshold
)

SELECT
    threshold,
    true_positives,
    false_positives,
    total_clones,

    true_positives::DOUBLE
        / NULLIF(true_positives + false_positives, 0)
        AS precision,

    true_positives::DOUBLE
        / NULLIF(total_clones, 0)
        AS recall

FROM points
ORDER BY threshold DESC;