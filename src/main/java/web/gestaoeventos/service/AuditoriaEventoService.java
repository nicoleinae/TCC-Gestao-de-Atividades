package web.gestaoeventos.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import web.gestaoeventos.entity.AuditoriaEvento;
import web.gestaoeventos.repository.AuditoriaEventoRepository;

@Service
public class AuditoriaEventoService {

    private final AuditoriaEventoRepository auditoriaEventoRepository;

    public AuditoriaEventoService(AuditoriaEventoRepository auditoriaEventoRepository) {
        this.auditoriaEventoRepository = auditoriaEventoRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(
            String atorEmail,
            String metodoHttp,
            String endpoint,
            int statusHttp) {
        AuditoriaEvento evento = new AuditoriaEvento();
        evento.setAtorEmail(atorEmail);
        evento.setMetodoHttp(metodoHttp);
        evento.setEndpoint(endpoint);
        evento.setStatusHttp(statusHttp);
        auditoriaEventoRepository.save(evento);
    }
}
