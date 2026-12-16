package gestiuneit.view;

import gestiuneit.dao.ProiectDAO;
import gestiuneit.model.Proiect;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import java.awt.Dialog;
import java.awt.Window;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;

public class ProiectForm extends JDialog {

    public enum Operatie {
        CERERE, CREARE_DIRECT, MODIFICARE, APROBA
    }

    // Componentele din GUI Designer
    private JPanel formularPanel;
    private JLabel labelTitlu;
    private JLabel labelSubtitlu;
    private JLabel labelDenumire;
    private JTextField textDenumire;
    private JLabel labelDescriere;
    private JScrollPane scrollDescriere;
    private JTextArea textDescriere;
    private JLabel labelDataInceput;
    private JTextField textDataInceput;
    private JLabel labelDataFinal;
    private JTextField textDataFinal;
    private JLabel labelBuget;
    private JTextField textBuget;
    private JPanel panelAdministrare;
    private JLabel labelClient;
    private JComboBox<ProiectDAO.Optiune> comboClient;
    private JLabel labelManager;
    private JComboBox<ProiectDAO.Optiune> comboManager;
    private JLabel labelStare;
    private JComboBox<StareOptiune> comboStare;
    private JButton buttonSalveaza;
    private JButton buttonAnuleaza;

    private record StareOptiune(String cod, String denumire) {
        @Override
        public String toString() {
            return denumire;
        }
    }

    private final ProiectDAO proiectDAO = new ProiectDAO();
    private final Utilizator utilizator;
    private final Proiect proiectExistent;
    private final Operatie operatie;
    private boolean salvat;

    public ProiectForm(Window parinte, Utilizator utilizator,
                       Proiect proiectExistent, Operatie operatie) {
        super(parinte, titluOperatie(operatie), Dialog.ModalityType.APPLICATION_MODAL);

        this.utilizator = Objects.requireNonNull(utilizator);
        this.operatie = Objects.requireNonNull(operatie);
        this.proiectExistent = proiectExistent;

        if ((operatie == Operatie.APROBA || operatie == Operatie.MODIFICARE)
                && proiectExistent == null) {
            throw new IllegalArgumentException("Lipsesc datele proiectului.");
        }

        setContentPane(formularPanel);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);

        configureazaFormular();
        buttonSalveaza.addActionListener(e -> salveaza());
        buttonAnuleaza.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(buttonSalveaza);

