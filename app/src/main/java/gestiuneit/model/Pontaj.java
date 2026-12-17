package gestiuneit.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Pontaj {

    private int idPontaj;
    private LocalDate dataLucru;
    private BigDecimal oreLucrate;
    private String descriere;
    private int idSarcina;
    private int idAngajat;
    private String numeAngajat;
    private String denumireProiect;
    private String titluSarcina;
    private String stareProiect;

    public int getIdPontaj() {
        return idPontaj;
    }

    public void setIdPontaj(int idPontaj) {
        this.idPontaj = idPontaj;
    }

    public LocalDate getDataLucru() {
        return dataLucru;
    }

    public void setDataLucru(LocalDate dataLucru) {
        this.dataLucru = dataLucru;
    }

    public BigDecimal getOreLucrate() {
        return oreLucrate;
    }

    public void setOreLucrate(BigDecimal oreLucrate) {
        this.oreLucrate = oreLucrate;
    }

    public String getDescriere() {
        return descriere;
    }

    public void setDescriere(String descriere) {
        this.descriere = descriere;
    }

    public int getIdSarcina() {
        return idSarcina;
    }

    public void setIdSarcina(int idSarcina) {
        this.idSarcina = idSarcina;
    }

    public int getIdAngajat() {
        return idAngajat;
    }

    public void setIdAngajat(int idAngajat) {
        this.idAngajat = idAngajat;
    }

    public String getNumeAngajat() {
        return numeAngajat;
    }

    public void setNumeAngajat(String numeAngajat) {
        this.numeAngajat = numeAngajat;
    }

    public String getDenumireProiect() {
        return denumireProiect;
    }

    public void setDenumireProiect(String denumireProiect) {
        this.denumireProiect = denumireProiect;
    }

    public String getTitluSarcina() {
        return titluSarcina;
    }

    public void setTitluSarcina(String titluSarcina) {
        this.titluSarcina = titluSarcina;
    }

    public String getStareProiect() {
        return stareProiect;
    }

    public void setStareProiect(String stareProiect) {
        this.stareProiect = stareProiect;
    }
}