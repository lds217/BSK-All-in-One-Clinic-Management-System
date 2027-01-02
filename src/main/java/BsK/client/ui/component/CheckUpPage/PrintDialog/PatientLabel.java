package BsK.client.ui.component.CheckUpPage.PrintDialog;

import BsK.client.ui.component.common.Theme;
import BsK.common.entity.Patient;
import BsK.common.util.date.DateUtils;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import lombok.extern.slf4j.Slf4j;

import javax.print.PrintService;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.util.concurrent.ExecutionException;

/** A small label for the patient: name, year of birth and the patient ID, also as a barcode. It fits all later visits. */
@Slf4j
public class PatientLabel implements Printable {
    private static final double MM = 72 / 25.4; // in points
    private static final double WIDTH = 50 * MM;
    private static final double HEIGHT = 30 * MM;
    private static final double MARGIN = 2 * MM;
    private static final double PREVIEW = 3; // times the size on paper

    private final String id;
    private final String name;
    private final String birthYear;

    public PatientLabel(Patient patient) {
        this(patient.getCustomerId(), patient.getCustomerLastName() + " " + patient.getCustomerFirstName(),
                String.valueOf(DateUtils.extractYearFromTimestamp(patient.getCustomerDob())));
    }

    PatientLabel(String id, String name, String birthYear) {
        this.id = id;
        this.name = name.trim();
        this.birthYear = birthYear;
    }

    /** Shows the label, and prints it on the chosen printer. */
    public void showDialog(Window owner) {
        JDialog dialog = new JDialog(owner, "In tem bệnh nhân", Dialog.ModalityType.APPLICATION_MODAL);
        JComponent preview = new JComponent() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.scale(PREVIEW, PREVIEW);
                draw(g);
                g.dispose();
            }
        };
        preview.setPreferredSize(new Dimension((int) (WIDTH * PREVIEW), (int) (HEIGHT * PREVIEW)));
        JPanel paper = new JPanel(new BorderLayout());
        paper.setBorder(BorderFactory.createLineBorder(Theme.FIELD_LINE));
        paper.add(preview);

        JComboBox<PrintService> printers = new JComboBox<>(PrinterJob.lookupPrintServices());
        printers.setFont(Theme.font(Font.PLAIN, 16));
        printers.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
                String text = value instanceof PrintService printer ? printer.getName() : "Chọn máy in tem...";
                return super.getListCellRendererComponent(list, text, index, selected, focused);
            }
        });
        printers.setSelectedItem(PrintKind.LABEL.lastPrinter()); // none at first, so that no large sheet is printed by mistake

        JButton print = Theme.icon(Theme.button("In tem", Theme.PURPLE), "printer", 20);
        print.setPreferredSize(new Dimension(130, Theme.fieldHeight()));
        print.setEnabled(printers.getSelectedItem() != null);
        printers.addActionListener(e -> print.setEnabled(printers.getSelectedItem() != null));
        print.addActionListener(e -> {
            print.setEnabled(false);
            PrintService printer = (PrintService) printers.getSelectedItem();
            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws PrinterException {
                    job(printer).print();
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        PrintKind.LABEL.remember(printer);
                        dialog.dispose();
                    } catch (InterruptedException | ExecutionException error) {
                        log.error("The label of patient {} was not printed", id, error);
                        print.setEnabled(true);
                        JOptionPane.showMessageDialog(dialog, "Không in được tem. Hãy kiểm tra máy in " + printer.getName() + ".",
                                "In tem", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }.execute();
        });

        JPanel bottom = Theme.transparent(new BorderLayout(10, 0));
        bottom.add(printers, BorderLayout.CENTER);
        bottom.add(print, BorderLayout.EAST);
        JPanel content = Theme.page(new BorderLayout(0, 14));
        content.add(paper, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        printers.setPreferredSize(new Dimension(100, Theme.fieldHeight())); // as wide as the label leaves, not as the longest name
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(print);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    PrinterJob job(PrintService printer) throws PrinterException {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintService(printer);
        job.setJobName("Tem " + id);
        Paper paper = new Paper();
        paper.setSize(WIDTH, HEIGHT);
        paper.setImageableArea(0, 0, WIDTH, HEIGHT);
        PageFormat page = new PageFormat();
        page.setPaper(paper);
        job.setPrintable(this, page);
        return job;
    }

    @Override
    public int print(Graphics graphics, PageFormat page, int index) {
        if (index > 0) {
            return NO_SUCH_PAGE;
        }
        draw((Graphics2D) graphics);
        return PAGE_EXISTS;
    }

    private void draw(Graphics2D g) {
        g.setColor(Color.BLACK);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        paintLine(g, name, Font.BOLD, 12, 5.5 * MM);
        paintLine(g, "Năm sinh: " + birthYear, Font.PLAIN, 9, 10 * MM);
        paintBarcode(g, 12 * MM, 10.5 * MM);
        paintLine(g, id, Font.BOLD, 12, 27.3 * MM);
    }

    /** In the middle, smaller than asked if it would be too wide. */
    private static void paintLine(Graphics2D g, String text, int style, float size, double baseline) {
        Font font = Theme.font(style, 12).deriveFont(size);
        double available = WIDTH - 2 * MARGIN;
        double width = font.getStringBounds(text, g.getFontRenderContext()).getWidth();
        if (width > available) {
            font = font.deriveFont((float) (size * available / width));
            width = available;
        }
        g.setFont(font);
        g.drawString(text, (float) ((WIDTH - width) / 2), (float) baseline);
    }

    /** Every bar is a whole number of printer dots wide, or a scanner may not read it. */
    private void paintBarcode(Graphics2D g, double y, double height) {
        BitMatrix bars = new Code128Writer().encode(id, BarcodeFormat.CODE_128, 0, 1); // with the empty space on both sides
        double dots = g.getTransform().getScaleX(); // for each point
        double bar = Math.max(1, Math.floor((WIDTH - 2 * MARGIN) * dots / bars.getWidth())) / dots;
        double left = Math.round((WIDTH - bar * bars.getWidth()) / 2 * dots) / dots;
        for (int i = 0; i < bars.getWidth(); i++) {
            if (bars.get(i, 0)) {
                g.fill(new Rectangle2D.Double(left + i * bar, y, bar, height));
            }
        }
    }
}
