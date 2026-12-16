ALTER TABLE angajat ADD CONSTRAINT fk_angajat_departament
	FOREIGN KEY (id_departament) REFERENCES departament (id_departament) ON DELETE RESTRICT;

ALTER TABLE utilizator ADD CONSTRAINT fk_utilizator_rol
	FOREIGN KEY (id_rol) REFERENCES rol (id_rol) ON DELETE RESTRICT;
ALTER TABLE utilizator ADD CONSTRAINT fk_utilizator_angajat
	FOREIGN KEY (id_angajat) REFERENCES angajat (id_angajat) ON DELETE CASCADE;
ALTER TABLE utilizator ADD CONSTRAINT fk_utilizator_client
	FOREIGN KEY (id_client) REFERENCES client (id_client) ON DELETE CASCADE;

ALTER TABLE proiect ADD CONSTRAINT fk_proiect_client
	FOREIGN KEY (id_client) REFERENCES client (id_client) ON DELETE RESTRICT;
ALTER TABLE proiect ADD CONSTRAINT fk_proiect_manager
	FOREIGN KEY (id_manager) REFERENCES angajat (id_angajat) ON DELETE RESTRICT;

ALTER TABLE alocare ADD CONSTRAINT fk_alocare_angajat
	FOREIGN KEY (id_angajat) REFERENCES angajat (id_angajat) ON DELETE CASCADE;
ALTER TABLE alocare ADD CONSTRAINT fk_alocare_proiect
	FOREIGN KEY (id_proiect) REFERENCES proiect (id_proiect) ON DELETE CASCADE;

ALTER TABLE livrabil ADD CONSTRAINT fk_livrabil_proiect
	FOREIGN KEY (id_proiect) REFERENCES proiect (id_proiect) ON DELETE CASCADE;

ALTER TABLE sarcina ADD CONSTRAINT fk_sarcina_proiect
	FOREIGN KEY (id_proiect) REFERENCES proiect (id_proiect) ON DELETE CASCADE;
ALTER TABLE sarcina ADD CONSTRAINT fk_sarcina_angajat
	FOREIGN KEY (id_angajat) REFERENCES angajat (id_angajat) ON DELETE RESTRICT;

ALTER TABLE pontaj ADD CONSTRAINT fk_pontaj_sarcina
	FOREIGN KEY (id_sarcina) REFERENCES sarcina (id_sarcina) ON DELETE CASCADE;
ALTER TABLE pontaj ADD CONSTRAINT fk_pontaj_angajat
	FOREIGN KEY (id_angajat) REFERENCES angajat (id_angajat) ON DELETE RESTRICT;

ALTER TABLE problema_tehnica ADD CONSTRAINT fk_problema_client
	FOREIGN KEY (id_client) REFERENCES client (id_client) ON DELETE RESTRICT;
ALTER TABLE problema_tehnica ADD CONSTRAINT fk_problema_proiect
	FOREIGN KEY (id_proiect) REFERENCES proiect (id_proiect) ON DELETE CASCADE;
ALTER TABLE problema_tehnica ADD CONSTRAINT fk_problema_angajat
	FOREIGN KEY (id_angajat) REFERENCES angajat (id_angajat) ON DELETE SET NULL;

ALTER TABLE utilizator ADD CONSTRAINT ck_utilizator_proprietar
	CHECK (num_nonnulls(id_angajat, id_client) = 1);

ALTER TABLE proiect ADD CONSTRAINT ck_proiect_buget 
	CHECK (buget >= 0);
ALTER TABLE proiect ADD CONSTRAINT ck_proiect_date 
	CHECK (data_final >= data_inceput);

-- Verificam starile permise ale proiectelor
ALTER TABLE proiect ADD CONSTRAINT ck_proiect_stare
    CHECK (
        stare IS NOT NULL
            AND stare IN (
                          'in_asteptare',
                          'planificat',
                          'in_lucru',
                          'finalizat',
                          'anulat',
                          'respins'
            )
        );

-- Proiectele aprobate trebuie sa aiba manager
ALTER TABLE proiect ADD CONSTRAINT ck_proiect_manager_obligatoriu
    CHECK (
        (
            stare IN ('in_asteptare', 'respins')
                AND id_manager IS NULL
            )
            OR
        (
            stare IN (
                      'planificat',
                      'in_lucru',
                      'finalizat',
                      'anulat'
                )
                AND id_manager IS NOT NULL
            )
        );


ALTER TABLE livrabil ADD CONSTRAINT ck_livrabil_stare
	CHECK (stare IN ('in_pregatire', 'predat', 'respins'));

ALTER TABLE sarcina ADD CONSTRAINT ck_sarcina_prioritate
	CHECK (prioritate IN ('scazuta', 'medie', 'mare', 'urgenta'));
ALTER TABLE sarcina ADD CONSTRAINT ck_sarcina_stare
	CHECK (stare IN ('deschisa', 'in_lucru', 'rezolvata'));
ALTER TABLE sarcina ADD CONSTRAINT ck_sarcina_termen
	CHECK (termen >= data_creare);
ALTER TABLE sarcina ADD CONSTRAINT ck_sarcina_finalizare CHECK (data_finalizare >= data_creare);

ALTER TABLE pontaj ADD CONSTRAINT ck_pontaj_ore
	CHECK (ore_lucrate > 0 AND ore_lucrate <= 24);

ALTER TABLE problema_tehnica ADD CONSTRAINT ck_problema_stare
	CHECK (stare IN ('deschisa', 'in_lucru', 'rezolvata'));
ALTER TABLE problema_tehnica ADD CONSTRAINT ck_problema_date
	CHECK (data_rezolvare >= data_raportare);