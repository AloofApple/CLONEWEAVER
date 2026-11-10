----
---- Compute metrics per functionality ID and overall
---- 

WITH recall_by_type AS (
    SELECT 
        ---- Scope = overall or per functionality based if Functionality_ID is rolled up.
        CASE 
            WHEN GROUPING(FUNCTIONALITY_ID) = 1 THEN 'Overall'
            ELSE 'Per functionality'
        END                                 AS scope,
        FUNCTIONALITY_ID                    AS functionality_id, 
        CLONE_TYPE                          AS metric,
        ---- True Positives
        COUNT(*) FILTER (WHERE is_matched)  AS matched_count,
        ---- True Positives + False Negatives
        COUNT(*)                            AS total_count
    FROM matched
    WHERE IS_CLONE
    ---- Define scopes with per clone type with and without functionality ID
    GROUP BY GROUPING SETS ((FUNCTIONALITY_ID, CLONE_TYPE), (CLONE_TYPE))
),

recall_total AS (
    SELECT 
        CASE 
            WHEN GROUPING(FUNCTIONALITY_ID) = 1 THEN 'Overall'
            ELSE 'Per functionality'
        END                                 AS scope,
        FUNCTIONALITY_ID                    AS functionality_id, 
        'Recall'                            AS metric,
        ---- True Positives
        COUNT(*) FILTER (WHERE is_matched)  AS matched_count,
        ---- True Positives + False Negatives
        COUNT(*)                            AS total_count
    FROM matched
    WHERE IS_CLONE
    GROUP BY GROUPING SETS ((FUNCTIONALITY_ID), ())
),

precision_total AS (
    SELECT 
        CASE 
            WHEN GROUPING(FUNCTIONALITY_ID) = 1 THEN 'Overall'
            ELSE 'Per functionality'
        END                                             AS scope,
        FUNCTIONALITY_ID                                AS functionality_id, 
        'Precision'                                     AS metric,
        ---- True Positives
        COUNT(*) FILTER (WHERE IS_CLONE AND is_matched) AS matched_count, 
        ---- True Positives + False Positives
        COUNT(*) FILTER (WHERE is_matched)              AS total_count  
    FROM matched
    GROUP BY GROUPING SETS ((FUNCTIONALITY_ID), ())
),

recall_macro AS (
    SELECT
        'Overall'                                                       AS scope,
        NULL::VARCHAR                                                   AS functionality_id,
        metric || ' Macro'                                              AS metric,
        NULL::BIGINT                                                    AS matched_count,
        COUNT(*)                                                        AS total_count, 
        ROUND(AVG(matched_count::DOUBLE / NULLIF(total_count, 0)), 3)   AS ratio
    FROM (
        SELECT FUNCTIONALITY_ID, 'Recall' AS metric, matched_count, total_count
        FROM recall_total
        WHERE scope = 'Per functionality'
        UNION ALL
        SELECT FUNCTIONALITY_ID, metric, matched_count, total_count
        FROM recall_by_type
        WHERE scope = 'Per functionality'
    )
    WHERE total_count > 0          ---- skip 0/0 groups
    GROUP BY metric
)

----
---- Show all results
---- 

SELECT scope, functionality_id, metric, matched_count, total_count, ratio
FROM (
    SELECT scope, functionality_id, metric, matched_count, total_count,
           ROUND(COALESCE(matched_count::DOUBLE / NULLIF(total_count, 0), 0), 3) AS ratio
    FROM recall_total
    UNION ALL
    SELECT scope, functionality_id, metric, matched_count, total_count,
           ROUND(COALESCE(matched_count::DOUBLE / NULLIF(total_count, 0), 0), 3) AS ratio
    FROM recall_by_type
    UNION ALL
    SELECT scope, functionality_id, metric, matched_count, total_count,
           ROUND(COALESCE(matched_count::DOUBLE / NULLIF(total_count, 0), 0), 3) AS ratio
    FROM precision_total
    UNION ALL
    SELECT scope, functionality_id, metric, matched_count, total_count, ratio
    FROM recall_macro
)
ORDER BY
    scope,
    functionality_id,
    CASE metric
        WHEN 'Recall'       THEN 0 
        WHEN 'Recall Macro' THEN 1 
        WHEN 'T1'           THEN 2
        WHEN 'T1 Macro'     THEN 3
        WHEN 'T2'           THEN 4
        WHEN 'T2 Macro'     THEN 5
        WHEN 'T3'           THEN 6
        WHEN 'T3 Macro'     THEN 7
        WHEN 'Precision'    THEN 8
        ELSE 9
    END;
