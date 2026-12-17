package gestiuneit.view;

import gestiuneit.dao.ProblemaTehnicaDAO;
import gestiuneit.model.ProblemaTehnica;
import gestiuneit.model.Utilizator;

import javax.swing.*;
import java.awt.Dialog;
import java.awt.Window;
import java.sql.SQLException;
import java.util.Objects;

public class ProblemaTehnicaForm extends JDialog {

    public enum Operatie {
        CREARE, MODIFICARE, ATRIBUIRE, ACTUALIZARE_STARE
    }

    // Componentele create in GUI Designer
    private JPanel formularProblemaTehnica;
    private JPanel panelGestionare;
    private JLabel labelTitlu;
    private JLabel labelProiect;
    private JComboBox<ProblemaTehnicaDAO.Optiune> comboProiect;
    private JLabel labelTitluProblema;
    private JTextField textTitluProblema;
    private JLabel labelDescriere;
    private JScrollPane scrollDescriere;
    private JTextArea textDescriere;
    private JLabel labelResponsabil;
    private JComboBox<ProblemaTehnicaDAO.Optiune> comboResponsabil;
    private JLabel labelStare;
    private JComboBox<StareOptiune> comboStare;
    private JButton buttonSalveaza;
    private JButton buttonAnuleaza;

    private record StareOptiune(String cod, String denumire) {
        @Override
        public String toString() { return denumire; }
    }

    private final ProblemaTehnicaDAO problemaDAO = new ProblemaTehnicaDAO();
    private final Utilizator utilizator;
    private final ProblemaTehnica problemaExistenta;
    private final Operatie operatie;
    private final boolean client;
    private final boolean angajat;
    private boolean salvat;
    private boolean responsabilInitialNealocat;

    public ProblemaTehnicaForm(Window parinte, Utilizator utilizator,
                               ProblemaTehnica problemaExistenta, Operatie operatie) {
        super(parinte, titluFereastra(operatie), Dialog.ModalityType.APPLICATION_MODAL);

        this.utilizator = Objects.requireNonNull(utilizator);
        this.problemaExistenta = problemaExistenta;
        this.operatie = Objects.requireNonNull(operatie);
        int rol = utilizator.getIdRol();
        client = rol == 4;
        angajat = rol == 3;

        if (operatie == Operatie.CREARE && rol != 1 && rol != 2 && rol != 4) {
            throw new IllegalArgumentException("Nu ai dreptul sa raportezi probleme.");
        }
        if ((operatie == Operatie.MODIFICARE || operatie == Operatie.ATRIBUIRE)
                && rol != 1 && rol != 2) {
            throw new IllegalArgumentException("Nu ai dreptul sa gestionezi probleme.");
        }
        if (operatie == Operatie.ACTUALIZARE_STARE && rol != 3) {
            throw new IllegalArgumentException("Aceasta operatie este pentru angajati.");
        }
        if (operatie != Operatie.CREARE && problemaExistenta == null) {
            throw new IllegalArgumentException("Lipseste problema selectata.");
        }

        setContentPane(formularProblemaTehnica);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);
        labelTitlu.setText(titluFereastra(operatie));
        textDescriere.setLineWrap(true);
        textDescriere.setWrapStyleWord(true);

        configureazaStari();
        configureazaFormular();

        buttonSalveaza.addActionListener(e -> salveaza());
        buttonAnuleaza.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(buttonSalveaza);

