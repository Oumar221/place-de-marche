package sn.isep.marche.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

public class Tableau<T> extends AbstractTableModel {

    private final String[] colonnes;
    private final List<Function<T, Object>> valeurs = new ArrayList<>();
    private List<T> lignes = new ArrayList<>();
    private final JTable table;

    @SafeVarargs
    public Tableau(String[] colonnes, Function<T, Object>... extracteurs) {
        this.colonnes = colonnes;
        this.valeurs.addAll(List.of(extracteurs));
        this.table = new JTable(this);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setGridColor(new Color(0xE0E0E0));
        table.getTableHeader().setBackground(Theme.PRIMAIRE_CLAIR);
        table.setFillsViewportHeight(true);
    }

    public Tableau<T> largeurs(int... valeurs) {
        for (int i = 0; i < valeurs.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(valeurs[i]);
        }
        return this;
    }

    public void remplir(List<T> donnees) {
        this.lignes = new ArrayList<>(donnees);
        fireTableDataChanged();
    }

    public T selection() {
        int vue = table.getSelectedRow();
        if (vue < 0) {
            return null;
        }
        return lignes.get(table.convertRowIndexToModel(vue));
    }

    public List<T> lignes() {
        return lignes;
    }

    public JTable table() {
        return table;
    }

    public JScrollPane defilement() {
        JScrollPane sp = new JScrollPane(table);
        sp.setPreferredSize(new Dimension(600, 300));
        return sp;
    }

    @Override
    public int getRowCount() {
        return lignes.size();
    }

    @Override
    public int getColumnCount() {
        return colonnes.length;
    }

    @Override
    public String getColumnName(int col) {
        return colonnes[col];
    }

    @Override
    public Class<?> getColumnClass(int col) {
        if (lignes.isEmpty()) {
            return Object.class;
        }
        Object v = getValueAt(0, col);
        return v == null ? Object.class : v.getClass();
    }

    @Override
    public Object getValueAt(int ligne, int col) {
        return valeurs.get(col).apply(lignes.get(ligne));
    }
}
