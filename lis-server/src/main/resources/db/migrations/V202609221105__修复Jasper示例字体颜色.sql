-- JasperReports does not allow forecolor on the font element. Keep the
-- abnormal-result color on the text field itself.

UPDATE sys_jasper_report
SET jrxml_content = REPLACE(
        REPLACE(jrxml_content, ' forecolor="#CC0000" pdfFontName=', ' pdfFontName='),
        '<reportElement x="515" y="0" width="40" height="22"/><box>',
        '<reportElement x="515" y="0" width="40" height="22" forecolor="#CC0000"/><box>'
    )
WHERE jrxml_content LIKE '% forecolor="#CC0000" pdfFontName=%';
