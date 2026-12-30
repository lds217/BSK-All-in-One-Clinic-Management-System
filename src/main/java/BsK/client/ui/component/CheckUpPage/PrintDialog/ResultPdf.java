package BsK.client.ui.component.CheckUpPage.PrintDialog;

import com.lowagie.text.Document;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Graphics2D;
import java.io.ByteArrayOutputStream;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.export.JRGraphics2DExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleGraphics2DExporterOutput;
import net.sf.jasperreports.export.SimpleGraphics2DReportConfiguration;

/**
 * A printed result as PDF. The letters are drawn as shapes, exactly as they are printed: the usual PDF export of
 * JasperReports loses Vietnamese letters in every font that is not bundled with the program, such as Arial.
 */
public final class ResultPdf {

  private static final float IMAGE_QUALITY = 0.92f;

  private ResultPdf() {}

  public static byte[] of(JasperPrint print) throws JRException {
    int width = print.getPageWidth();
    int height = print.getPageHeight();
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    Document document = new Document(new Rectangle(width, height));
    PdfWriter writer = PdfWriter.getInstance(document, bytes);
    document.open();
    for (int page = 0; page < print.getPages().size(); page++) {
      document.newPage();
      Graphics2D graphics = writer.getDirectContent().createGraphicsShapes(width, height, true, IMAGE_QUALITY);
      try {
        JRGraphics2DExporter exporter = new JRGraphics2DExporter();
        exporter.setExporterInput(new SimpleExporterInput(print));
        SimpleGraphics2DExporterOutput output = new SimpleGraphics2DExporterOutput();
        output.setGraphics2D(graphics);
        exporter.setExporterOutput(output);
        SimpleGraphics2DReportConfiguration configuration = new SimpleGraphics2DReportConfiguration();
        configuration.setPageIndex(page);
        exporter.setConfiguration(configuration);
        exporter.exportReport();
      } finally {
        graphics.dispose();
      }
    }
    document.close();
    return bytes.toByteArray();
  }
}
