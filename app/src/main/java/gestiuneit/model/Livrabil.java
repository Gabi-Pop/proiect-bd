package gestiuneit.model;

import java.time.LocalDate;

public class Livrabil {

    public static final String IN_PREGATIRE = "in_pregatire";
    public static final String PREDAT = "predat";
    public static final String RESPINS = "respins";

    private int idLivrabil;
    private String denumire;
    private LocalDate termenPredare;
    private LocalDate dataPredare;
    private String stare;
    private int idProiect;

    // Informatii folosite la afisare
    private String denumireProiect;
    private String stareProiect;

    public int getIdLivrabil() {
        return idLivrabil;
    }

    public void setIdLivrabil(int idLivrabil) {
        this.idLivrabil = idLivrabil;
    }

    public String getDenumire() {
        return denumire;
    }

    public void setDenumire(String denumire) {
        this.denumire = denumire;
    }

    public LocalDate getTermenPredare() {
        return termenPredare;
    }

    public void setTermenPredare(LocalDate termenPredare) {
        this.termenPredare = termenPredare;
    }

    public LocalDate getDataPredare() {
        return dataPredare;
    }

    public void setDataPredare(LocalDate dataPredare) {
        this.dataPredare = dataPredare;
    }

    public String getStare() {
        return stare;
    }

    public void setStare(String stare) {
        this.stare = stare;
    }

    public int getIdProiect() {
        return idProiect;
    }

    public void setIdProiect(int idProiect) {
        this.idProiect = idProiect;
    }

    public String getDenumireProiect() {
        return denumireProiect;
    }

    public void setDenumireProiect(String denumireProiect) {
        this.denumireProiect = denumireProiect;
    }

    public String getStareProiect() {
        return stareProiect;
    }

    public void setStareProiect(String stareProiect) {
        this.stareProiect = stareProiect;
    }
}