-- Correct result abbreviations that were previously stored as service codes.
UPDATE sys_jyxm_full
SET xmywmc = 'ALP'
WHERE xmdm = 'Y250305011'
  AND (xmywmc IS NULL OR xmywmc = '' OR xmywmc = xmdm);

UPDATE sys_jyxm_full
SET xmywmc = 'TBIL'
WHERE xmdm = 'Y250305013'
  AND (xmywmc IS NULL OR xmywmc = '' OR xmywmc = xmdm);
