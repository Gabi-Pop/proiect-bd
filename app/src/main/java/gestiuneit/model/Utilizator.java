
package gestiuneit.model;

public class Utilizator {

    private int idUtilizator;
    private String username;
    private String parolaHash;
    private int idRol;
    private Integer idAngajat;
    private Integer idClient;

    public Utilizator(int idUtilizator, String username, String parolaHash,
                      int idRol, Integer idAngajat, Integer idClient) {
        this.idUtilizator = idUtilizator;
        this.username = username;
        this.parolaHash = parolaHash;
        this.idRol = idRol;
        this.idAngajat = idAngajat;
        this.idClient = idClient;
    }

    public int getIdUtilizator() {
        return idUtilizator;
    }

    public void setIdUtilizator(int idUtilizator) {
        this.idUtilizator = idUtilizator;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getParolaHash() {
        return parolaHash;
    }

    public void setParolaHash(String parolaHash) {
        this.parolaHash = parolaHash;
    }

    public int getIdRol() {
        return idRol;
    }

    public void setIdRol(int idRol) {
        this.idRol = idRol;
    }

    public Integer getIdAngajat() {
        return idAngajat;
    }

    public void setIdAngajat(Integer idAngajat) {
        this.idAngajat = idAngajat;
    }

    public Integer getIdClient() {
        return idClient;
    }

    public void setIdClient(Integer idClient) {
        this.idClient = idClient;
    }
}