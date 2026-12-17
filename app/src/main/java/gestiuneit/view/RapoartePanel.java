package gestiuneit.view;

import gestiuneit.dao.RaportDAO;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;

public class RapoartePanel {

    // Componentele create in GUI Designer
    private JPanel rapoartePanel;
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;
    private JPanel filtrePanel;
    private JLabel labelTipRaport;
    private JComboBox<RaportDAO.TipRaport> comboTipRaport;
    private JLabel labelProiect;
    private JComboBox<RaportDAO.Optiune> comboProiect;
    private JLabel labelAngajat;
    private JComboBox<RaportDAO.Optiune> comboAngajat;
    private JLabel labelStare;
    private JComboBox<RaportDAO.Stare> comboStare;
    private JLabel labelPerioada;
    private JTextField textDataStart;
    private JTextField textDataSfarsit;
    private JButton buttonGenereaza;
    private JButton buttonExport;
    private JScrollPane scrollDate;
    private JTable tabelDate;

    // Cele trei casete de rezumat
    private JPanel rezumatPanel;
    private JPanel cardRezultate;
    private JPanel cardTotalOre;
    private JPanel cardFinalizate;
    private JLabel labelRezumat;
    private JLabel labelRezultat;
    private JLabel labelRezultate;
    private JLabel labelValTotRezultate;
    private JLabel labelValTotRezultat;
    private JLabel labelTotalOre;
    private JLabel labelValTotOre;
    private JLabel labelFinalizate;
    private JLabel labelValTotFinalizate;

    private static class ModelRaport extends DefaultTableModel {
        private Class<?>[] tipuri = {};

        void seteazaColoane(String[] coloane, Class<?>[] tipuri) {
            this.tipuri = tipuri.clone();
            setDataVector(new Object[0][0], coloane);
        }

