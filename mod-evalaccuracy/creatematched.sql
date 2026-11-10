CREATE OR REPLACE MACRO overlapratio(start_a, end_a, start_b, end_b) AS 
    GREATEST(0, LEAST(end_a, end_b) - GREATEST(start_a, start_b) + 1)::DOUBLE 
    / NULLIF((GREATEST(end_a, end_b) - LEAST(start_a, start_b) + 1), 0);

CREATE OR REPLACE TEMP TABLE matched AS
--- find matched lines
SELECT
    b.*,
    b.FUNCTIONALITY_ID::VARCHAR     AS FUNCTIONALITY_ID,
    ---- select the CLONE_TYPE
    CASE 
        WHEN b.SYNTACTIC_TYPE = 1 THEN 'T1'
        WHEN b.SYNTACTIC_TYPE = 2 THEN 'T2'
        WHEN b.SYNTACTIC_TYPE = 3 THEN 'T3'
        ELSE 'UNKNOWN'
    END AS CLONE_TYPE,
    ---- find the matches if there is at least one row with 70% margin
    EXISTS (
        SELECT 1
        FROM predictions p
        WHERE p.FUNCTION_ID_ONE = b.FUNCTION_ID_ONE
            AND p.FUNCTION_ID_TWO = b.FUNCTION_ID_TWO
            AND overlapratio(p.START_ONE, p.END_ONE, b.START_ONE, b.END_ONE) >= 0.7
            AND overlapratio(p.START_TWO, p.END_TWO, b.START_TWO, b.END_TWO) >= 0.7
    ) AS is_matched
FROM BENCHMARK b
-- LEFT JOIN predictions p
--     ON p.FUNCTION_ID_ONE = b.FUNCTION_ID_ONE
--     AND p.FUNCTION_ID_TWO = b.FUNCTION_ID_TWO