        pack();
        setLocationRelativeTo(parinte);
    }

    private static String titluOperatie(Operatie operatie) {
        return switch (operatie) {
            case CERERE -> "Trimite cerere de proiect";
            case CREARE_DIRECT -> "Adauga proiect";
            case MODIFICARE -> "Modifica proiect";
            case APROBA -> "Aproba cererea de proiect";
        };
    }

    private void configureazaFormular() {
        labelTitlu.setText(titluOperatie(operatie));
        labelSubtitlu.setText(switch (operatie) {
            case CERERE -> "Completeaza cererea pentru firma ta.";
            case CREARE_DIRECT -> "Creeaza direct un proiect aprobat.";
            case MODIFICARE -> "Actualizeaza datele proiectului.";
            case APROBA -> "Verifica datele si selecteaza managerul.";
        });

        if (proiectExistent != null) {
            textDenumire.setText(proiectExistent.getDenumire());
            textDescriere.setText(proiectExistent.getDescriere() == null
                    ? "" : proiectExistent.getDescriere());
            textDataInceput.setText(dataText(proiectExistent.getDataInceput()));
            textDataFinal.setText(dataText(proiectExistent.getDataFinal()));
            textBuget.setText(proiectExistent.getBuget() == null
                    ? "" : proiectExistent.getBuget().toPlainString());
        }

        // Pentru client nu afisam campurile administrative
        if (operatie == Operatie.CERERE) {
            panelAdministrare.setVisible(false);
            buttonSalveaza.setText("Trimite cerere");
            return;
        }

        // Managerul poate modifica starea, nu clientul sau managerul alocat
        boolean esteManager = utilizator.getIdRol() == 2;
        if (esteManager && operatie == Operatie.MODIFICARE) {
            labelClient.setVisible(false);
            comboClient.setVisible(false);
            labelManager.setVisible(false);
            comboManager.setVisible(false);
        }

        try {
            if (!esteManager) {
                incarcaOptiuni(comboClient, proiectDAO.obtineClienti());
                incarcaOptiuni(comboManager, proiectDAO.obtineManageri());

                if (proiectExistent != null) {
                    selecteazaOptiune(comboClient, proiectExistent.getIdClient());
                    if (proiectExistent.getIdManager() != null) {
                        selecteazaOptiune(comboManager, proiectExistent.getIdManager());
                    }
                }

                if (operatie == Operatie.CREARE_DIRECT) {
                    comboClient.setSelectedIndex(-1);
                    comboManager.setSelectedIndex(-1);
                }
                if (operatie == Operatie.APROBA) {
                    comboClient.setEnabled(false);
                    comboManager.setSelectedIndex(-1);
                    buttonSalveaza.setText("Aproba cererea");
                }
                if (operatie == Operatie.MODIFICARE) {
                    // Pastram clientul initial al proiectului
                    comboClient.setEnabled(false);
                }
            }

            comboStare.removeAllItems();
            if (operatie == Operatie.CREARE_DIRECT || operatie == Operatie.APROBA) {
                comboStare.addItem(new StareOptiune(Proiect.PLANIFICAT, "Planificat"));
                comboStare.setEnabled(false);
            } else {
                comboStare.addItem(new StareOptiune(Proiect.PLANIFICAT, "Planificat"));
                comboStare.addItem(new StareOptiune(Proiect.IN_LUCRU, "In lucru"));
                comboStare.addItem(new StareOptiune(Proiect.FINALIZAT, "Finalizat"));
                if (proiectExistent != null) {
                    for (int i = 0; i < comboStare.getItemCount(); i++) {
                        StareOptiune stare = comboStare.getItemAt(i);
                        if (stare.cod().equals(proiectExistent.getStare())) {
                            comboStare.setSelectedIndex(i);
                            break;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            buttonSalveaza.setEnabled(false);
            afiseazaEroare(e);
        }
    }

    private void incarcaOptiuni(JComboBox<ProiectDAO.Optiune> combo,
                                java.util.List<ProiectDAO.Optiune> optiuni) {
        combo.removeAllItems();
        for (ProiectDAO.Optiune optiune : optiuni) {
            combo.addItem(optiune);
        }
        combo.setSelectedIndex(-1);
    }

    private void selecteazaOptiune(JComboBox<ProiectDAO.Optiune> combo, int id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).id() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private static String dataText(LocalDate data) {
        return data == null ? "" : data.toString();
    }

    private LocalDate citesteData(JTextField camp, String numeCamp) {
        String text = camp.getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    numeCamp + " trebuie sa fie o data valida in format yyyy-MM-dd.");
        }
    }

    private BigDecimal citesteBuget() {
        String text = textBuget.getText().trim().replace(',', '.');
        if (text.isEmpty()) {
            return null;
        }
        try {
            BigDecimal buget = new BigDecimal(text);
            if (buget.signum() < 0 || buget.scale() > 2
                    || buget.compareTo(new BigDecimal("9999999999.99")) > 0) {
                throw new IllegalArgumentException(
                        "Bugetul trebuie sa fie pozitiv, cu maximum 2 zecimale.");
            }
            return buget;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Introdu un buget numeric valid.");
        }
    }

    private Proiect citesteProiect() {
        String denumire = textDenumire.getText().trim();
        if (denumire.isEmpty() || denumire.length() > 100) {
            throw new IllegalArgumentException("Denumirea trebuie sa aiba 1-100 caractere.");
        }

        Proiect proiect = new Proiect();
        proiect.setIdProiect(proiectExistent == null ? 0 : proiectExistent.getIdProiect());
        proiect.setDenumire(denumire);
        proiect.setDescriere(textDescriere.getText().trim());
        proiect.setDataInceput(citesteData(textDataInceput, "Data inceput"));
        proiect.setDataFinal(citesteData(textDataFinal, "Data final"));
        proiect.setBuget(citesteBuget());

        if (proiect.getDataInceput() != null && proiect.getDataFinal() != null
                && proiect.getDataFinal().isBefore(proiect.getDataInceput())) {
            throw new IllegalArgumentException("Data finala nu poate preceda data inceperii.");
        }

        if (operatie == Operatie.CERERE) {
            proiect.setStare(Proiect.IN_ASTEPTARE);
        } else {
            if (operatie == Operatie.MODIFICARE && utilizator.getIdRol() == 2) {
                proiect.setIdClient(proiectExistent.getIdClient());
                proiect.setIdManager(proiectExistent.getIdManager());
            } else {
                ProiectDAO.Optiune client =
                        (ProiectDAO.Optiune) comboClient.getSelectedItem();
                ProiectDAO.Optiune manager =
                        (ProiectDAO.Optiune) comboManager.getSelectedItem();

                if (client == null) {
                    throw new IllegalArgumentException("Selecteaza un client.");
                }
                if (manager == null) {
                    throw new IllegalArgumentException("Selecteaza un manager de proiect.");
                }
                proiect.setIdClient(client.id());
                proiect.setIdManager(manager.id());
            }

            if (operatie == Operatie.CREARE_DIRECT || operatie == Operatie.APROBA) {
                proiect.setStare(Proiect.PLANIFICAT);
            } else {
                StareOptiune stare = (StareOptiune) comboStare.getSelectedItem();
                if (stare == null) {
                    throw new IllegalArgumentException("Selecteaza starea proiectului.");
                }
                proiect.setStare(stare.cod());
            }
        }
        return proiect;
    }

    private void salveaza() {
        try {
            Proiect proiect = citesteProiect();
            boolean reusit = switch (operatie) {
                case CERERE -> proiectDAO.trimiteCerere(proiect, utilizator) > 0;
                case CREARE_DIRECT -> proiectDAO.creeazaProiectDirect(proiect, utilizator) > 0;
                case MODIFICARE -> proiectDAO.modificaProiect(proiect, utilizator);
                case APROBA -> proiectDAO.aprobaCerere(proiect, utilizator);
            };

            if (!reusit) {
                JOptionPane.showMessageDialog(this,
                        "Proiectul nu mai poate fi actualizat. Reimprospateaza lista.",
                        "Atentie", JOptionPane.WARNING_MESSAGE);
                return;
            }

            salvat = true;
            JOptionPane.showMessageDialog(this, switch (operatie) {
                case CERERE -> "Cererea a fost trimisa administratorului.";
                case CREARE_DIRECT -> "Proiectul a fost creat.";
                case MODIFICARE -> "Proiectul a fost modificat.";
                case APROBA -> "Cererea a fost aprobata, iar managerul a fost alocat.";
            });
            dispose();

        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Date invalide", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException e) {
            afiseazaEroare(e);
        }
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(this,
                "Operatia nu a putut fi efectuata.\n" + e.getMessage(),
                "Eroare baza de date", JOptionPane.ERROR_MESSAGE);
    }

    public boolean isSalvat() {
        return salvat;
    }
}
