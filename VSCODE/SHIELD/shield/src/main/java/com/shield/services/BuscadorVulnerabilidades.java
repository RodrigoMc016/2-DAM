package com.shield.services;

import com.shield.model.Vulnerabilidad;

import java.util.List;

/** Fuente de datos de vulnerabilidades. Es una interfaz para poder sustituirla en las pruebas. */
public interface BuscadorVulnerabilidades {
    List<Vulnerabilidad> buscar(String programa) throws ServiceException;
}
