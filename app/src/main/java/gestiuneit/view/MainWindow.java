
package gestiuneit.view;

import gestiuneit.model.Utilizator;

import javax.swing.*;
import java.awt.*;

import java.awt.BorderLayout;

public class MainWindow extends JFrame {

    // Panourile create in GUI Designer
    private JPanel mainPanel;
    private JPanel headerPanel;
    private JPanel menuPanel;
    private JPanel contentPanel;

    // Etichetele din header
    private JLabel labelTitlu;
    private JLabel labelUtilizator;
    private JLabel labelRol;

    // Butoanele din meniul lateral
    private JButton buttonDashboard;
    private JButton buttonAngajati;
    private JButton buttonDepartamente;
    private JButton buttonUtilizatori;
    private JButton buttonClienti;
    private JButton buttonProiecte;
    private JButton buttonSarcini;
    private JButton buttonPontaj;
    private JButton buttonLivrabile;
    private JButton buttonProbleme;
    private JButton buttonRapoarte;
    private JButton buttonDeconectare;

    // Dimensiunile stabilite pentru interfata
    private static final int LATIME_MENIU = 380;
    private static final int INALTIME_HEADER = 110;
    private static final int LATIME_BUTON = 325;
    private static final int INALTIME_BUTON = 40;
    private static final int SPATIU_BUTOANE = 8;

    public MainWindow(Utilizator utilizator) {

        // Configuram fereastra principala
        setTitle("Gestiune Firma IT");
        setContentPane(mainPanel);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Afisam informatiile utilizatorului autentificat
        labelUtilizator.setText(
                "Utilizator: " + utilizator.getUsername()
        );

        // Verificam rolul utilizatorului
        String rol = switch (utilizator.getIdRol()) {
            case 1 -> "Administrator";
            case 2 -> "Project Manager";
            case 3 -> "Angajat";
            case 4 -> "Client";
            default -> "Necunoscut";
        };

        // Afisam rolul utilizatorului
        labelRol.setText("Rol: " + rol);

        // Configuram aspectul butoanelor
        JButton[] butoane = {
                buttonDashboard,
                buttonAngajati,
                buttonDepartamente,
                buttonUtilizatori,
                buttonClienti,
                buttonProiecte,
                buttonSarcini,
                buttonPontaj,
                buttonLivrabile,
                buttonProbleme,
                buttonRapoarte,
                buttonDeconectare
        };

        for (JButton buton : butoane) {

            // Eliminam conturul de focus
            buton.setFocusPainted(false);

            // Schimbam cursorul cand trecem peste buton
            buton.setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            );
        }

        // Afisam butoanele disponibile pentru rolul utilizatorului
        configureazaMeniu(utilizator.getIdRol());

        // Aranjam panourile si meniul
        aranjeazaPanouri();
        aranjeazaMeniu();

        // Pregatim zona in care vor fi afisate paginile
        contentPanel.removeAll();
        contentPanel.setLayout(new BorderLayout());

        // Cream Dashboard-ul pentru utilizatorul autentificat
        DashboardPanel dashboard = new DashboardPanel(utilizator);

        // Cream panoul Angajati pentru rolurile care au acces
        AngajatiPanel angajati = null;

        if (utilizator.getIdRol() == 1 || utilizator.getIdRol() == 2) {
            angajati = new AngajatiPanel(utilizator);
        }

        // Afisam Dashboard-ul dupa autentificare
        contentPanel.add(
                dashboard.getDashboardPanel(),
                BorderLayout.CENTER
        );

        contentPanel.revalidate();
        contentPanel.repaint();

        // Actiunea butonului Dashboard
        buttonDashboard.addActionListener(e -> {

            // Eliminam continutul afisat anterior
            contentPanel.removeAll();

            // Afisam Dashboard-ul
            contentPanel.add(
                    dashboard.getDashboardPanel(),
                    BorderLayout.CENTER
            );

            // Actualizam zona de continut
            contentPanel.revalidate();
            contentPanel.repaint();
        });

        // Actiunea butonului Angajati
        if (angajati != null) {

            AngajatiPanel panouAngajati = angajati;

            buttonAngajati.addActionListener(e -> {

                // Eliminam continutul afisat anterior
                contentPanel.removeAll();

                // Afisam panoul Angajati
                contentPanel.add(
                        panouAngajati.getAngajatiPanel(),
                        BorderLayout.CENTER
                );

                // Actualizam zona de continut
                contentPanel.revalidate();
                contentPanel.repaint();
            });
        }

        // Actiunea butonului Departamente
        if (utilizator.getIdRol() == 1) {

            buttonDepartamente.addActionListener(e -> {

                // Cream panoul cu departamente
                DepartamentePanel departamente = new DepartamentePanel();

                // Eliminam continutul afisat anterior
                contentPanel.removeAll();

                // Afisam panoul Departamente
                contentPanel.add(
                        departamente.getDepartamentePanel(),
                        BorderLayout.CENTER
                );

                // Actualizam zona de continut
                contentPanel.revalidate();
                contentPanel.repaint();
            });
        }

