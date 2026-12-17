package gestiuneit.model;

import java.time.LocalDate;

public class Sarcina {

    public static final String DESCHISA = "deschisa";
    public static final String IN_LUCRU = "in_lucru";
    public static final String REZOLVATA = "rezolvata";

    public static final String SCAZUTA = "scazuta";
    public static final String MEDIE = "medie";
    public static final String MARE = "mare";
    public static final String URGENTA = "urgenta";

    private int idSarcina;
    private String titlu;
    private String descriere;
    private String prioritate;
    private String stare;
    private LocalDate dataCreare;
    private LocalDate termen;
    private LocalDate dataFinalizare;
    private int idProiect;
    private int idAngajat;
    private String denumireProiect;
    private String numeAngajat;
    private String stareProiect;

    public int getIdSarcina() {
        return idSarcina;
    }

    public void setIdSarcina(int idSarcina) {
        this.idSarcina = idSarcina;
    }

    public String getTitlu() {
        return titlu;
    }

    public void setTitlu(String titlu) {
        this.titlu = titlu;
    }

    public String getDescriere() {
        return descriere;
    }

    public void setDescriere(String descriere) {
        this.descriere = descriere;
    }

    public String getPrioritate() {
        return prioritate;
    }

    public void setPrioritate(String prioritate) {
        this.prioritate = prioritate;
    }

    public String getStare() {
        return stare;
    }

    public void setStare(String stare) {
        this.stare = stare;
    }

    public LocalDate getDataCreare() {
        return dataCreare;
    }

    public void setDataCreare(LocalDate dataCreare) {
        this.dataCreare = dataCreare;
    }

    public LocalDate getTermen() {
        return termen;
    }

    public void setTermen(LocalDate termen) {
        this.termen = termen;
    }

    public LocalDate getDataFinalizare() {
        return dataFinalizare;
    }

    public void setDataFinalizare(LocalDate dataFinalizare) {
        this.dataFinalizare = dataFinalizare;
    }

    public int getIdProiect() {
        return idProiect;
    }

    public void setIdProiect(int idProiect) {
        this.idProiect = idProiect;
    }

    public int getIdAngajat() {
        return idAngajat;
    }

    public void setIdAngajat(int idAngajat) {
        this.idAngajat = idAngajat;
    }

    public String getDenumireProiect() {
        return denumireProiect;
    }

    public void setDenumireProiect(String denumireProiect) {
        this.denumireProiect = denumireProiect;
    }

    public String getNumeAngajat() {
        return numeAngajat;
    }

    public void setNumeAngajat(String numeAngajat) {
        this.numeAngajat = numeAngajat;
    }

    public String getStareProiect() {
        return stareProiect;
    }

    public void setStareProiect(String stareProiect) {
        this.stareProiect = stareProiect;
    }
}