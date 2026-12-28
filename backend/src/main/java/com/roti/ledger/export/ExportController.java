package com.roti.ledger.export;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDate;

@RestController
public class ExportController {

    private final ExcelExportService excel;

    public ExportController(ExcelExportService excel) {
        this.excel = excel;
    }

    @GetMapping("/api/export/excel")
    public void export(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"roti-ledger-" + LocalDate.now() + ".xlsx\"");
        excel.write(response.getOutputStream());
    }
}
