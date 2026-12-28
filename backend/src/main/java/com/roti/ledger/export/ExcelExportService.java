package com.roti.ledger.export;

import com.roti.ledger.customer.CustomerRepository;
import com.roti.ledger.customer.CustomerSummary;
import com.roti.ledger.delivery.Delivery;
import com.roti.ledger.delivery.DeliveryRepository;
import com.roti.ledger.intake.Intake;
import com.roti.ledger.intake.IntakeRepository;
import com.roti.ledger.payment.Payment;
import com.roti.ledger.payment.PaymentRepository;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.util.List;

/**
 * Builds one .xlsx with four sheets: Customers (with paid and pending), Flour Intake, Rotis Provided, Payments.
 * SXSSF streams rows to disk and keeps only 100 rows in memory, so a big history does not fill the heap.
 */
@Service
public class ExcelExportService {

    private final CustomerRepository customers;
    private final IntakeRepository intakes;
    private final DeliveryRepository deliveries;
    private final PaymentRepository payments;

    public ExcelExportService(CustomerRepository customers, IntakeRepository intakes,
                              DeliveryRepository deliveries, PaymentRepository payments) {
        this.customers = customers;
        this.intakes = intakes;
        this.deliveries = deliveries;
        this.payments = payments;
    }

    public void write(OutputStream out) throws IOException {
        try (SXSSFWorkbook wb = new SXSSFWorkbook(100)) {
            CellStyle header = headerStyle(wb);
            customerSheet(wb, header, customers.findAll(null));
            intakeSheet(wb, header, intakes.find(null));
            deliverySheet(wb, header, deliveries.find(null));
            paymentSheet(wb, header, payments.find(null));
            wb.write(out);
            wb.dispose();
        }
    }

    private void customerSheet(SXSSFWorkbook wb, CellStyle header, List<CustomerSummary> rows) {
        Sheet s = sheet(wb, "Customers", header, "Name", "Phone", "Address", "Flour taken (kg)", "Rotis owed",
                "Rotis provided", "Rotis remaining", "Amount (Rs)", "Advance (Rs)", "Paid later (Rs)", "Total paid (Rs)",
                "Remaining (Rs)", "Notes");
        int r = 1;
        for (CustomerSummary c : rows) {
            Row row = s.createRow(r++);
            text(row, 0, c.name());
            text(row, 1, c.phone());
            text(row, 2, c.address());
            num(row, 3, c.flourKg());
            row.createCell(4).setCellValue(c.rotisExpected());
            row.createCell(5).setCellValue(c.rotisProvided());
            row.createCell(6).setCellValue(c.rotisRemaining());
            num(row, 7, c.totalAmount());
            num(row, 8, c.advancePaid());
            num(row, 9, c.balancePaid());
            num(row, 10, c.totalPaid());
            num(row, 11, c.pending());
            text(row, 12, c.notes());
        }
    }

    private void intakeSheet(SXSSFWorkbook wb, CellStyle header, List<Intake> rows) {
        Sheet s = sheet(wb, "Flour Intake", header, "Date", "Customer", "Flour (kg)", "Rotis owed", "Notes");
        int r = 1;
        for (Intake i : rows) {
            Row row = s.createRow(r++);
            text(row, 0, i.entryDate().toString());
            text(row, 1, i.customerName());
            num(row, 2, i.flourKg());
            row.createCell(3).setCellValue(i.rotisExpected());
            text(row, 4, i.notes());
        }
    }

    private void deliverySheet(SXSSFWorkbook wb, CellStyle header, List<Delivery> rows) {
        Sheet s = sheet(wb, "Rotis Provided", header, "Date", "Customer", "Rotis", "Price per roti (Rs)",
                "Amount (Rs)", "Notes");
        int r = 1;
        for (Delivery d : rows) {
            Row row = s.createRow(r++);
            text(row, 0, d.deliveredOn().toString());
            text(row, 1, d.customerName());
            row.createCell(2).setCellValue(d.rotisCount());
            num(row, 3, d.pricePerRoti());
            num(row, 4, d.amount());
            text(row, 5, d.notes());
        }
    }

    private void paymentSheet(SXSSFWorkbook wb, CellStyle header, List<Payment> rows) {
        Sheet s = sheet(wb, "Payments", header, "Date", "Customer", "Total amount (Rs)", "Paid now (Rs)",
                "Paid till date (Rs)", "Remaining (Rs)", "Type", "Mode", "Notes");
        int r = 1;
        for (Payment p : rows) {
            Row row = s.createRow(r++);
            text(row, 0, p.paidOn().toString());
            text(row, 1, p.customerName());
            num(row, 2, p.billToDate());
            num(row, 3, p.amount());
            num(row, 4, p.paidToDate());
            num(row, 5, p.remaining());
            text(row, 6, "ADVANCE".equals(p.kind()) ? "Advance" : "Remaining payment");
            text(row, 7, p.mode());
            text(row, 8, p.notes());
        }
    }

    private static Sheet sheet(SXSSFWorkbook wb, String name, CellStyle header, String... titles) {
        SXSSFSheet s = wb.createSheet(name);
        Row row = s.createRow(0);
        for (int c = 0; c < titles.length; c++) {
            Cell cell = row.createCell(c);
            cell.setCellValue(titles[c]);
            cell.setCellStyle(header);
            s.setColumnWidth(c, 18 * 256);
        }
        s.createFreezePane(0, 1);
        return s;
    }

    private static CellStyle headerStyle(SXSSFWorkbook wb) {
        Font bold = wb.createFont();
        bold.setBold(true);
        CellStyle style = wb.createCellStyle();
        style.setFont(bold);
        return style;
    }

    /**
     * Excel runs any cell that starts with = + - @ as a formula. Customer names and notes are typed by
     * people, so prefix those with ' to keep them as plain text (CSV/formula injection).
     */
    private static void text(Row row, int col, String value) {
        if (value == null) {
            return;
        }
        boolean risky = !value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0;
        row.createCell(col).setCellValue(risky ? "'" + value : value);
    }

    private static void num(Row row, int col, BigDecimal value) {
        row.createCell(col).setCellValue(value == null ? 0 : value.doubleValue());
    }
}
