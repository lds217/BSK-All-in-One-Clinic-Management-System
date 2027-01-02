package BsK.client.ui.component.CheckUpPage.PrintDialog;

import java.awt.print.Book;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.util.prefs.Preferences;
import javax.print.PrintService;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.DefaultJasperReportsContext;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.print.JRPrinterAWT;
import net.sf.jasperreports.engine.type.OrientationEnum;

/**
 * What can be printed. Each kind remembers the printer it was last printed on, on this PC. The default printer of Windows
 * is no help where labels are printed too: Windows may change it to the printer that was used last.
 */
@Slf4j
public enum PrintKind {
    LABEL, ULTRASOUND, INVOICE, PRENATAL;

    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(PrintKind.class);

    /** The printer of the last time, or null if there is none or it is no longer installed. */
    PrintService lastPrinter() {
        String name = PREFERENCES.get(key(), "");
        for (PrintService printer : PrinterJob.lookupPrintServices()) {
            if (printer.getName().equals(name)) {
                return printer;
            }
        }
        return null;
    }

    void remember(PrintService printer) {
        if (printer != null) {
            PREFERENCES.put(key(), printer.getName());
        }
    }

    private String key() {
        return "printer." + name().toLowerCase();
    }

    /** Opens the print window of Windows with the printer of the last time. Returns false if it was cancelled. */
    public boolean print(JasperPrint report) throws JRException {
        try {
            PrinterJob job = job(report);
            if (!job.printDialog()) {
                return false;
            }
            job.print();
            remember(job.getPrintService());
            return true;
        } catch (PrinterException | RuntimeException e) {
            throw new JRException(e);
        }
    }

    /** The same as JasperPrintManager.printReport, which always starts with the default printer. */
    PrinterJob job(JasperPrint report) throws JRException, PrinterException {
        PrinterJob job = PrinterJob.getPrinterJob();
        PrintService last = lastPrinter();
        if (last != null) {
            try {
                job.setPrintService(last);
            } catch (PrinterException e) {
                log.warn("{} cannot be used now, so the default printer is offered", last.getName(), e);
            }
        }
        JRPrinterAWT.initPrinterJobFields(job);
        PageFormat page = job.defaultPage();
        Paper paper = page.getPaper();
        boolean landscape = report.getOrientation() == OrientationEnum.LANDSCAPE;
        int width = landscape ? report.getPageHeight() : report.getPageWidth();
        int height = landscape ? report.getPageWidth() : report.getPageHeight();
        paper.setSize(width, height);
        paper.setImageableArea(0, 0, width, height);
        page.setOrientation(landscape ? PageFormat.LANDSCAPE : PageFormat.PORTRAIT);
        page.setPaper(paper);
        Book book = new Book();
        book.append(new JRPrinterAWT(DefaultJasperReportsContext.getInstance(), report), page, report.getPages().size());
        job.setJobName("JasperReports - " + report.getName());
        job.setPageable(book);
        return job;
    }
}