        @Override
        public boolean isCellEditable(int rand, int coloana) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int coloana) {
            if (coloana >= 0 && coloana < tipuri.length) return tipuri[coloana];
            return Object.class;
        }
    }

    private final RaportDAO raportDAO = new RaportDAO();
    private final Utilizator utilizator;
    private final ModelRaport model = new ModelRaport();
    private boolean actualizezOptiuni;
    private RaportDAO.Rezultat raportGenerat;

    public RapoartePanel(Utilizator utilizator) {
        this.utilizator = Objects.requireNonNull(utilizator);
        if (utilizator.getIdRol() != 1 && utilizator.getIdRol() != 2) {
            throw new IllegalArgumentException("Nu ai acces la Rapoarte.");
        }

        tabelDate.setModel(model);
        tabelDate.setAutoCreateRowSorter(true);
        tabelDate.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabelDate.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelDate.getTableHeader().setFont(tabelDate.getFont());

        incarcaOptiuni();
        configureazaActiuni();
        actualizeazaTipRaport();
    }

    public JPanel getRapoartePanel() {
        return rapoartePanel;
    }

    private void incarcaOptiuni() {
        actualizezOptiuni = true;
        try {
            comboTipRaport.removeAllItems();
            for (RaportDAO.TipRaport tip : RaportDAO.TipRaport.values()) {
                comboTipRaport.addItem(tip);
            }
            comboTipRaport.setSelectedItem(RaportDAO.TipRaport.PROIECTE);

            comboProiect.removeAllItems();
            comboProiect.addItem(new RaportDAO.Optiune(0, "Toate proiectele"));
            for (RaportDAO.Optiune proiect : raportDAO.obtineProiecte(utilizator)) {
                comboProiect.addItem(proiect);
            }

            comboAngajat.removeAllItems();
            comboAngajat.addItem(new RaportDAO.Optiune(0, "Toti angajatii"));
            for (RaportDAO.Optiune angajat :
                    raportDAO.obtineAngajatiPontaj(utilizator)) {
                comboAngajat.addItem(angajat);
            }
        } catch (SQLException e) {
            afiseazaEroare(e);
        } finally {
            actualizezOptiuni = false;
        }
    }

    private void configureazaActiuni() {
        comboTipRaport.addActionListener(e -> {
            if (!actualizezOptiuni) actualizeazaTipRaport();
        });
        comboProiect.addActionListener(e -> invalideazaRaport());
        comboAngajat.addActionListener(e -> invalideazaRaport());
        comboStare.addActionListener(e -> {
            if (!actualizezOptiuni) invalideazaRaport();
        });

        DocumentListener schimbareDate = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { invalideazaRaport(); }

            @Override
            public void removeUpdate(DocumentEvent e) { invalideazaRaport(); }

            @Override
            public void changedUpdate(DocumentEvent e) { invalideazaRaport(); }
        };
        textDataStart.getDocument().addDocumentListener(schimbareDate);
        textDataSfarsit.getDocument().addDocumentListener(schimbareDate);

        buttonGenereaza.addActionListener(e -> genereazaRaport());
        buttonExport.addActionListener(e -> exportaCSV());
    }

    private void actualizeazaTipRaport() {
        RaportDAO.TipRaport tip =
                (RaportDAO.TipRaport) comboTipRaport.getSelectedItem();
        if (tip == null) return;

        boolean estePontaj = tip == RaportDAO.TipRaport.PONTAJ;
        labelAngajat.setVisible(estePontaj);
        comboAngajat.setVisible(estePontaj);
        labelStare.setVisible(!estePontaj);
        comboStare.setVisible(!estePontaj);

        actualizezOptiuni = true;
        try {
            comboStare.removeAllItems();
            comboStare.addItem(new RaportDAO.Stare("", "Toate starile"));
            for (RaportDAO.Stare stare : RaportDAO.obtineStari(tip)) {
                comboStare.addItem(stare);
            }
            comboStare.setSelectedIndex(0);
        } finally {
            actualizezOptiuni = false;
        }
        filtrePanel.revalidate();
        filtrePanel.repaint();
        invalideazaRaport();
    }

    private void invalideazaRaport() {
        if (actualizezOptiuni) return;
        raportGenerat = null;
        buttonExport.setEnabled(false);
        RaportDAO.TipRaport tip =
                (RaportDAO.TipRaport) comboTipRaport.getSelectedItem();
        if (tip == null) return;
        model.seteazaColoane(RaportDAO.obtineColoane(tip), RaportDAO.obtineTipuri(tip));
        actualizeazaRezumat(tip, "0", "0", "0");
    }

    private void genereazaRaport() {
        try {
            RaportDAO.TipRaport tip =
                    (RaportDAO.TipRaport) comboTipRaport.getSelectedItem();
            RaportDAO.Optiune proiect =
                    (RaportDAO.Optiune) comboProiect.getSelectedItem();
            RaportDAO.Optiune angajat =
                    (RaportDAO.Optiune) comboAngajat.getSelectedItem();
            RaportDAO.Stare stare = (RaportDAO.Stare) comboStare.getSelectedItem();
            if (tip == null) throw new IllegalArgumentException("Selecteaza un raport.");

            RaportDAO.Filtre filtre = new RaportDAO.Filtre(
                    proiect == null ? 0 : proiect.id(),
                    tip == RaportDAO.TipRaport.PONTAJ && angajat != null ? angajat.id() : 0,
                    tip != RaportDAO.TipRaport.PONTAJ && stare != null
                            && !stare.cod().isBlank() ? stare.cod() : null,
                    citesteData(textDataStart.getText()),
                    citesteData(textDataSfarsit.getText())
            );

            RaportDAO.Rezultat rezultat = raportDAO.genereaza(tip, filtre, utilizator);
            model.seteazaColoane(rezultat.coloane(), rezultat.tipuri());
            for (Object[] rand : rezultat.randuri()) model.addRow(rand);

            RaportDAO.Rezumat r = rezultat.rezumat();
            seteazaRezumat(r.titlu1(), r.valoare1(),
                    r.titlu2(), r.valoare2(), r.titlu3(), r.valoare3());
            raportGenerat = rezultat;
            buttonExport.setEnabled(true);
        } catch (DateTimeParseException e) {
            avertizare("Datele trebuie scrise in formatul yyyy-MM-dd.");
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private static LocalDate citesteData(String text) {
        if (text == null || text.isBlank()) return null;
        return LocalDate.parse(text.trim());
    }

    private void actualizeazaRezumat(RaportDAO.TipRaport tip,
                                     String valoare1, String valoare2,
                                     String valoare3) {
        switch (tip) {
            case PROIECTE -> seteazaRezumat(
                    "Proiecte", valoare1, "Buget (RON)", valoare2,
                    "Finalizate", valoare3);
            case PONTAJ -> seteazaRezumat(
                    "Inregistrari", valoare1, "Total ore", valoare2,
                    "Angajati", valoare3);
            case LIVRABILE -> seteazaRezumat(
                    "Livrabile", valoare1, "Predate", valoare2,
                    "In pregatire", valoare3);
            case PROBLEME -> seteazaRezumat(
                    "Probleme", valoare1, "Rezolvate", valoare2,
                    "Nerezolvate", valoare3);
        }
    }

    private void seteazaRezumat(String titlu1, String valoare1,
                                String titlu2, String valoare2,
                                String titlu3, String valoare3) {
        JLabel primulTitlu = labelRezultat != null ? labelRezultat : labelRezultate;
        JLabel primaValoare = labelValTotRezultate != null
                ? labelValTotRezultate : labelValTotRezultat;
        if (primulTitlu != null) primulTitlu.setText(titlu1);
        if (primaValoare != null) primaValoare.setText(valoare1);
        if (labelTotalOre != null) labelTotalOre.setText(titlu2);
        if (labelValTotOre != null) labelValTotOre.setText(valoare2);
        if (labelFinalizate != null) labelFinalizate.setText(titlu3);
        if (labelValTotFinalizate != null) labelValTotFinalizate.setText(valoare3);
    }

    private void exportaCSV() {
        if (raportGenerat == null) {
            avertizare("Genereaza mai intai raportul.");
            return;
        }

        RaportDAO.TipRaport tip =
                (RaportDAO.TipRaport) comboTipRaport.getSelectedItem();
        JFileChooser alegereFisier = new JFileChooser();
        alegereFisier.setDialogTitle("Salveaza raport CSV");
        alegereFisier.setFileFilter(new FileNameExtensionFilter("Fisier CSV", "csv"));
        String nume = tip == null ? "raport" : "raport_" + tip.name().toLowerCase();
        alegereFisier.setSelectedFile(new File(nume + ".csv"));
        if (alegereFisier.showSaveDialog(rapoartePanel)
                != JFileChooser.APPROVE_OPTION) return;

        File fisier = alegereFisier.getSelectedFile();
        if (!fisier.getName().toLowerCase().endsWith(".csv")) {
            fisier = new File(fisier.getParentFile(), fisier.getName() + ".csv");
        }
        if (fisier.exists()) {
            int confirmare = JOptionPane.showConfirmDialog(
                    rapoartePanel, "Fisierul exista deja. Il suprascrii?",
                    "Confirmare", JOptionPane.YES_NO_OPTION);
            if (confirmare != JOptionPane.YES_OPTION) return;
        }

        try {
            scrieCSV(fisier.toPath(), raportGenerat);
            JOptionPane.showMessageDialog(
                    rapoartePanel, "Raportul a fost exportat.",
                    "Export finalizat", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(
                    rapoartePanel, "Nu s-a putut salva raportul: " + e.getMessage(),
                    "Eroare export", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void scrieCSV(Path destinatie, RaportDAO.Rezultat raport)
            throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(
                destinatie, StandardCharsets.UTF_8)) {
            // BOM pentru caractere romanesti in Excel.
            writer.write('\uFEFF');
            scrieRand(writer, raport.coloane());
            for (Object[] rand : raport.randuri()) {
                String[] valori = new String[rand.length];
                for (int i = 0; i < rand.length; i++) {
                    Object v = rand[i];
                    valori[i] = v == null ? "" : v instanceof BigDecimal b
                            ? b.toPlainString() : v.toString();
                }
                scrieRand(writer, valori);
            }
        }
    }

    private static void scrieRand(BufferedWriter writer, String[] valori)
            throws IOException {
        for (int i = 0; i < valori.length; i++) {
            if (i > 0) writer.write(';');
            String text = valori[i] == null ? "" : valori[i];
            // Evitam interpretarea textelor ca formule in Excel.
            String inceput = text.stripLeading();
            if (inceput.startsWith("=") || inceput.startsWith("+")
                    || inceput.startsWith("-") || inceput.startsWith("@")) {
                text = "'" + text;
            }
            writer.write('"');
            writer.write(text.replace("\"", "\"\""));
            writer.write('"');
        }
        writer.newLine();
    }

    private void avertizare(String mesaj) {
        JOptionPane.showMessageDialog(
                rapoartePanel, mesaj, "Atentie", JOptionPane.WARNING_MESSAGE);
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(
                rapoartePanel, "Eroare la baza de date: " + e.getMessage(),
                "Eroare", JOptionPane.ERROR_MESSAGE);
    }
}
