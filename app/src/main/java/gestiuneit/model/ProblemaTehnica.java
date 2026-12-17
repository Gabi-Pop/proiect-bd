package gestiuneit.model;

import java.time.LocalDate;

public class ProblemaTehnica {

    public static final String DESCHISA = "deschisa";
    public static final String IN_LUCRU = "in_lucru";
    public static final String REZOLVATA = "rezolvata";

    private int idProblema;
    private String titlu;
    private String descriere;
    private String stare = DESCHISA;
    private LocalDate dataRaportare;
    private LocalDate dataRezolvare;
    private int idClient;
    private int idProiect;
    private Integer idAngajat;
    private String denumireClient;
    private String denumireProiect;
    private String numeResponsabil;
    private String stareProiect;

    public int getIdProblema() { return idProblema; }
    public void setIdProblema(int idProblema) { this.idProblema = idProblema; }

    public String getTitlu() { return titlu; }
    public void setTitlu(String titlu) { this.titlu = titlu; }

    public String getDescriere() { return descriere; }
    public void setDescriere(String descriere) { this.descriere = descriere; }

    public String getStare() { return stare; }
    public void setStare(String stare) { this.stare = stare; }

    public LocalDate getDataRaportare() { return dataRaportare; }
    public void setDataRaportare(LocalDate dataRaportare) { this.dataRaportare = dataRaportare; }

    public LocalDate getDataRezolvare() { return dataRezolvare; }
    public void setDataRezolvare(LocalDate dataRezolvare) { this.dataRezolvare = dataRezolvare; }

    public int getIdClient() { return idClient; }
    public void setIdClient(int idClient) { this.idClient = idClient; }

    public int getIdProiect() { return idProiect; }
    public void setIdProiect(int idProiect) { this.idProiect = idProiect; }

    public Integer getIdAngajat() { return idAngajat; }
    public void setIdAngajat(Integer idAngajat) { this.idAngajat = idAngajat; }

    public String getDenumireClient() { return denumireClient; }
    public void setDenumireClient(String denumireClient) { this.denumireClient = denumireClient; }

    public String getDenumireProiect() { return denumireProiect; }
    public void setDenumireProiect(String denumireProiect) { this.denumireProiect = denumireProiect; }

    public String getNumeResponsabil() { return numeResponsabil; }
    public void setNumeResponsabil(String numeResponsabil) { this.numeResponsabil = numeResponsabil; }

    public String getStareProiect() { return stareProiect; }
    public void setStareProiect(String stareProiect) { this.stareProiect = stareProiect; }
}