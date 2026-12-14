package sn.isep.marche.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.print.PageFormat;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

public class ApercuImpression extends JDialog {

    private final DocumentImprimable document;
    private final PageFormat format;
    private final JLabel infoPage = new JLabel();
    private int page;

    public ApercuImpression(Window parent, DocumentImprimable document) {
        super(parent, "Aperçu avant impression — " + document.getTitre(), ModalityType.APPLICATION_MODAL);
        this.document = document;
        this.format = PrinterJob.getPrinterJob().defaultPage();

        JPanel feuille = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, (int) format.getWidth(), (int) format.getHeight());
                document.print(g2, format, page);
                g2.dispose();
            }
        };
        feuille.setPreferredSize(new Dimension((int) format.getWidth(), (int) format.getHeight()));
        feuille.setBackground(Color.WHITE);
        JPanel fond = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 20));
        fond.setBackground(new Color(0x9AA3AB));
        feuille.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY));
        fond.add(feuille);

        JButton precedent = Theme.boutonSecondaire("< Page précédente");
        JButton suivant = Theme.boutonSecondaire("Page suivante >");
        JButton imprimer = Theme.bouton("Imprimer…");
        JButton fermer = Theme.boutonSecondaire("Fermer");
        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bas.add(precedent);
        bas.add(infoPage);
        bas.add(suivant);
        bas.add(imprimer);
        bas.add(fermer);

        add(new JScrollPane(fond), BorderLayout.CENTER);
        add(bas, BorderLayout.SOUTH);

        precedent.addActionListener(e -> {
            if (page > 0) {
                page--;
                majPage(feuille);
            }
        });
        suivant.addActionListener(e -> {
            if (page < document.nombrePages(format) - 1) {
                page++;
                majPage(feuille);
            }
        });
        imprimer.addActionListener(e -> imprimer());
        fermer.addActionListener(e -> dispose());
        majPage(feuille);
        int hauteur = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height;
        setSize(720, Math.min(860, hauteur - 40));
        setLocationRelativeTo(parent);
    }

    private void majPage(JPanel feuille) {
        infoPage.setText("Page " + (page + 1) + " / " + document.nombrePages(format));
        feuille.repaint();
    }

    private void imprimer() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(document.getTitre());
        job.setPrintable(document, format);
        if (!job.printDialog()) {
            return;
        }
        Tache.executer(this, () -> {
            try {
                job.print();
            } catch (PrinterException e) {
                throw new IllegalStateException("Impression impossible : " + e.getMessage(), e);
            }
        }, () -> Messages.info(this, "Document envoyé à l'imprimante.\nAstuce : choisissez « Microsoft Print to PDF » pour obtenir un PDF."));
    }

    public static void afficher(java.awt.Component parent, DocumentImprimable document) {
        Window w = parent instanceof Window win ? win : javax.swing.SwingUtilities.getWindowAncestor(parent);
        new ApercuImpression(w, document).setVisible(true);
    }
}
