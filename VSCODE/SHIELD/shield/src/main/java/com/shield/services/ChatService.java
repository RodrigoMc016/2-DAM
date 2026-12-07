package com.shield.services;

import com.shield.utils.Registro;
import com.shield.model.Conversacion;
import com.shield.model.MensajeChat;
import com.shield.model.Usuario;
import com.shield.repository.ChatRepository;
import com.shield.security.SesionActual;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Chat entre usuarios: canal General para todo el equipo y mensajes privados.
 * Cualquier usuario con sesión puede usarlo. El contenido de los mensajes
 * no se guarda en la auditoría (es conversación privada).
 */
public class ChatService {

    public static final int MAX_LONGITUD = 1000;
    private static final int LIMITE_HISTORIAL = 200;

    private final ChatRepository repo = new ChatRepository();

    public int miId() throws ServiceException {
        return exigirSesion().getId();
    }

    /** Canal General + un contacto por cada usuario activo. */
    public List<Conversacion> conversaciones() throws ServiceException {
        Usuario yo = exigirSesion();
        try {
            List<Conversacion> contactos = repo.contactos(yo.getId(), PresenciaService.SEGUNDOS_EN_LINEA);
            // Personas en línea = los contactos conectados + yo
            long enLinea = 1 + contactos.stream().filter(Conversacion::enLinea).count();

            List<Conversacion> lista = new ArrayList<>();
            lista.add(new Conversacion(null, "General", enLinea + " en línea",
                    repo.noLeidosGeneral(yo.getId()), true, null));
            lista.addAll(contactos);
            return lista;
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    /**
     * Mensajes nuevos de una conversación (id mayor que desdeId).
     * Lo que se devuelve se marca como leído.
     */
    public List<MensajeChat> mensajes(Integer otroId, int desdeId) throws ServiceException {
        Usuario yo = exigirSesion();
        try {
            List<MensajeChat> lista;
            if (otroId == null) {
                lista = repo.mensajesGeneral(desdeId, LIMITE_HISTORIAL);
                if (!lista.isEmpty()) {
                    repo.marcarGeneralLeido(yo.getId(), lista.get(lista.size() - 1).id());
                }
            } else {
                lista = repo.mensajesPrivados(yo.getId(), otroId, desdeId, LIMITE_HISTORIAL);
                if (!lista.isEmpty()) {
                    repo.marcarLeidos(yo.getId(), otroId);
                }
            }
            return lista;
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    public void enviar(Integer otroId, String texto) throws ServiceException {
        Usuario yo = exigirSesion();
        if (texto == null || texto.isBlank()) {
            throw new ServiceException("El mensaje está vacío");
        }
        String limpio = texto.trim();
        if (limpio.length() > MAX_LONGITUD) {
            throw new ServiceException("El mensaje no puede superar " + MAX_LONGITUD + " caracteres");
        }
        try {
            if (otroId != null) {
                if (otroId == yo.getId()) {
                    throw new ServiceException("No puedes enviarte mensajes a ti mismo");
                }
                if (!repo.usuarioActivo(otroId)) {
                    throw new ServiceException("El destinatario no existe o está desactivado");
                }
            }
            repo.enviar(yo.getId(), otroId, limpio);
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    /** Total de mensajes sin leer (privados + General), para el aviso del menú. */
    public int totalNoLeidos() throws ServiceException {
        Usuario yo = exigirSesion();
        try {
            return repo.noLeidosPrivados(yo.getId()) + repo.noLeidosGeneral(yo.getId());
        } catch (SQLException e) {
            throw errorBd(e);
        }
    }

    private Usuario exigirSesion() throws ServiceException {
        Usuario u = SesionActual.getUsuario();
        if (u == null) {
            throw new ServiceException("No hay sesión iniciada");
        }
        return u;
    }

    private ServiceException errorBd(SQLException e) {
        // Solo el mensaje: el chat consulta cada pocos segundos y no queremos llenar la consola
        Registro.aviso("Chat - error de base de datos", e);
        return new ServiceException("No se pudo conectar con el chat. ¿Has ejecutado database/chat.sql y database/presencia.sql?");
    }
}
