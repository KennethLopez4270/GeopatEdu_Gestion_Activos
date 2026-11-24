package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaDTO;

import java.util.List;

public interface UnidadEducativaService {

    UnidadEducativaDTO registrarUnidadEducativa(UnidadEducativaCreateDTO dto);

    List<UnidadEducativaDTO> listarTodasActivas();

    List<UnidadEducativaDTO> listarPorInfraestructura(Integer idSieInfraestructura);

    UnidadEducativaDTO actualizarMatricula(Integer idUe, Integer cantidadEstudiantes, Integer usuarioModificacion);

    UnidadEducativaDTO actualizarUnidadEducativa(Integer idUe, bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO dto);

    UnidadEducativaDTO designarDirectorTitular(Integer idUe, bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarDirectorTitularDTO dto);
}