        pack();
        setLocationRelativeTo(parinte);
    }

    private static String titluFereastra(Operatie operatie) {
        return switch (operatie) {
            case CREARE -> "Raporteaza problema";
            case MODIFICARE -> "Modifica problema";
            case ATRIBUIRE -> "Atribuie responsabil";
            case ACTUALIZARE_STARE -> "Actualizeaza stare";
        };
    }

    private void configureazaStari() {
        comboStare.removeAllItems();
        comboStare.addItem(new StareOptiune(ProblemaTehnica.DESCHISA, "Deschisa"));
        comboStare.addItem(new StareOptiune(ProblemaTehnica.IN_LUCRU, "In lucru"));
        comboStare.addItem(new StareOptiune(ProblemaTehnica.REZOLVATA, "Rezolvata"));
    }

    private void configureazaFormular() {
        try {
            comboProiect.removeAllItems();

            if (problemaExistenta == null) {
                comboProiect.addItem(new ProblemaTehnicaDAO.Optiune(0, ""));
                for (ProblemaTehnicaDAO.Optiune proiect :
                        problemaDAO.obtineProiecteDisponibile(utilizator)) {
                    comboProiect.addItem(proiect);
                }
                comboProiect.setSelectedIndex(0);
                textTitluProblema.setText("");
                textDescriere.setText("");
                comboStare.setSelectedIndex(0);
                comboStare.setEnabled(false);

                if (client) {
                    // Clientul doar raporteaza problema.
                    panelGestionare.setVisible(false);
                } else {
                    golesteResponsabili();
                    comboProiect.addActionListener(e -> incarcaResponsabiliProiect());
                }

                if (comboProiect.getItemCount() == 1) {
                    buttonSalveaza.setEnabled(false);
                    avertizare("Nu exista proiecte disponibile pentru raportare.");
                }
            } else {
                comboProiect.addItem(new ProblemaTehnicaDAO.Optiune(
                        problemaExistenta.getIdProiect(),
                        problemaExistenta.getDenumireProiect()));
                comboProiect.setSelectedIndex(0);
                comboProiect.setEnabled(false);
                textTitluProblema.setText(problemaExistenta.getTitlu());
                textDescriere.setText(problemaExistenta.getDescriere() == null
                        ? "" : problemaExistenta.getDescriere());
                selecteazaStare(problemaExistenta.getStare());

                if (angajat) {
                    // Angajatul poate schimba numai starea.
                    textTitluProblema.setEditable(false);
                    textDescriere.setEditable(false);
                    labelResponsabil.setVisible(false);
                    comboResponsabil.setVisible(false);
                } else {
                    incarcaResponsabili(problemaExistenta.getIdProiect());
                    selecteazaResponsabil(problemaExistenta.getIdAngajat());
                }

                if (operatie == Operatie.ATRIBUIRE) {
                    textTitluProblema.setEditable(false);
                    textDescriere.setEditable(false);
                    comboStare.setEnabled(false);
                }
            }
        } catch (SQLException e) {
            buttonSalveaza.setEnabled(false);
            afiseazaEroare(e);
        }
    }

    private void golesteResponsabili() {
        comboResponsabil.removeAllItems();
        comboResponsabil.addItem(new ProblemaTehnicaDAO.Optiune(0, "Fara responsabil"));
        comboResponsabil.setSelectedIndex(0);
    }

    private void incarcaResponsabiliProiect() {
        ProblemaTehnicaDAO.Optiune proiect = proiectSelectat();
        try {
            incarcaResponsabili(proiect == null ? 0 : proiect.id());
        } catch (SQLException e) {
            golesteResponsabili();
            buttonSalveaza.setEnabled(false);
            afiseazaEroare(e);
        }
    }

    private void incarcaResponsabili(int idProiect) throws SQLException {
        golesteResponsabili();
        if (idProiect <= 0) return;

        // Afisam doar angajatii alocati proiectului selectat.
        for (ProblemaTehnicaDAO.Optiune angajat :
                problemaDAO.obtineAngajatiAlocati(idProiect, utilizator)) {
            comboResponsabil.addItem(angajat);
        }
        buttonSalveaza.setEnabled(true);
    }

    private void selecteazaResponsabil(Integer idAngajat) {
        int id = idAngajat == null ? 0 : idAngajat;
        for (int i = 0; i < comboResponsabil.getItemCount(); i++) {
            if (comboResponsabil.getItemAt(i).id() == id) {
                comboResponsabil.setSelectedIndex(i);
                return;
            }
        }
        comboResponsabil.setSelectedIndex(0);
        if (id > 0) {
            responsabilInitialNealocat = true;
            avertizare("Responsabilul actual nu mai este alocat proiectului."
                    + " Selecteaza un alt responsabil sau lasa problema neatribuita.");
        }
    }

    private void selecteazaStare(String stare) {
        for (int i = 0; i < comboStare.getItemCount(); i++) {
            if (comboStare.getItemAt(i).cod().equals(stare)) {
                comboStare.setSelectedIndex(i);
                return;
            }
        }
        comboStare.setSelectedIndex(0);
    }

    private ProblemaTehnicaDAO.Optiune proiectSelectat() {
        return (ProblemaTehnicaDAO.Optiune) comboProiect.getSelectedItem();
    }

    private Integer responsabilSelectat() {
        ProblemaTehnicaDAO.Optiune optiune =
                (ProblemaTehnicaDAO.Optiune) comboResponsabil.getSelectedItem();
        return optiune == null || optiune.id() == 0 ? null : optiune.id();
    }

    private String stareSelectata() {
        StareOptiune optiune = (StareOptiune) comboStare.getSelectedItem();
        if (optiune == null) throw new IllegalArgumentException("Selecteaza starea.");
        return optiune.cod();
    }

    private ProblemaTehnica citesteDate() {
        ProblemaTehnicaDAO.Optiune proiect = proiectSelectat();
        if (proiect == null || proiect.id() <= 0) {
            throw new IllegalArgumentException("Selecteaza proiectul.");
        }
        String titlu = textTitluProblema.getText().trim();
        String descriere = textDescriere.getText().trim();
        if (titlu.isEmpty() || titlu.length() > 100) {
            throw new IllegalArgumentException(
                    "Titlul problemei trebuie sa contina intre 1 si 100 de caractere.");
        }
        if (descriere.isEmpty()) {
            throw new IllegalArgumentException("Completeaza descrierea problemei.");
        }

        ProblemaTehnica problema = new ProblemaTehnica();
        problema.setIdProblema(problemaExistenta == null
                ? 0 : problemaExistenta.getIdProblema());
        problema.setIdProiect(proiect.id());
        problema.setTitlu(titlu);
        problema.setDescriere(descriere);
        problema.setStare(stareSelectata());
        problema.setIdAngajat(client ? null : responsabilSelectat());
        return problema;
    }

    private void salveaza() {
        try {
            if (responsabilInitialNealocat && responsabilSelectat() == null
                    && (operatie == Operatie.MODIFICARE || operatie == Operatie.ATRIBUIRE)) {
                int alegere = JOptionPane.showConfirmDialog(this,
                        "Responsabilul vechi nu mai este alocat proiectului."
                                + " Doresti sa lasi problema fara responsabil?",
                        "Confirmare", JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (alegere != JOptionPane.YES_OPTION) return;
            }
            boolean operatiaReusita = switch (operatie) {
                case CREARE -> problemaDAO.adaugaProblema(citesteDate(), utilizator) > 0;
                case MODIFICARE -> problemaDAO.modificaProblema(citesteDate(), utilizator);
                case ATRIBUIRE -> problemaDAO.atribuieResponsabil(
                        problemaExistenta.getIdProblema(), responsabilSelectat(), utilizator);
                case ACTUALIZARE_STARE -> problemaDAO.actualizeazaStare(
                        problemaExistenta.getIdProblema(), stareSelectata(), utilizator);
            };

            if (!operatiaReusita) {
                avertizare("Operatia nu a putut fi efectuata. Verifica drepturile si alocarea.");
                return;
            }
            salvat = true;
            dispose();
        } catch (SQLException e) {
            afiseazaEroare(e);
        } catch (IllegalArgumentException e) {
            avertizare(e.getMessage());
        }
    }

    public boolean isSalvat() { return salvat; }

    private void avertizare(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Atentie",
                JOptionPane.WARNING_MESSAGE);
    }

    private void afiseazaEroare(SQLException e) {
        JOptionPane.showMessageDialog(this, "Eroare la baza de date: " + e.getMessage(),
                "Eroare", JOptionPane.ERROR_MESSAGE);
    }
}