        // Actiunea butonului Utilizatori
        if (utilizator.getIdRol() == 1) {

            buttonUtilizatori.addActionListener(e -> {

                // Cream panoul cu utilizatori
                UtilizatoriPanel utilizatoriPanel = new UtilizatoriPanel(utilizator);

                // Eliminam continutul afisat anterior
                contentPanel.removeAll();

                // Afisam panoul Utilizatori
                contentPanel.add(
                        utilizatoriPanel.getUtilizatoriPanel(),
                        BorderLayout.CENTER
                );

                // Actualizam zona de continut
                contentPanel.revalidate();
                contentPanel.repaint();
            });
        }

        // Deschidem sectiunea Clienti
        if (utilizator.getIdRol() == 1 || utilizator.getIdRol() == 2) {

            buttonClienti.addActionListener(e -> {

                ClientiPanel clienti = new ClientiPanel(utilizator);

                contentPanel.removeAll();
                contentPanel.add(clienti.getClientiPanel(), BorderLayout.CENTER);
                contentPanel.revalidate();
                contentPanel.repaint();
            });
        }

        // Deschidem sectiunea Proiecte
        buttonProiecte.addActionListener(e -> {

            ProiectPanel panel = new ProiectPanel(utilizator);

            contentPanel.removeAll();
            contentPanel.setLayout(new BorderLayout());

            contentPanel.add(
                    panel.getProiectePanel(),
                    BorderLayout.CENTER
            );

            contentPanel.revalidate();
            contentPanel.repaint();
        });

        //Actiunea butonului sarcini
        buttonSarcini.addActionListener(e -> {
            SarciniPanel panel = new SarciniPanel(utilizator);

            contentPanel.removeAll();
            contentPanel.setLayout(new BorderLayout());
            contentPanel.add(panel.getSarciniPanel(), BorderLayout.CENTER);

            contentPanel.revalidate();
            contentPanel.repaint();
        });

        //Actiunea butonului pontaj
        buttonPontaj.addActionListener(e -> {
            PontajPanel panel = new PontajPanel(utilizator);

            contentPanel.removeAll();
            contentPanel.setLayout(new BorderLayout());
            contentPanel.add(panel.getPontajPanel(), BorderLayout.CENTER);

            contentPanel.revalidate();
            contentPanel.repaint();
        });

        //Actiunea butonului livrabil
        buttonLivrabile.addActionListener(e -> {
            LivrabilPanel panel = new LivrabilPanel(utilizator);

            contentPanel.removeAll();
            contentPanel.setLayout(new BorderLayout());
            contentPanel.add(panel.getLivrabilPanel(), BorderLayout.CENTER);

            contentPanel.revalidate();
            contentPanel.repaint();
        });

        // Actiunea butonului probleme tehnice
        buttonProbleme.addActionListener(e -> {
            ProblemeTehnicePanel panel = new ProblemeTehnicePanel(utilizator);

            contentPanel.removeAll();
            contentPanel.setLayout(new BorderLayout());
            contentPanel.add(panel.getProblemeTehnicePanel(), BorderLayout.CENTER);

            contentPanel.revalidate();
            contentPanel.repaint();
        });

        //Actiunea butonului Rapoarte
        buttonRapoarte.addActionListener(e -> {
            RapoartePanel panel = new RapoartePanel(utilizator);

            contentPanel.removeAll();
            contentPanel.setLayout(new BorderLayout());
            contentPanel.add(panel.getRapoartePanel(), BorderLayout.CENTER);

            contentPanel.revalidate();
            contentPanel.repaint();
        });

        // Actiunea butonului Deconectare
        buttonDeconectare.addActionListener(e -> {

            int alegere = JOptionPane.showConfirmDialog(
                    this,
                    "Sigur doresti sa te deconectezi?",
                    "Confirmare deconectare",
                    JOptionPane.YES_NO_OPTION
            );

            if (alegere == JOptionPane.YES_OPTION) {

                // Inchidem fereastra principala
                dispose();

                // Revenim la autentificare
                new LoginWindow().setVisible(true);
            }
        });

