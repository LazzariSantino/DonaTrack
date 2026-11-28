package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;

public interface DifusorInsigniasService {
    void publicarInsignia(String nombreDonante, String categoria, Insignia insignia);
}
