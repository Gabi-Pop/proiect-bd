package gestiuneit.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class Proiect {

    public static final String IN_ASTEPTARE = "in_asteptare";
    public static final String PLANIFICAT = "planificat";
    public static final String IN_LUCRU = "in_lucru";
    public static final String FINALIZAT = "finalizat";
    public static final String ANULAT = "anulat";
    public static final String RESPINS = "respins";

    private int idProiect;
    private String denumire;
    private String descriere;
    private LocalDate dataInceput;
    private LocalDate dataFinal;
    private BigDecimal buget;
    private String stare;
    private LocalDateTime dataSolicitare;
    private String motivRespingere;
    private int idClient;
    private Integer idManager;
    private String denumireClient;
    private String numeManager;

    public int getIdProiect() {
        return idProiect;
    }

    public void setIdProiect(int idProiect) {
        this.idProiect = idProiect;
    }

    public String getDenumire() {
        return denumire;
    }

    public void setDenumire(String denumire) {
        this.denumire = denumire;
    }

    public String getDescriere() {
        return descriere;
    }

    public void setDescriere(String descriere) {
        this.descriere = descriere;
    }

    public LocalDate getDataInceput() {
        return dataInceput;
    }

    public void setDataInceput(LocalDate dataInceput) {
        this.dataInceput = dataInceput;
    }

    public LocalDate getDataFinal() {
        return dataFinal;
    }

    public void setDataFinal(LocalDate dataFinal) {
        this.dataFinal = dataFinal;
    }

    public BigDecimal getBuget() {
        return buget;
    }

    public void setBuget(BigDecimal buget) {
        this.buget = buget;
    }

    public String getStare() {
        return stare;
    }

    public void setStare(String stare) {
        this.stare = stare;
    }

    public LocalDateTime getDataSolicitare() {
        return dataSolicitare;
    }

    public void setDataSolicitare(LocalDateTime dataSolicitare) {
        this.dataSolicitare = dataSolicitare;
    }

    public String getMotivRespingere() {
        return motivRespingere;
    }

    public void setMotivRespingere(String motivRespingere) {
        this.motivRespingere = motivRespingere;
    }

    public int getIdClient() {
        return idClient;
    }

    public void setIdClient(int idClient) {
        this.idClient = idClient;
    }

    public Integer getIdManager() {
        return idManager;
    }

    public void setIdManager(Integer idManager) {
        this.idManager = idManager;
    }

    public String getDenumireClient() {
        return denumireClient;
    }

    public void setDenumireClient(String denumireClient) {
        this.denumireClient = denumireClient;
    }

    public String getNumeManager() {
        return numeManager;
    }

    public void setNumeManager(String numeManager) {
        this.numeManager = numeManager;
    }
}