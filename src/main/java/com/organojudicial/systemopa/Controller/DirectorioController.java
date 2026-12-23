package com.organojudicial.systemopa.Controller;

import com.organojudicial.systemopa.DTO.DirectorioDTO;
import com.organojudicial.systemopa.Model.Personal;
import com.organojudicial.systemopa.Repository.PersonalRepository;
import com.organojudicial.systemopa.Service.AudienciaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

/** Personas para armar audiencias: solo datos de trabajo (sin planilla ni contacto personal). */
@RestController
public class DirectorioController {

    private final PersonalRepository personal;

    public DirectorioController(PersonalRepository personal) {
        this.personal = personal;
    }

    // lista liviana de personas para los selectores
    @GetMapping("/api/directorio")
    public List<DirectorioDTO> directorio(@RequestParam(name = "rol", required = false) String rol,
                                          @RequestParam(name = "tipo", required = false) String tipo,
                                          @RequestParam(name = "distrito", required = false) String distrito,
                                          @RequestParam(name = "activos", defaultValue = "true") boolean activos) {
        return personal.findAll().stream()
                .filter(p -> !activos || AudienciaService.estaActivo(p))
                .filter(p -> coincide(rol, p.getRolSistema()))
                .filter(p -> tipo == null || tipo.isBlank() || coincide(tipo, p.getTipoJuez()) || coincide(tipo, p.getTipoAuxiliar()))
                .filter(p -> coincide(distrito, p.getDistritoJudicial()))
                .sorted(Comparator.comparing(AudienciaService::nombreCorto))
                .map(DirectorioController::aDTO)
                .toList();
    }

    private static boolean coincide(String filtro, String valor) {
        return filtro == null || filtro.isBlank() || (valor != null && valor.trim().equalsIgnoreCase(filtro.trim()));
    }

    private static DirectorioDTO aDTO(Personal p) {
        String nombre = (p.getPrimerNombre() + " " + (p.getSegundoNombre() == null ? "" : p.getSegundoNombre() + " ")
                + p.getPrimerApellido() + " " + (p.getSegundoApellido() == null ? "" : p.getSegundoApellido())).replaceAll("\\s+", " ").trim();
        return new DirectorioDTO(p.getCedula(), nombre, p.getCargo(), p.getRolSistema(), p.getTipoJuez(), p.getTipoAuxiliar(),
                p.getDespachoAsignado(), p.getDistritoJudicial(), p.getIdiomas(), p.getEstadoLaboral());
    }
}
