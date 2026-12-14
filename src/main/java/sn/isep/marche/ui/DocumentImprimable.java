package sn.isep.marche.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.util.ArrayList;
import java.util.List;

public class DocumentImprimable implements Printable {

    private static final Font F_TITRE = new Font("SansSerif", Font.BOLD, 16);
    private static final Font F_ENTETE = new Font("SansSerif", Font.BOLD, 12);
    private static final Font F_TEXTE = new Font("SansSerif", Font.PLAIN, 9);
    private static final Font F_GRAS = new Font("SansSerif", Font.BOLD, 9);
    private static final int HAUTEUR_LIGNE = 15;

    private final String titre;
    private final String numero;
    private final String date;
    private final List<String> infosGauche = new ArrayList<>();
    private final List<String> infosDroite = new ArrayList<>();
    private String[] colonnes = new String[0];
    private double[] largeurs = new double[0];
    private boolean[] aDroite = new boolean[0];
    private final List<String[]> lignes = new ArrayList<>();
    private final List<String[]> totaux = new ArrayList<>();
    private String piedDePage = "";
    private boolean grandFormat;

    public DocumentImprimable(String titre, String numero, String date) {
        this.titre = titre;
        this.numero = numero;
        this.date = date;
    }

    public DocumentImprimable gauche(String... infos) {
        infosGauche.addAll(List.of(infos));
        return this;
    }

    public DocumentImprimable droite(String... infos) {
        infosDroite.addAll(List.of(infos));
        return this;
    }

    public DocumentImprimable colonnes(String[] noms, double[] proportions, boolean[] alignesADroite) {
        this.colonnes = noms;
        this.largeurs = proportions;
        this.aDroite = alignesADroite;
        return this;
    }

    public DocumentImprimable ligne(String... valeurs) {
        lignes.add(valeurs);
        return this;
    }

    public DocumentImprimable total(String libelle, String valeur) {
        totaux.add(new String[]{libelle, valeur});
        return this;
    }

    public DocumentImprimable pied(String texte) {
        this.piedDePage = texte;
        return this;
    }

    public DocumentImprimable etiquette() {
        this.grandFormat = true;
        return this;
    }

    public String getTitre() {
        return titre + " " + numero;
    }

    private int debutTableau() {
        return 70 + 16 + Math.max(infosGauche.size(), infosDroite.size()) * 13 + 20;
    }

    private int lignesParPage(PageFormat pf, boolean premiere) {
        int haut = premiere ? debutTableau() + HAUTEUR_LIGNE : 40;
        int bas = 60 + totaux.size() * HAUTEUR_LIGNE;
        return Math.max(5, (int) ((pf.getImageableHeight() - haut - bas) / HAUTEUR_LIGNE));
    }

    public int nombrePages(PageFormat pf) {
        if (grandFormat) {
            return 1;
        }
        int premiere = lignesParPage(pf, true);
        if (lignes.size() <= premiere) {
            return 1;
        }
        return 1 + (int) Math.ceil((lignes.size() - premiere) / (double) lignesParPage(pf, false));
    }

    @Override
    public int print(Graphics graphics, PageFormat pf, int page) {
        if (page >= nombrePages(pf)) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.translate(pf.getImageableX(), pf.getImageableY());
        int largeur = (int) pf.getImageableWidth();
        g.setColor(Color.BLACK);
        if (grandFormat) {
            dessinerEtiquette(g, largeur);
        } else {
            dessinerPage(g, pf, page, largeur);
        }
        g.dispose();
        return PAGE_EXISTS;
    }

