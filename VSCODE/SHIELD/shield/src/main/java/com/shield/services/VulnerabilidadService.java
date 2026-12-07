package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.Activo;
import com.shield.model.HallazgoSoftware;
import com.shield.model.Rol;
import com.shield.model.Software;
import com.shield.model.Usuario;
import com.shield.model.Vulnerabilidad;
import com.shield.repository.ActivoRepository;
import com.shield.repository.AlertaRepository;
import com.shield.repository.AuditoriaRepository;
import com.shield.repository.SoftwareRepository;
import com.shield.security.SesionActual;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Cruza el inventario de software de un equipo con una base de vulnerabilidades conocidas
 * y genera una alerta cuando aparece algo grave (puntuación CVSS de 7.0 o más).
 */
public class VulnerabilidadService {

    public static final double UMBRAL_ALERTA = 7.0;
    public static final double UMBRAL_CRITICA = 9.0;
    public static final String TIPO_ALERTA = "SOFTWARE_VULNERABLE";

    /** La NVD admite unas 5 consultas cada 30 s sin clave de API. */
    private static final long PAUSA_ENTRE_CONSULTAS_MS = 6500;

    private final BuscadorVulnerabilidades buscador;
    private final long pausaMs;
    private final SoftwareRepository software = new SoftwareRepository();
    private final ActivoRepository activos = new ActivoRepository();
    private final AlertaRepository alertas = new AlertaRepository();
    private final AuditoriaRepository auditoria = new AuditoriaRepository();

    public VulnerabilidadService() {
        this(new NvdCliente(), PAUSA_ENTRE_CONSULTAS_MS);
    }

    public VulnerabilidadService(BuscadorVulnerabilidades buscador, long pausaMs) {
        this.buscador = buscador;
        this.pausaMs = pausaMs;
    }

    public List<HallazgoSoftware> analizarEquipo(int activoId) throws ServiceException {
        Usuario actor = exigirGestor();
        try {
            Activo equipo = activos.buscarPorId(activoId)
                    .orElseThrow(() -> new ServiceException("El equipo ya no existe"));
            List<Software> programas = software.listar(activoId);
            List<HallazgoSoftware> resultado = new ArrayList<>();

            for (int i = 0; i < programas.size(); i++) {
                Software s = programas.get(i);
                String nombre = s.nombre().trim();
                try {
                    List<Vulnerabilidad> encontradas = buscador.buscar(nombre);
                    HallazgoSoftware h = new HallazgoSoftware(nombre, s.version(), encontradas, null);
                    resultado.add(h);
                    generarAlerta(equipo, h);
                } catch (ServiceException e) {
                    resultado.add(new HallazgoSoftware(nombre, s.version(), List.of(), e.getMessage()));
                }
                if (i < programas.size() - 1) {
                    dormir();
                }
            }
            auditoria.registrar(actor.getId(), actor.getUsername(), "SCAN_ASSET_SOFTWARE",
                    "activo=" + equipo.getCodigo() + ", programas=" + programas.size());
            return resultado;
        } catch (SQLException e) {
            Registro.error(e);
            throw new ServiceException("Error de base de datos");
        }
    }

    /** Texto y severidad de la alerta de un hallazgo, o null si no llega al umbral. */
    static String[] describirAlerta(String codigoEquipo, HallazgoSoftware h) {
        Vulnerabilidad peor = h.vulnerabilidades().stream()
                .filter(v -> v.puntuacion() >= UMBRAL_ALERTA)
                .findFirst().orElse(null);
        if (peor == null) {
            return null;
        }
        long graves = h.vulnerabilidades().stream().filter(v -> v.puntuacion() >= UMBRAL_ALERTA).count();
        String programa = h.programa() + (h.version() == null || h.version().isBlank() ? "" : " " + h.version());
        String texto = "Equipo " + codigoEquipo + ": " + programa + " puede verse afectado por " + peor.cve()
                + " (CVSS " + peor.puntuacion() + ")" + (graves > 1 ? " y " + (graves - 1) + " más" : "");
        return new String[]{texto, peor.puntuacion() >= UMBRAL_CRITICA ? "CRITICA" : "ALTA"};
    }

    private void generarAlerta(Activo equipo, HallazgoSoftware h) throws SQLException {
        String[] alerta = describirAlerta(equipo.getCodigo(), h);
        if (alerta == null) {
            return;
        }
        if (!alertas.existe(TIPO_ALERTA, alerta[0], true)) {
            alertas.crear(TIPO_ALERTA, alerta[0], alerta[1], null, equipo.getId());
        }
    }

    private void dormir() throws ServiceException {
        if (pausaMs <= 0) {
            return;
        }
        try {
            Thread.sleep(pausaMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("Análisis cancelado");
        }
    }

    private Usuario exigirGestor() throws ServiceException {
        if (!SesionActual.tieneRol(Rol.ADMIN) && !SesionActual.tieneRol(Rol.TECNICO)) {
            throw new ServiceException("No tienes permisos para analizar vulnerabilidades");
        }
        return SesionActual.getUsuario();
    }
}
