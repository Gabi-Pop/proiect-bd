package gestiuneit.view;

import gestiuneit.dao.ProiectDAO;
import gestiuneit.model.Proiect;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.Window;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class ProiectPanel {

    // Componentele din GUI Designer
    private JPanel proiectePanel;
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;
    private JPanel filtrePanel;
    private JTextField textCautare;
    private JLabel labelStare;
    private JComboBox<String> comboStare;
    private JPanel actiuniPanel;
    private JButton buttonAdauga;
    private JButton buttonModifica;
    private JButton buttonDetalii;
    private JButton buttonAnuleaza;
    private JButton buttonAlocare;
    private JButton buttonReimprospatare;
    private JButton buttonAproba;
    private JButton buttonRespinge;
    private JScrollPane scrollProiecte;
    private JTable tabelProiecte;

    private final ProiectDAO proiectDAO = new ProiectDAO();
    private final Utilizator utilizator;
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final boolean administrator;
    private final boolean manager;
    private final boolean client;

    public ProiectPanel(Utilizator utilizator) {
        this.utilizator = Objects.requireNonNull(utilizator);
        int rol = utilizator.getIdRol();
        administrator = rol == 1;
        manager = rol == 2;
        client = rol == 4;

        model = new DefaultTableModel(new String[]{
                "ID", "Denumire", "Client", "Manager", "Data inceput",
                "Data final", "Buget (RON)", "Stare"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int coloana) {
                return switch (coloana) {
                    case 0 -> Integer.class;
                    case 4, 5 -> LocalDate.class;
                    case 6 -> BigDecimal.class;
                    default -> String.class;
                };
            }
        };

        tabelProiecte.setModel(model);
        tabelProiecte.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabelProiecte.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelProiecte.getColumnModel().removeColumn(
                tabelProiecte.getColumnModel().getColumn(0));

        sorter = new TableRowSorter<>(model);
        tabelProiecte.setRowSorter(sorter);
        tabelProiecte.getTableHeader().setFont(tabelProiecte.getFont());

        configureazaButoane();
        configureazaFiltre();
        configureazaActiuni();
        incarcaProiecte();
    }

    private void configureazaButoane() {
        buttonAdauga.setVisible(administrator || client);
        buttonAdauga.setText(client ? "Trimite cerere" : "Adauga proiect");
        buttonModifica.setVisible(administrator || manager);
        buttonAnuleaza.setVisible(administrator);
        buttonAproba.setVisible(administrator);
        buttonRespinge.setVisible(administrator);
        buttonAlocare.setVisible(administrator || manager);

        actualizeazaButoane();
    }

    private void configureazaFiltre() {
        textCautare.putClientProperty(
                "JTextField.placeholderText", "Cauta dupa denumire sau client...");

        comboStare.removeAllItems();
        for (String stare : new String[]{
                "Toate starile", "In asteptare", "Planificat", "In lucru",
                "Finalizat", "Anulat", "Respins"
        }) {
            comboStare.addItem(stare);
        }
        comboStare.setSelectedIndex(0);
        comboStare.addActionListener(e -> aplicaFiltre());

        textCautare.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                aplicaFiltre();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                aplicaFiltre();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                aplicaFiltre();
            }
        });
    }

    private void configureazaActiuni() {
        tabelProiecte.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizeazaButoane();
            }
        });

        buttonAdauga.addActionListener(e -> {
            if (client) {
                deschideFormular(ProiectForm.Operatie.CERERE, null);
            } else if (administrator) {
                deschideFormular(ProiectForm.Operatie.CREARE_DIRECT, null);
            }
        });

        buttonModifica.addActionListener(e -> {
            if (administrator || manager) {
                deschideFormularSelectat(ProiectForm.Operatie.MODIFICARE);
            }
        });

        buttonAproba.addActionListener(e -> {
            if (administrator) {
                deschideFormularSelectat(ProiectForm.Operatie.APROBA);
            }
        });

        buttonRespinge.addActionListener(e -> respingeCerere());
        buttonAnuleaza.addActionListener(e -> anuleazaProiect());
        buttonDetalii.addActionListener(e -> afiseazaDetalii());
        buttonReimprospatare.addActionListener(e -> incarcaProiecte());

        buttonAlocare.addActionListener(e -> deschideAlocari());
    }

    private void incarcaProiecte() {
        try {
            List<Object[]> proiecte = proiectDAO.obtineProiecte(utilizator);
            model.setRowCount(0);

            for (Object[] date : proiecte) {
                model.addRow(new Object[]{
                        date[0], date[1], date[2], date[3], date[4],
                        date[5], date[6], denumireStare((String) date[7])
                });
            }

            aplicaFiltre();
            tabelProiecte.clearSelection();
            actualizeazaButoane();
        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    private static String denumireStare(String stare) {
        if (stare == null) return "-";
        return switch (stare) {
            case Proiect.IN_ASTEPTARE -> "In asteptare";
            case Proiect.PLANIFICAT -> "Planificat";
            case Proiect.IN_LUCRU -> "In lucru";
            case Proiect.FINALIZAT -> "Finalizat";
            case Proiect.ANULAT -> "Anulat";
            case Proiect.RESPINS -> "Respins";
            default -> stare;
        };
    }

    private void aplicaFiltre() {
        String cautare = textCautare.getText().trim().toLowerCase(Locale.ROOT);
        String stare = (String) comboStare.getSelectedItem();

        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> rand) {
                String denumire = rand.getStringValue(1).toLowerCase(Locale.ROOT);
                String numeClient = rand.getStringValue(2).toLowerCase(Locale.ROOT);
                String stareProiect = rand.getStringValue(7);

                return (denumire.contains(cautare) || numeClient.contains(cautare))
                        && (stare == null || stare.equals("Toate starile")
                        || stare.equals(stareProiect));
            }
        });
        actualizeazaButoane();
    }

    private int obtineIdSelectat(boolean afiseazaMesaj) {
        int rand = tabelProiecte.getSelectedRow();
        if (rand < 0) {
            if (afiseazaMesaj) {
                avertizare("Selecteaza mai intai un proiect!");
            }
            return -1;
        }
        int randModel = tabelProiecte.convertRowIndexToModel(rand);
        return ((Number) model.getValueAt(randModel, 0)).intValue();
    }

    private String stareSelectata() {
        int rand = tabelProiecte.getSelectedRow();
        if (rand < 0) return null;
        int randModel = tabelProiecte.convertRowIndexToModel(rand);
        return (String) model.getValueAt(randModel, 7);
    }

    private void actualizeazaButoane() {
        boolean selectat = obtineIdSelectat(false) > 0;
        String stare = stareSelectata();
        boolean activ = "Planificat".equals(stare) || "In lucru".equals(stare);
        boolean inAsteptare = "In asteptare".equals(stare);

        buttonDetalii.setEnabled(selectat);
        buttonModifica.setEnabled(selectat && activ && (administrator || manager));
        buttonAproba.setEnabled(selectat && inAsteptare && administrator);
        buttonRespinge.setEnabled(selectat && inAsteptare && administrator);
        buttonAnuleaza.setEnabled(selectat && activ && administrator);
        buttonAlocare.setEnabled(selectat && activ && (administrator || manager));
    }

    private void deschideFormularSelectat(ProiectForm.Operatie operatie) {
        int id = obtineIdSelectat(true);
        if (id == -1) return;

        try {
            Proiect proiect = proiectDAO.obtineProiectDupaId(id, utilizator);
            if (proiect == null) {
                avertizare("Proiectul nu mai este disponibil. Reimprospateaza lista.");
                incarcaProiecte();
                return;
            }

            if (operatie == ProiectForm.Operatie.APROBA
                    && !Proiect.IN_ASTEPTARE.equals(proiect.getStare())) {
                avertizare("Numai cererile in asteptare pot fi aprobate.");
                incarcaProiecte();
                return;
            }
            if (operatie == ProiectForm.Operatie.MODIFICARE
                    && !Proiect.PLANIFICAT.equals(proiect.getStare())
                    && !Proiect.IN_LUCRU.equals(proiect.getStare())) {
                avertizare("Acest proiect nu mai poate fi modificat.");
                incarcaProiecte();
                return;
            }

            deschideFormular(operatie, proiect);
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void deschideFormular(ProiectForm.Operatie operatie, Proiect proiect) {
        Window parinte = SwingUtilities.getWindowAncestor(proiectePanel);
        ProiectForm formular = new ProiectForm(parinte, utilizator, proiect, operatie);
        formular.setVisible(true);
        if (formular.isSalvat()) {
            incarcaProiecte();
        }
    }

    private void deschideAlocari() {
        if (!administrator && !manager) return;

        int id = obtineIdSelectat(true);
        if (id == -1) return;

        try {
            // Verificam proiectul inainte de alocare
            Proiect proiect = proiectDAO.obtineProiectDupaId(id, utilizator);
            if (proiect == null) {
                avertizare("Proiectul nu mai este disponibil.");
                incarcaProiecte();
                return;
            }

            if (!Proiect.PLANIFICAT.equals(proiect.getStare())
                    && !Proiect.IN_LUCRU.equals(proiect.getStare())) {
                avertizare("Alocarile sunt permise doar pentru proiectele active.");
                incarcaProiecte();
                return;
            }

            Window parinte = SwingUtilities.getWindowAncestor(proiectePanel);
            AlocareAngajatiForm formular =
                    new AlocareAngajatiForm(parinte, utilizator, proiect);
            formular.setVisible(true);
            incarcaProiecte();

        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
            incarcaProiecte();
        }
    }

    private void respingeCerere() {
        if (!administrator) return;
        int id = obtineIdSelectat(true);
        if (id == -1) return;

        String motiv = JOptionPane.showInputDialog(proiectePanel,
                "Introdu motivul respingerii cererii:",
                "Respinge cererea", JOptionPane.QUESTION_MESSAGE);
        if (motiv == null) return;
        if (motiv.isBlank()) {
            avertizare("Introdu motivul respingerii.");
            return;
        }

        try {
            if (proiectDAO.respingeCerere(id, motiv, utilizator)) {
                incarcaProiecte();
                mesaj("Cererea a fost respinsa.");
            } else {
                avertizare("Cererea nu mai este in asteptare.");
                incarcaProiecte();
            }
        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    private void anuleazaProiect() {
        if (!administrator) return;
        int id = obtineIdSelectat(true);
        if (id == -1) return;

        int raspuns = JOptionPane.showConfirmDialog(proiectePanel,
                "Sigur doresti sa anulezi proiectul selectat?\n"
                        + "Proiectul va ramane in istoricul firmei.",
                "Confirmare anulare", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (raspuns != JOptionPane.YES_OPTION) return;

        try {
            if (proiectDAO.anuleazaProiect(id, utilizator)) {
                incarcaProiecte();
                mesaj("Proiectul a fost anulat.");
            } else {
                avertizare("Proiectul nu mai poate fi anulat.");
                incarcaProiecte();
            }
        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    private void afiseazaDetalii() {
        int id = obtineIdSelectat(true);
        if (id == -1) return;

        try {
            Proiect proiect = proiectDAO.obtineProiectDupaId(id, utilizator);
            if (proiect == null) {
                avertizare("Proiectul nu mai este disponibil.");
                incarcaProiecte();
                return;
            }

            String detalii = "ID: " + proiect.getIdProiect()
                    + "\nDenumire: " + proiect.getDenumire()
                    + "\nClient: " + proiect.getDenumireClient()
                    + "\nManager: " + proiect.getNumeManager()
                    + "\nStare: " + denumireStare(proiect.getStare())
                    + "\nData inceput: " + textSauLiniuta(proiect.getDataInceput())
                    + "\nData final: " + textSauLiniuta(proiect.getDataFinal())
                    + "\nBuget (RON): " + textSauLiniuta(proiect.getBuget())
                    + "\nData solicitarii: " + textSauLiniuta(proiect.getDataSolicitare())
                    + "\nDescriere: " + textSauLiniuta(proiect.getDescriere())
                    + "\nMotiv respingere: " + textSauLiniuta(proiect.getMotivRespingere());

            JTextArea zonaText = new JTextArea(detalii, 15, 44);
            zonaText.setEditable(false);
            zonaText.setLineWrap(true);
            zonaText.setWrapStyleWord(true);
            zonaText.setBackground(UIManager.getColor("Panel.background"));
            zonaText.setFont(UIManager.getFont("Label.font"));
            JOptionPane.showMessageDialog(proiectePanel, new JScrollPane(zonaText),
                    "Detalii proiect", JOptionPane.INFORMATION_MESSAGE);

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private static String textSauLiniuta(Object valoare) {
        if (valoare == null || valoare.toString().isBlank()) return "-";
        return valoare.toString();
    }

    private void mesaj(String text) {
        JOptionPane.showMessageDialog(proiectePanel, text);
    }

    private void avertizare(String text) {
        JOptionPane.showMessageDialog(proiectePanel, text,
                "Atentie", JOptionPane.WARNING_MESSAGE);
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(proiectePanel,
                "Operatia nu a putut fi efectuata.\n" + e.getMessage(),
                "Eroare baza de date", JOptionPane.ERROR_MESSAGE);
    }

    public JPanel getProiectePanel() {
        return proiectePanel;
    }
}