        // Stabilim dimensiunea fixa a ferestrei
        setSize(1100, 750);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void configureazaMeniu(int idRol) {

        // Ascundem initial butoanele
        buttonAngajati.setVisible(false);
        buttonDepartamente.setVisible(false);
        buttonUtilizatori.setVisible(false);
        buttonClienti.setVisible(false);
        buttonProiecte.setVisible(false);
        buttonSarcini.setVisible(false);
        buttonPontaj.setVisible(false);
        buttonLivrabile.setVisible(false);
        buttonProbleme.setVisible(false);
        buttonRapoarte.setVisible(false);

        // Aceste butoane sunt disponibile pentru toate rolurile
        buttonDashboard.setVisible(true);
        buttonDeconectare.setVisible(true);

        // Verificam rolul utilizatorului
        switch (idRol) {

            case 1: // Administrator
                buttonAngajati.setVisible(true);
                buttonDepartamente.setVisible(true);
                buttonUtilizatori.setVisible(true);
                buttonClienti.setVisible(true);
                buttonProiecte.setVisible(true);
                buttonSarcini.setVisible(true);
                buttonPontaj.setVisible(true);
                buttonLivrabile.setVisible(true);
                buttonProbleme.setVisible(true);
                buttonRapoarte.setVisible(true);
                break;

            case 2: // Project Manager
                buttonAngajati.setVisible(true);
                buttonClienti.setVisible(true);
                buttonProiecte.setVisible(true);
                buttonSarcini.setVisible(true);
                buttonPontaj.setVisible(true);
                buttonLivrabile.setVisible(true);
                buttonProbleme.setVisible(true);
                buttonRapoarte.setVisible(true);
                break;

            case 3: // Angajat
                buttonProiecte.setVisible(true);
                buttonSarcini.setVisible(true);
                buttonPontaj.setVisible(true);
                buttonProbleme.setVisible(true);
                break;

            case 4: // Client
                buttonProiecte.setVisible(true);
                buttonLivrabile.setVisible(true);
                buttonProbleme.setVisible(true);
                break;

            default:
                // Rolul necunoscut nu primeste acces suplimentar
                break;
        }
    }

    private void aranjeazaPanouri() {

        // Schimbam layout-ul panoului principal
        mainPanel.removeAll();
        mainPanel.setLayout(new BorderLayout());

        // Pastram inaltimea header-ului
        headerPanel.setPreferredSize(
                new Dimension(0, INALTIME_HEADER)
        );

        menuPanel.setPreferredSize(
                new Dimension(LATIME_MENIU, 0)
        );

        // Cream zona pentru meniu si continut
        JPanel bodyPanel = new JPanel(new BorderLayout());
        bodyPanel.setBackground(mainPanel.getBackground());

        bodyPanel.add(menuPanel, BorderLayout.WEST);
        bodyPanel.add(contentPanel, BorderLayout.CENTER);

        // Adaugam panourile in fereastra principala
        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(bodyPanel, BorderLayout.CENTER);
    }

    private void aranjeazaMeniu() {

        // Lista butoanelor din meniul lateral
        JButton[] butoane = {
                buttonDashboard,
                buttonAngajati,
                buttonDepartamente,
                buttonUtilizatori,
                buttonClienti,
                buttonProiecte,
                buttonSarcini,
                buttonPontaj,
                buttonLivrabile,
                buttonProbleme,
                buttonRapoarte
        };

        // Schimbam layout-ul meniului
        menuPanel.removeAll();
        menuPanel.setLayout(new BorderLayout());

        // Cream panoul pentru butoanele din partea de sus
        JPanel butoanePanel = new JPanel();
        butoanePanel.setBackground(menuPanel.getBackground());

        butoanePanel.setLayout(
                new BoxLayout(butoanePanel, BoxLayout.Y_AXIS)
        );

        butoanePanel.setBorder(
                BorderFactory.createEmptyBorder(8, 0, 0, 0)
        );

        // Adaugam doar butoanele vizibile
        for (JButton buton : butoane) {

            if (buton.isVisible()) {

                // Pastram dimensiunea stabilita pentru butoane
                seteazaDimensiuneButon(buton);

                // Centram butonul in meniul lateral
                buton.setAlignmentX(Component.CENTER_ALIGNMENT);

                butoanePanel.add(buton);

                // Adaugam aceeasi distanta intre butoane
                butoanePanel.add(
                        Box.createVerticalStrut(SPATIU_BUTOANE)
                );
            }
        }

        // Cream panoul pentru butonul Deconectare
        JPanel deconectarePanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 0, 8)
        );

        deconectarePanel.setBackground(menuPanel.getBackground());

        // Pastram dimensiunea butonului Deconectare
        seteazaDimensiuneButon(buttonDeconectare);

        deconectarePanel.add(buttonDeconectare);

        // Butoanele raman sus, iar Deconectare jos
        menuPanel.add(butoanePanel, BorderLayout.NORTH);
        menuPanel.add(deconectarePanel, BorderLayout.SOUTH);

        menuPanel.revalidate();
        menuPanel.repaint();
    }

    private void seteazaDimensiuneButon(JButton buton) {

        // Folosim dimensiunea stabilita pentru butoane
        Dimension dimensiune = new Dimension(
                LATIME_BUTON,
                INALTIME_BUTON
        );

        // Impiedicam modificarea dimensiunii
        buton.setPreferredSize(dimensiune);
        buton.setMinimumSize(dimensiune);
        buton.setMaximumSize(dimensiune);
    }
}