    private void dessinerPage(Graphics2D g, PageFormat pf, int page, int largeur) {
        int y;
        if (page == 0) {
            g.setColor(Theme.PRIMAIRE);
            g.fillRect(0, 0, largeur, 50);
            g.setColor(Color.WHITE);
            g.setFont(F_TITRE);
            g.drawString("PLACE DE MARCHÉ", 12, 22);
            g.setFont(F_TEXTE);
            g.drawString("Plateforme multi-vendeurs — Dakar, Sénégal", 12, 38);
            g.setFont(F_ENTETE);
            String t = titre + " N° " + numero;
            g.drawString(t, largeur - g.getFontMetrics().stringWidth(t) - 12, 22);
            g.setFont(F_TEXTE);
            String d = "Date : " + date;
            g.drawString(d, largeur - g.getFontMetrics().stringWidth(d) - 12, 38);
            g.setColor(Color.BLACK);
            y = 70 + 10;
            int yg = y;
            for (String s : infosGauche) {
                g.setFont(s.startsWith("*") ? F_GRAS : F_TEXTE);
                g.drawString(s.replaceFirst("^\\*", ""), 0, yg);
                yg += 13;
            }
            int yd = y;
            for (String s : infosDroite) {
                g.setFont(s.startsWith("*") ? F_GRAS : F_TEXTE);
                g.drawString(s.replaceFirst("^\\*", ""), largeur / 2 + 20, yd);
                yd += 13;
            }
            y = debutTableau();
        } else {
            g.setFont(F_TEXTE);
            g.drawString(titre + " N° " + numero + " (suite)", 0, 12);
            y = 30;
        }
        int[] xs = new int[colonnes.length + 1];
        double somme = 0;
        for (double l : largeurs) {
            somme += l;
        }
        for (int i = 0; i < colonnes.length; i++) {
            xs[i + 1] = xs[i] + (int) (largeur * largeurs[i] / somme);
        }
        g.setColor(Theme.PRIMAIRE_CLAIR);
        g.fillRect(0, y - 11, largeur, HAUTEUR_LIGNE);
        g.setColor(Color.BLACK);
        g.setFont(F_GRAS);
        for (int i = 0; i < colonnes.length; i++) {
            ecrire(g, colonnes[i], xs[i], xs[i + 1], y, aDroite[i]);
        }
        y += HAUTEUR_LIGNE;
        int premiere = lignesParPage(pf, true);
        int debut = page == 0 ? 0 : premiere + (page - 1) * lignesParPage(pf, false);
        int fin = Math.min(lignes.size(), page == 0 ? premiere : debut + lignesParPage(pf, false));
        g.setFont(F_TEXTE);
        for (int i = debut; i < fin; i++) {
            String[] l = lignes.get(i);
            for (int j = 0; j < l.length && j < colonnes.length; j++) {
                ecrire(g, l[j], xs[j], xs[j + 1], y, aDroite[j]);
            }
            g.setColor(new Color(0xDDDDDD));
            g.drawLine(0, y + 4, largeur, y + 4);
            g.setColor(Color.BLACK);
            y += HAUTEUR_LIGNE;
        }
        if (page == nombrePages(pf) - 1) {
            y += 6;
            g.setStroke(new BasicStroke(1f));
            g.drawLine(largeur / 2, y - 10, largeur, y - 10);
            for (String[] t : totaux) {
                g.setFont(t[0].startsWith("*") ? F_ENTETE : F_GRAS);
                ecrire(g, t[0].replaceFirst("^\\*", ""), largeur / 2, largeur * 3 / 4 + 20, y, false);
                ecrire(g, t[1], largeur * 3 / 4, largeur, y, true);
                y += HAUTEUR_LIGNE + 2;
            }
            g.setFont(F_TEXTE);
            g.setColor(Color.DARK_GRAY);
            g.drawString(piedDePage, 0, (int) pf.getImageableHeight() - 20);
        }
        g.setFont(F_TEXTE);
        g.setColor(Color.DARK_GRAY);
        String p = "Page " + (page + 1) + " / " + nombrePages(pf);
        g.drawString(p, largeur - g.getFontMetrics().stringWidth(p), (int) pf.getImageableHeight() - 5);
    }

    private void dessinerEtiquette(Graphics2D g, int largeur) {
        int h = 330;
        g.setStroke(new BasicStroke(2f));
        g.drawRect(0, 0, largeur - 1, h);
        g.setColor(Theme.PRIMAIRE);
        g.fillRect(0, 0, largeur, 40);
        g.setColor(Color.WHITE);
        g.setFont(F_TITRE);
        g.drawString("PLACE DE MARCHÉ — " + titre, 12, 26);
        g.setColor(Color.BLACK);
        g.setFont(F_ENTETE);
        g.drawString("N° " + numero + "   —   " + date, 12, 62);
        int y = 90;
        g.setFont(F_GRAS);
        g.drawString("EXPÉDITEUR", 12, y);
        g.drawString("DESTINATAIRE", largeur / 2, y);
        y += 18;
        int yg = y;
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (String s : infosGauche) {
            g.drawString(s, 12, yg);
            yg += 16;
        }
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        int yd = y;
        for (String s : infosDroite) {
            g.drawString(s, largeur / 2, yd);
            yd += 18;
        }
        g.setFont(F_TEXTE);
        int yl = Math.max(yg, yd) + 20;
        for (String[] l : lignes) {
            g.drawString(String.join("  ", l), 12, yl);
            yl += 13;
        }
        int x = 12;
        int yb = h - 60;
        for (char ch : numero.toCharArray()) {
            int largeurBarre = 1 + (ch % 3);
            g.fillRect(x, yb, largeurBarre, 40);
            x += largeurBarre + 2 + (ch % 2);
        }
        g.setFont(F_ENTETE);
        g.drawString(numero, x + 20, yb + 25);
    }

    private void ecrire(Graphics2D g, String texte, int x1, int x2, int y, boolean droite) {
        if (texte == null) {
            return;
        }
        FontMetrics fm = g.getFontMetrics();
        String t = texte;
        while (t.length() > 1 && fm.stringWidth(t) > x2 - x1 - 6) {
            t = t.substring(0, t.length() - 1);
        }
        int x = droite ? x2 - fm.stringWidth(t) - 3 : x1 + 3;
        g.drawString(t, x, y);
    }
}
