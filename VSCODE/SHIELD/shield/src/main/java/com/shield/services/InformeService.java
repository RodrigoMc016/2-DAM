package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.InformeMensual;
import com.shield.model.Rol;
import com.shield.model.Usuario;
import com.shield.repository.AuditoriaRepository;
import com.shield.repository.InformeRepository;
import com.shield.security.SesionActual;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

public class InformeService {

    private final InformeRepository repo = new InformeRepository();
    private final AuditoriaRepository auditoria = new AuditoriaRepository();

    public InformeMensual cargar(int anio, int mes) throws ServiceException {
        exigirGestor();
        validar(anio, mes);
        try {
            return repo.cargar(anio, mes);
        } catch (SQLException e) {
            Registro.error(e);
            throw new ServiceException("Error de base de datos");
        }
    }

    /** Genera el PDF del mes y lo guarda en {@code destino}. */
    public void exportar(int anio, int mes, Path destino) throws ServiceException {
        Usuario actor = exigirGestor();
        InformeMensual informe = cargar(anio, mes);
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        byte[] pdf = InformePdf.generar(informe, actor.getNombre(), fecha);
        try {
            Files.write(destino, pdf);
            auditoria.registrar(actor.getId(), actor.getUsername(), "EXPORT_REPORT", "informe=" + anio + "-" + String.format("%02d", mes));
        } catch (java.io.IOException e) {
            throw new ServiceException("No se pudo guardar el archivo en esa ubicación");
        }
    }

    static void validar(int anio, int mes) throws ServiceException {
        if (mes < 1 || mes > 12) {
            throw new ServiceException("El mes no es válido");
        }
        if (anio < 2000 || YearMonth.of(anio, mes).isAfter(YearMonth.now())) {
            throw new ServiceException("No se pueden generar informes de meses futuros");
        }
    }

    private Usuario exigirGestor() throws ServiceException {
        if (!SesionActual.tieneRol(Rol.ADMIN) && !SesionActual.tieneRol(Rol.TECNICO)) {
            throw new ServiceException("No tienes permisos para generar informes");
        }
        return SesionActual.getUsuario();
    }
}
