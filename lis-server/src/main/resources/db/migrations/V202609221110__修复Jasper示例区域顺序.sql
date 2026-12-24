-- JasperReports requires pageFooter to appear before summary.
-- The built-in demo does not need a page footer, so remove it to keep the
-- example valid and usable from Jaspersoft Studio.
UPDATE sys_jasper_report
SET jrxml_content = CONCAT(
        LEFT(jrxml_content, LOCATE('<pageFooter>', jrxml_content) - 1),
        SUBSTRING(
            jrxml_content,
            LOCATE('</pageFooter>', jrxml_content) + CHAR_LENGTH('</pageFooter>')
        )
    )
WHERE report_code = 'SYS_JASPER_DEMO'
  AND LOCATE('<pageFooter>', jrxml_content) > 0
  AND LOCATE('</pageFooter>', jrxml_content) > 0;
