package gestiuneit.view;

import gestiuneit.dao.ClientDAO;
import gestiuneit.model.Client;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.Window;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

public class ClientiPanel {

    // Componentele din GUI Designer
    private JPanel clientiPanel;
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;
    private JPanel filtrePanel;
    private JTextField textCautare;
    private JPanel actiuniPanel;
    private JButton buttonAdauga;
    private JButton buttonModifica;
    private JButton buttonSterge;
    private JButton buttonDetalii;
    private JButton buttonReimprospatare;
    private JScrollPane scrollClienti;
    private JTable tabelClienti;

    private final ClientDAO clientDAO = new ClientDAO();
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final boolean esteAdministrator;

    public ClientiPanel(Utilizator utilizator) {

        model = new DefaultTableModel(
                new String[]{"ID", "Denumire", "Email", "Telefon", "Cont"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 0 ? Integer.class : String.class;
            }
        };

        tabelClienti.setModel(model);
        tabelClienti.getColumnModel().removeColumn(
                tabelClienti.getColumnModel().getColumn(0)
        );
        tabelClienti.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Sortarea si filtrarea tabelului
        sorter = new TableRowSorter<>(model);
        tabelClienti.setRowSorter(sorter);
        tabelClienti.getTableHeader().setFont(tabelClienti.getFont());

        esteAdministrator = utilizator.getIdRol() == 1;
        buttonAdauga.setVisible(esteAdministrator);
        buttonModifica.setVisible(esteAdministrator);
        buttonSterge.setVisible(esteAdministrator);

        // Actualizam butoanele la schimbarea selectiei
        tabelClienti.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizeazaButoane();
            }
        });
        actualizeazaButoane();

        textCautare.putClientProperty(
                "JTextField.placeholderText", "Cauta dupa denumire..."
        );

        textCautare.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                aplicaFiltru();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                aplicaFiltru();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                aplicaFiltru();
            }
        });

        if (esteAdministrator) {
            buttonAdauga.addActionListener(e -> deschideFormular(null));

            buttonModifica.addActionListener(e -> {
                int id = obtineIdClientSelectat();
                if (id == -1) return;

                try {
                    Client client = clientDAO.obtineClientDupaId(id);
                    if (client == null) {
                        afiseazaMesaj("Clientul nu mai exista. Reimprospateaza lista.");
                        incarcaClienti();
                        return;
                    }
                    deschideFormular(client);
                } catch (SQLException ex) {
                    afiseazaEroare(ex);
                }
            });

            buttonSterge.addActionListener(e -> stergeClientSelectat());
        }

        buttonDetalii.addActionListener(e -> afiseazaDetalii());
        buttonReimprospatare.addActionListener(e -> incarcaClienti());

        incarcaClienti();
    }

    private void actualizeazaButoane() {
        boolean selectat = tabelClienti.getSelectedRow() >= 0;
        buttonModifica.setEnabled(esteAdministrator && selectat);
        buttonSterge.setEnabled(esteAdministrator && selectat);
        buttonDetalii.setEnabled(selectat);
    }

    private void incarcaClienti() {
        try {
            // Citim clientii din baza de date
            List<Object[]> clienti = clientDAO.obtineClienti();
            model.setRowCount(0);

            for (Object[] client : clienti) {
                model.addRow(client);
            }

            aplicaFiltru();
            tabelClienti.clearSelection();
            actualizeazaButoane();
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void aplicaFiltru() {
        String cautare = textCautare.getText().trim().toLowerCase(Locale.ROOT);

        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(
                    Entry<? extends DefaultTableModel, ? extends Integer> entry) {

                // Cautam numai dupa denumire
                return entry.getStringValue(1)
                        .toLowerCase(Locale.ROOT).contains(cautare);
            }
        });
    }

    private int obtineIdClientSelectat() {
        int rand = tabelClienti.getSelectedRow();

        if (rand == -1) {
            afiseazaMesaj("Selecteaza mai intai un client!");
            return -1;
        }

        int randModel = tabelClienti.convertRowIndexToModel(rand);
        return ((Number) model.getValueAt(randModel, 0)).intValue();
    }

    private void deschideFormular(Client clientExistent) {
        Window parinte = SwingUtilities.getWindowAncestor(clientiPanel);
        ClientForm formular = new ClientForm(parinte, clientExistent);
        formular.setVisible(true);

        Client client = formular.getClientSalvat();
        if (client == null) return;

        try {
            if (clientExistent == null) {
                clientDAO.adaugaClient(client);
            } else if (!clientDAO.modificaClient(client)) {
                afiseazaMesaj("Clientul nu mai exista in baza de date.");
                incarcaClienti();
                return;
            }

            incarcaClienti();
            afiseazaMesaj(clientExistent == null
                    ? "Clientul a fost adaugat."
                    : "Datele clientului au fost modificate.");

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void stergeClientSelectat() {
        int id = obtineIdClientSelectat();
        if (id == -1) return;

        try {
            // Nu stergem clientii cu date asociate
            String motiv = clientDAO.motivBlocareStergere(id);
            if (motiv != null) {
                afiseazaMesaj(motiv);
                return;
            }

            int alegere = JOptionPane.showConfirmDialog(
                    clientiPanel,
                    "Sigur doresti sa stergi clientul selectat?",
                    "Confirmare stergere",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );

            if (alegere != JOptionPane.YES_OPTION) return;

            if (clientDAO.stergeClient(id)) {
                incarcaClienti();
                afiseazaMesaj("Clientul a fost sters.");
            } else {
                String motivActual = clientDAO.motivBlocareStergere(id);
                afiseazaMesaj(motivActual == null
                        ? "Clientul nu mai exista in baza de date."
                        : motivActual);
                incarcaClienti();
            }

        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                afiseazaMesaj("Clientul are date asociate si nu poate fi sters.");
            } else {
                afiseazaEroare(e);
            }
        }
    }

    private void afiseazaDetalii() {
        int id = obtineIdClientSelectat();
        if (id == -1) return;

        try {
            Client client = clientDAO.obtineClientDupaId(id);
            if (client == null) {
                afiseazaMesaj("Clientul nu mai exista in baza de date.");
                incarcaClienti();
                return;
            }

            int randModel = tabelClienti.convertRowIndexToModel(
                    tabelClienti.getSelectedRow()
            );
            String cont = model.getValueAt(randModel, 4).toString();

            JOptionPane.showMessageDialog(
                    clientiPanel,
                    "Denumire: " + client.getDenumire()
                            + "\nEmail: " + client.getEmail()
                            + "\nTelefon: " + (
                            client.getTelefon() == null
                                    ? "-" : client.getTelefon())
                            + "\nAdresa: " + (
                            client.getAdresa() == null
                                    ? "-" : client.getAdresa())
                            + "\nCont: " + cont,
                    "Detalii client",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void afiseazaMesaj(String mesaj) {
        JOptionPane.showMessageDialog(clientiPanel, mesaj);
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(
                clientiPanel,
                "Operatia nu a putut fi efectuata.\n" + e.getMessage(),
                "Eroare baza de date",
                JOptionPane.ERROR_MESSAGE
        );
    }

    public JPanel getClientiPanel() {
        return clientiPanel;
    }
}
